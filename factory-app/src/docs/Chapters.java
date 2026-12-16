import com.sun.source.doctree.DocCommentTree;
import com.sun.source.doctree.DocTree;
import com.sun.source.doctree.EntityTree;
import com.sun.source.doctree.ErroneousTree;
import com.sun.source.doctree.IndexTree;
import com.sun.source.doctree.LinkTree;
import com.sun.source.doctree.LiteralTree;
import com.sun.source.doctree.StartElementTree;
import com.sun.source.doctree.SummaryTree;
import com.sun.source.doctree.TextTree;
import com.sun.source.doctree.UnknownInlineTagTree;
import com.sun.source.tree.AnnotatedTypeTree;
import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParameterizedTypeTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.DocTrees;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreeScanner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.lang.model.element.Modifier;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

/**
 * Generates the book's pages from the code: a chapter under {@code docs/chapters} for every project
 * type, agent pack, Maven module, project file, integration suite and build tool, the chapters
 * index, the book's sidebar and the project rows of the component catalog. A chapter's prose is its
 * source's own comment: a type's Javadoc, read with javac's own parser, a POM's description, a
 * file's header comment, a feature's description. So a correction belongs in the source, and a
 * project file that no chapter covers fails the build, which names it.
 *
 * <p>The build runs it on every package:
 *
 * <pre>java Chapters.java write|check repository-root</pre>
 *
 * {@code write} regenerates the pages and deletes every chapter it no longer generates.
 * {@code check} writes nothing: it names each page that differs from the code and each dead
 * relative link in the docs, and exits 1 if there is any.
 */
public class Chapters {

    private static final String PROJECT = "com.davidparry.factory";

    private static final String CHAPTERS = "docs/chapters";

    private static final String CATALOG = "docs/component-catalog.md";

    private static final String SIDEBAR = "docs/_sidebar.md";

    /** The contract suites and their test support live here. They get chapters; the catalog lists production types. */
    private static final String CONTRACTS = "factory-test-contracts";

    /** The runnable module, whose integration suites are the E2E and live suites. */
    private static final String APP = "factory-app";

    /** This file, which names project files only to describe them. */
    private static final String GENERATOR = APP + "/src/docs/Chapters.java";

    private static final String MODULES = CHAPTERS + "/modules";

    private static final String FILES = CHAPTERS + "/files";

    /** Chapter directories that no package's chapters may use. */
    private static final List<String> RESERVED = List.of(CHAPTERS + "/agents/", MODULES + "/", FILES + "/");

    /** The registration files a module's jar carries, which name the classes Spring Boot or ServiceLoader loads. */
    private static final String SERVICES = "src/main/resources/META-INF/services/";

    private static final String AUTO_CONFIGURATIONS =
            "src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports";

    private static final String SPRING_FACTORIES = "src/main/resources/META-INF/spring.factories";

    /**
     * Files that cannot describe themselves, described here instead: a format without comments, or a
     * migration Flyway has applied, whose checksum covers its comments too.
     */
    private static final Map<String, String> DESCRIPTIONS = Map.of("ops/cloudfoundry/local/vcap-services.json",
            "The service bindings run.sh hands the app as VCAP_SERVICES, in the shape Cloud Foundry gives a bound"
                    + " app: factory-db, factory-redis and factory-kafka, pointing at the Postgres, Redis and Kafka"
                    + " containers compose.yaml starts. The model keys and Ollama are not bound here; run.sh leaves"
                    + " them to the shell's environment.",
            "backends/factory-jdbc/src/main/resources/db/migration/V1__memory.sql",
            "The first schema of the jdbc backend, which Flyway applies on the first startup a component uses jdbc:"
                    + " memory_board and memory_entry for the board, memory_context, context_entry and context_binding"
                    + " for the contexts, and proposition for long-term memory, as 0.0.13 kept them before Embabel,"
                    + " and improvement_pass, improvement_turn and improvement_judgment for the replay a finished pass"
                    + " leaves for the improvement workflow. publish_note says why a remote pull request was not"
                    + " opened. branch and diff are the local change, kept even when no pull request was opened."
                    + " V2__embabel.sql drops the board, context and proposition tables and creates Embabel's and"
                    + " DICE's in their place; the improvement tables stay as this script made them.");

    /** The most users a training answer names before it counts the rest. */
    private static final int USERS_SHOWN = 8;

    /** The most members a training answer names for one imported class before it counts the rest. */
    private static final int PLACES_SHOWN = 4;

    /** The catalog names of the libraries a chapter's training asks about piece by piece. */
    private static final Set<String> EMBABEL = Set.of("Embabel Agent", "DICE");

    /**
     * Guides in the order the sidebar lists them, each course's map before its lessons in the order
     * the map gives; any other page under docs follows.
     */
    private static final List<String> GUIDES = List.of("docs/running-configurations.md", "docs/cloud-foundry.md",
            "docs/adding-a-backend.md", CATALOG, "docs/domain-modules.md", "docs/test-report.md",
            "docs/factory-gaps.md", "docs/asdlc.md", "docs/asdlc-factory-run.md",
            "docs/asdlc-screen-and-governance.md", "docs/asdlc-readiness.md", "docs/asdlc-design.md",
            "docs/asdlc-human-review.md", "docs/asdlc-memory.md", "docs/asdlc-improvement.md",
            "docs/asdlc-operate.md", "docs/embabel.md", "docs/embabel-agent.md", "docs/embabel-process.md",
            "docs/embabel-decisions.md", "docs/embabel-model-calls.md", "docs/embabel-tools.md",
            "docs/embabel-waits.md", "docs/embabel-events.md", "docs/embabel-memory.md",
            "docs/embabel-improvement.md", "docs/embabel-testing.md");

    private static final Set<String> TEST_ANNOTATIONS = Set.of("Test", "ParameterizedTest", "RepeatedTest",
            "TestFactory", "TestTemplate");

    private static final Set<String> LIFECYCLE_ANNOTATIONS = Set.of("BeforeEach", "AfterEach", "BeforeAll", "AfterAll");

    private static final Set<String> STEP_ANNOTATIONS = Set.of("Given", "When", "Then", "And", "But");

    /** Imports that are not a library a chapter explains. */
    private static final List<String> NOT_LIBRARIES = List.of("java.", "javax.", "org.jspecify.", PROJECT + ".");

    /** Section title of each package, in reading order. A package missing here fails the build. */
    private static final Map<String, String> TITLES = new LinkedHashMap<>();

    static {
        String[] titles = {
            "", "Application",
            "domain", "Domain",
            "domain.agent", "Domain: agents",
            "domain.run", "Domain: runs",
            "domain.design", "Domain: design",
            "domain.readiness", "Domain: readiness",
            "domain.memory", "Domain: work and context ids",
            "domain.improvement", "Domain: improvement",
            "adapter.pass", "Adapter: the factory pass on Embabel",
            "adapter.llm", "Adapter: models and budgets",
            "adapter.tools", "Adapter: tools",
            "adapter.screen", "Adapter: the input screen",
            "adapter.human", "Adapter: asking a person",
            "adapter.memory", "Adapter: run snapshots and contexts",
            "adapter.longterm", "Adapter: long-term memory on DICE",
            "adapter.improvement", "Adapter: improvement",
            "adapter.events", "Adapter: board events",
            "adapter.messages", "Adapter: run messages",
            "adapter.archive", "Adapter: run archive",
            "adapter.secrets", "Adapter: secrets",
            "adapter.aws", "Adapter: AWS",
            "adapter.gcp", "Adapter: GCP",
            "adapter.azure", "Adapter: Azure",
            "adapter.jdbc", "Adapter: JDBC",
            "adapter.kafka", "Adapter: Kafka",
            "adapter.modeljars", "Adapter: ModelJars",
            "adapter.mongodb", "Adapter: MongoDB",
            "adapter.obsidian", "Adapter: Obsidian",
            "adapter.redis", "Adapter: Redis",
            "adapter.yaml", "Adapter: YAML",
            "backend", "Backend selection",
            "config", "Configuration",
            "admin", "Admin",
            "hitl", "The request page's API",
            "observability", "Observability",
            "contract", "Test contracts",
            "testsupport", "Test support",
        };
        for (int i = 0; i < titles.length; i += 2) {
            TITLES.put(titles[i].isEmpty() ? PROJECT : PROJECT + "." + titles[i], titles[i + 1]);
        }
    }

    /**
     * One library as the chapters explain it. An import belongs to the entry with the longest
     * matching name: a class name, or a package prefix ending in a dot. A blurb of {@code null}
     * marks a prefix whose classes must each be listed, so a new import fails until it is.
     */
    private record Library(String label, String catalog, String blurb, List<String> imports) {
    }

    private static final List<Library> LIBRARIES = List.of(
            library("Spring Framework", "Spring Framework",
                    "Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources,"
                            + " conversion, transactions, and the RestClient that Spring AI's Ollama client sends its"
                            + " calls through. The factory uses these to wire adapters and to read HTTP failures. The"
                            + " domain does not import them.",
                    "org.springframework."),
            library("Spring Boot", "Spring Boot",
                    "Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto"
                            + " @ConfigurationProperties classes, and auto-configures beans under conditions, among"
                            + " them the factory's own @ConditionalOnBackend. The admin API's token filter is a"
                            + " servlet filter.",
                    "org.springframework.boot.", "jakarta.servlet."),
            library("Spring Modulith", "Spring Modulith",
                    "Only its annotations reach the runtime classpath: each domain package's package-info declares"
                            + " the package an application module with @ApplicationModule and names the modules it may"
                            + " depend on. DomainModulesTest verifies those declarations and draws"
                            + " docs/domain-modules.md from them.",
                    "org.springframework.modulith."),
            library("Embabel agents and actions", "Embabel Agent",
                    "An @Agent class holds @Action methods, and Embabel's goal-oriented planner chains them by their"
                            + " types: an action can run once the blackboard holds an object of each type it takes,"
                            + " what it returns goes onto the blackboard, and the planner plans again after every"
                            + " action. A @State type is a state machine whose states carry actions of their own;"
                            + " when one returns the next state, Embabel hides the state it leaves. @AchievesGoal"
                            + " marks an action that ends the process at a goal, and @Provided a parameter the"
                            + " platform supplies rather than the blackboard. FactoryPass is the factory's pass,"
                            + " Stage's records are its states from screening to its four goals, and ImprovementAgent"
                            + " is a second agent, which judges a stopped pass.",
                    "com.embabel.agent.api.annotation.Agent", "com.embabel.agent.api.annotation.Action",
                    "com.embabel.agent.api.annotation.AchievesGoal", "com.embabel.agent.api.annotation.State",
                    "com.embabel.agent.api.annotation.Provided"),
            library("Embabel platform and processes", "Embabel Agent",
                    "The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from"
                            + " ProcessOptions, which carry its Budget, its early-termination policies, its tool-call"
                            + " context, its context id and the Identities it runs for, and run carries it on the"
                            + " caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes"
                            + " and restarts each pass this way, with the run's owner as its User, and binds the"
                            + " requirements onto the process so its event listeners hear them; AgentInvocation"
                            + " runs the improvement agent to its goal in one call.",
                    "com.embabel.agent.core.Agent", "com.embabel.agent.core.AgentPlatform",
                    "com.embabel.agent.core.AgentProcess", "com.embabel.agent.core.ProcessOptions",
                    "com.embabel.agent.core.Identities", "com.embabel.agent.core.IoBinding",
                    "com.embabel.agent.core.support.InMemoryBlackboard", "com.embabel.agent.api.identity.User",
                    "com.embabel.agent.api.invocation.AgentInvocation"),
            library("Embabel process ids", "Embabel Agent",
                    "Names each new process. WorkIdProcessIds makes a run's process id the work id its tool-call"
                            + " context carries, so the platform, the snapshot store and the API all find REQ-1"
                            + " under REQ-1; a process started without one gets a random id, as Embabel's own does.",
                    "com.embabel.agent.spi.AgentProcessIdGenerator"),
            library("Embabel blackboard", "Embabel Agent",
                    "A process's working memory: the typed objects its actions take and return, oldest first. last"
                            + " reads the newest object of a type, objectsOfType reads them all, and a hidden object"
                            + " stays out of what the planner and the actions see. A run's blackboard holds its"
                            + " requirements, people's answers and decisions, each step's tries and output, and its"
                            + " stage, and the factory reads a run's state from it rather than from tables of its"
                            + " own.",
                    "com.embabel.agent.core.Blackboard"),
            library("Embabel operation context", "Embabel Agent",
                    "What an action is handed while it runs: its process and blackboard, the platform's services,"
                            + " and the prompt runners and decision services it asks models through. FactoryPass's"
                            + " actions pass it to PassSteps, which opens each step's prompt on it, and"
                            + " ImprovementAgent's action receives an ActionContext, which can run a loop as a"
                            + " sub-process of its own.",
                    "com.embabel.agent.api.common.OperationContext", "com.embabel.agent.api.common.ActionContext"),
            library("Embabel prompt runner", "Embabel Agent",
                    "One model call from an action. AgentPack opens a step's runner on"
                            + " LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model."
                            + " rendering renders the pack's Jinja template from the step's values as the message,"
                            + " withSystemPrompt adds the system template TemplateRenderer renders, prompt"
                            + " contributors add the current date and long-term memory, and createObject binds the"
                            + " reply to the step's record, asking the model once more with what was wrong when the"
                            + " reply breaks the record's constraints. Each call that answers is an LlmInvocation on"
                            + " the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE.",
                    "com.embabel.agent.api.common.PromptRunner", "com.embabel.agent.api.common.Ai",
                    "com.embabel.agent.core.LlmInvocation", "com.embabel.common.ai.model.LlmOptions",
                    "com.embabel.common.textio.template.TemplateRenderer",
                    "com.embabel.common.ai.prompt.PromptContributor",
                    "com.embabel.common.ai.prompt.PromptContribution"),
            library("Embabel RepeatUntilAcceptable", "Embabel Agent",
                    "A loop that drafts, evaluates the draft, and drafts again with the evaluation's feedback until a"
                            + " draft scores at the threshold or the loop runs out of iterations; AttemptHistory holds"
                            + " the drafts so far. ImprovementAgent drafts and reviews one change in it as a"
                            + " sub-process: two drafts at most, at a threshold of 1.0, a review's rejection going"
                            + " into the next draft as its Feedback.",
                    "com.embabel.agent.api.common.workflow.loop."),
            library("Embabel budgets and early termination", "Embabel Agent",
                    "What stops a process between actions. A Budget caps its actions, tokens and cost, 40, 600,000"
                            + " and 20 US dollars for a run, as early-termination policies, and"
                            + " EarlyTerminationPolicy.firstOf adds PassLimits' two: the kill switch, and the run's"
                            + " deadline less the time it waited for people's decisions. A process one of them stops"
                            + " is TERMINATED with the EarlyTermination it gave, which RunStates turns into the run's"
                            + " reason; Usage is what the process spent.",
                    "com.embabel.agent.core.Budget", "com.embabel.agent.core.EarlyTerminationPolicy",
                    "com.embabel.agent.core.EarlyTermination", "com.embabel.agent.core.Usage"),
            library("Embabel waits", "Embabel Agent",
                    "How a process waits for a person. An action throws AwaitableResponseException with an"
                            + " Awaitable, and the process goes WAITING with the awaitable on its blackboard; an"
                            + " AwaitableResponse later resumes it, and the awaitable's onResponse changes the"
                            + " blackboard and returns its ResponseImpact. QuestionsRequest waits for answers to a"
                            + " readiness verdict and PersonRequest for a person's decision; Stage's two waiting"
                            + " states throw them.",
                    "com.embabel.agent.core.hitl."),
            library("Embabel process repository", "Embabel Agent",
                    "The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING,"
                            + " WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this"
                            + " instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk"
                            + " save a process through it after changing its blackboard, RunStates maps each status"
                            + " code onto the run's status, and each snapshot store keeps a snapshot's code, so the"
                            + " runs that are waiting can be listed without restoring them.",
                    "com.embabel.agent.core.AgentProcessRepository", "com.embabel.agent.core.AgentProcessStatusCode"),
            library("Embabel snapshot store", "Embabel Agent",
                    "The SPI a backend implements to keep each process's newest snapshot: save writes one only at"
                            + " the version it expects, and findLatestByProcessId reads it back. Embabel writes a"
                            + " run's snapshot when it waits and when it ends, never while it runs. Each board backend"
                            + " implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres,"
                            + " CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same"
                            + " behaviour.",
                    "com.embabel.agent.spi.persistence.", "com.embabel.agent.core.persistence.",
                    "com.embabel.agent.jdbc."),
            library("Embabel contexts", "Embabel Agent",
                    "A Context is a named set of objects that outlives one run, and ContextRepository the SPI that"
                            + " stores contexts. The contexts a run names are on its blackboard from its start, and"
                            + " ContextPromotion adds the answers people gave once it completes, for later runs."
                            + " FactoryContext carries the version a context was read at, each memory backend"
                            + " implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds"
                            + " them to the same behaviour.",
                    "com.embabel.agent.core.Context", "com.embabel.agent.spi.ContextRepository",
                    "com.embabel.agent.spi.support.InMemoryContext"),
            library("Embabel tools", "Embabel Agent",
                    "A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a"
                            + " DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside"
                            + " the prompt; a run's carries its work id, so BoardTools reads that run's blackboard."
                            + " CountedTool counts each call against the step's cap and cuts a long result, and a"
                            + " tool's exception goes back to the model as its result, except a"
                            + " ToolControlFlowSignal, which is Embabel's to handle.",
                    "com.embabel.agent.api.tool.", "com.embabel.agent.api.annotation.LlmTool"),
            library("Embabel MCP tools", "Embabel Agent",
                    "How an MCP server's tools become Embabel tools, and what of a call's tool-call context reaches"
                            + " the server. SpringToolCallbackWrapper turns each tool of Spring AI's MCP client into an"
                            + " Embabel Tool, GuardedMcpTool refuses a call made outside a step, and FactoryMcpMeta,"
                            + " a ToolCallContextMcpMetaConverter, sends only the agent and the call's id as the"
                            + " call's _meta.",
                    "com.embabel.agent.tools.mcp.", "com.embabel.agent.spi.support.springai.SpringToolCallbackWrapper"),
            library("Embabel guardrails", "Embabel Agent",
                    "Checks Embabel runs on a call before sending it. A UserInputGuardRail validates the prompt into a"
                            + " ValidationResult, and a CRITICAL ValidationError refuses the call with a"
                            + " GuardRailViolationException. SpendGuardRail refuses a call once every model its role"
                            + " may use is over a spend budget, TokenBudgetGuardRail one larger than the chosen"
                            + " model's window, and StepFailures reads those refusals as budget and context-budget.",
                    "com.embabel.agent.api.validation.", "com.embabel.common.core.validation."),
            library("Embabel events", "Embabel Agent",
                    "What Embabel tells its AgenticEventListeners about each process, on the process's own thread: a"
                            + " process waiting, completing, failing or being stopped, an object added to or bound on"
                            + " its blackboard, an action starting and finishing, and each model call with its reply"
                            + " or failure. PassEvents sends the notices and archives a completed run,"
                            + " BoardEventPublisher sends board events, FactoryMeters counts the factory's meters,"
                            + " ModelEvents cools down a failing model and adds up a call's spend, and ReplayRecorder"
                            + " records a pass for the improvement loop.",
                    "com.embabel.agent.api.event."),
            library("Embabel model services", "Embabel Agent",
                    "An LlmService is one model Embabel can call, with its name, provider and PricingModel."
                            + " ModelServices builds one for each configured model: Embabel's own for Claude and"
                            + " OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the"
                            + " ModelJars models inside the JVM, whose OptionsConverter passes the context window,"
                            + " the seed and the think switch. Thinking sets Claude's thinking budget, and a"
                            + " TokenCountEstimator counts a prompt's tokens for the token guardrail.",
                    "com.embabel.agent.spi.LlmService", "com.embabel.agent.spi.support.springai.SpringAiLlmService",
                    "com.embabel.common.ai.model.PricingModel", "com.embabel.common.ai.model.OptionsConverter",
                    "com.embabel.common.ai.model.TokenCountEstimator", "com.embabel.common.ai.model.Thinking"),
            library("Embabel Claude and OpenAI models", "Embabel Agent",
                    "Embabel's model factories for Claude and for OpenAI-compatible APIs. AnthropicModels builds"
                            + " Claude's services with AnthropicModelFactory and turns a model's prompt-cache setting"
                            + " into AnthropicCachingConfig, and OpenAiModels builds OpenAI's with"
                            + " OpenAiCompatibleModelFactory and passes a model's reasoning effort.",
                    "com.embabel.agent.anthropic.", "com.embabel.agent.openai."),
            library("Embabel model registration", "Embabel Agent",
                    "How models become known to Embabel by name. LlmConfig builds every configured model and"
                            + " registers each as a RegisteredModel, so Embabel lists them all, and a decision role"
                            + " or a ModelSelectionCriteria can name one.",
                    "com.embabel.common.ai.autoconfig."),
            library("Embabel roles", "Embabel Agent",
                    "How a call's role becomes a model. Embabel asks the RoleResolver on every call, and"
                            + " FactoryRoleResolver answers a step's role, its agent's id, with the first of the"
                            + " agent's models that is neither cooling down nor over a spend budget, as a"
                            + " RoleResolution naming the LlmService and its options; so when a try fails and the"
                            + " action runs again, the next try reaches the next model. A ModelSelectionCriteria"
                            + " names a model directly, as FreshAi and LongTermEmbeddings do.",
                    "com.embabel.common.ai.model.RoleResolver", "com.embabel.common.ai.model.RoleResolution",
                    "com.embabel.common.ai.model.ModelSelectionContext",
                    "com.embabel.common.ai.model.ModelSelectionCriteria",
                    "com.embabel.common.ai.model.DefaultModelSelectionCriteria"),
            library("Embabel decisions", "Embabel Agent",
                    "Multiple-choice questions about a text, asked of the DecisionService the registry holds for a"
                            + " role. ScreenQuestions is the input screen's DecisionSpec of three"
                            + " ChoiceQuestionSpecs, and InputScreen asks it of the screen role's service and reads"
                            + " each answer's probabilities. PhraseDecisions and ModelJarsDecisions are the"
                            + " factory's own services, which answer a whole set as one QuestionSetExecution.",
                    "com.embabel.common.ai.decision.", "com.embabel.common.ai.classification.",
                    "com.embabel.common.ai.model.DecisionServiceRegistry"),
            library("Embabel embeddings", "Embabel Agent",
                    "The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the"
                            + " EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which"
                            + " Embabel runs inside the JVM with ONNX, and each proposition store embeds a"
                            + " proposition's text with it; without one, memory is searched by its words.",
                    "com.embabel.common.ai.model.EmbeddingService", "com.embabel.common.ai.model.ModelProvider"),
            library("Embabel similarity search", "Embabel Agent",
                    "The request and the scored results of a search by meaning, and the identifier Embabel's RAG"
                            + " module gives what it finds. StoredPropositionRepository answers DICE's similarity"
                            + " searches with them over each backend's propositions, comparing their stored"
                            + " embeddings with the query's.",
                    "com.embabel.common.core.types.", "com.embabel.agent.rag."),
            library("Embabel call failures", "Embabel Agent",
                    "What a failed model call or action throws. A reply Embabel cannot bind to the record is an"
                            + " InvalidLlmReturnFormatException or InvalidLlmReturnTypeException, an empty one an"
                            + " EmptyLlmResponseException, and a tool loop past its iterations a"
                            + " MaxIterationsExceededException; StepFailures gives each one a reason code. PassSteps"
                            + " throws ActionException.Transient for a failed try, which Embabel's action retry runs"
                            + " again after its backoff.",
                    "com.embabel.agent.core.ActionException", "com.embabel.agent.core.support.",
                    "com.embabel.agent.spi.loop.", "com.embabel.chat.EmptyLlmResponseException"),
            library("Embabel chat messages", "Embabel Agent",
                    "The messages of a model conversation and their roles. ReplayRecorder records each message a"
                            + " step sent for the improvement loop, and AnthropicModels sets Claude's prompt-cache"
                            + " time for each MessageRole.",
                    "com.embabel.chat."),
            library("DICE propositions", "DICE",
                    "One thing long-term memory holds: a statement with its context, confidence, decay, importance"
                            + " and status, and the entities it mentions. AnswerProposer and DecisionProposer make"
                            + " them from a completed run's answers and decisions, PropositionCodec writes them as"
                            + " JSON for the stores, and the admin API shows them.",
                    "com.embabel.dice.proposition.Proposition", "com.embabel.dice.proposition.PropositionStatus",
                    "com.embabel.dice.proposition.EntityMention", "com.embabel.dice.proposition.MentionRole"),
            library("DICE proposition repository", "DICE",
                    "The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence,"
                            + " importance and order, and searched by meaning or by words. StoredPropositionRepository"
                            + " implements it once over each backend's proposition store, the memory backend uses"
                            + " DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all"
                            + " to the same behaviour.",
                    "com.embabel.dice.proposition.PropositionRepository", "com.embabel.dice.proposition.PropositionQuery",
                    "com.embabel.dice.proposition.PropositionStoreType", "com.embabel.dice.proposition.store."),
            library("DICE revision", "DICE",
                    "Weighs each new proposition against what its context already holds. LongTermLearning asks DICE's"
                            + " LlmPropositionReviser, on the dice-revision role, and saves what each RevisionResult"
                            + " leaves: a new proposition, a merge, a reinforcement, a generalization, or a"
                            + " contradiction that lowers the original's confidence. When revision fails, the"
                            + " propositions are saved as they were offered.",
                    "com.embabel.dice.proposition.revision."),
            library("DICE dream loop", "DICE",
                    "Consolidates a context's long-term memory once enough has changed there. Its passes abstract many"
                            + " propositions into fewer summaries, resolve contradictions and mark faded propositions"
                            + " stale; DreamLoop runs DICE's orchestrator over each context a completed run learned"
                            + " in.",
                    "com.embabel.dice.projection.memory.", "com.embabel.dice.operations."),
            library("DICE Memory", "DICE",
                    "What a step reads from long-term memory, over the run's first context. LongTermStepMemory builds"
                            + " one from a pack's long-term block: its eager query puts the most important"
                            + " propositions in the prompt, and with search-tool on, the model may also search the rest"
                            + " with DICE's memory tool.",
                    "com.embabel.dice.agent."),
            library(null, null, null, "com.embabel."),
            library("Jakarta Validation", "Jakarta Validation",
                    "The constraint annotations and ConstraintValidators on the design records. Embabel validates a"
                            + " bound reply against them and asks the model again with the violations, which is how a"
                            + " draft that cites no requirement, or a plan that misses one, is retried.",
                    "jakarta.validation."),
            library("Jackson", "Jackson",
                    "Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds,"
                            + " intake messages, status notices and board events, DICE propositions in every store,"
                            + " a person's answers, and the summary a finished run is archived as. Its YAMLMapper"
                            + " writes and reads the properties at the top of each Obsidian note. Records bind through"
                            + " their canonical constructors; a stored context is read as a tree first, so each"
                            + " object's type name is checked before it is bound.",
                    "tools.jackson."),
            library("Jackson 2", "Jackson 2",
                    "The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document"
                            + " over Cosmos DB's limit is refused before it is sent.",
                    "com.fasterxml.jackson."),
            library("SLF4J", "SLF4J", "The logging API. Adapters log. The domain does not.", "org.slf4j."),
            library("Micrometer", "Micrometer",
                    "MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the"
                            + " factory's own meters and the only tag keys they may carry, MetricTagGuard keeps"
                            + " unbounded tags off them, and the Prometheus registry publishes them beside Embabel's"
                            + " embabel.* meters. The model services are built with the application's"
                            + " ObservationRegistry, so each chat call is also timed under Spring AI's own name.",
                    "io.micrometer."),
            library("JDBC", "JDBC",
                    "java.sql together with Spring JdbcClient and JdbcTemplate holds runs, contexts and propositions"
                            + " when a memory part uses jdbc: Embabel's JdbcAgentProcessSnapshotStore keeps each run's"
                            + " snapshot, JdbcContexts saves a context only while its row is still at the version it"
                            + " read, and JdbcPropositions keeps each proposition as a JSON row beside its embedding.",
                    "java.sql.", "org.springframework.jdbc."),
            library("JDK `java.net.http`", "JDK HTTP client",
                    "The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an"
                            + " emulator, with a 10-second connect timeout and a 30-second request timeout, so the"
                            + " Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK."
                            + " StepFailures reads its HttpTimeoutException as a timeout.",
                    "java.net.http."),
            library("JDK XML", "JDK XML",
                    "The JDK's XML parser. ApplicationSources reads a Maven POM with external entities and schemas"
                            + " turned off, and takes the project's name, language version and dependencies from its"
                            + " elements.",
                    "org.w3c.dom.", "org.xml.sax."),
            library("AWS SDK client setup", "AWS SDK",
                    "AwsClientBuilder, Region, StaticCredentialsProvider, and ProfileFile build one client. Without an"
                            + " endpoint the SDK resolves the region's own; without keys it uses its default"
                            + " credential chain, which reads the AWS profile and, through the sts module, a web"
                            + " identity token as on EKS. With keys, AwsEndpoint supplies an empty profile so a"
                            + " machine-local use_fips_endpoint value cannot stop the emulator clients from"
                            + " building.",
                    "software.amazon.awssdk.auth.", "software.amazon.awssdk.awscore.", "software.amazon.awssdk.profiles."),
            library("AWS SDK `Region`", "AWS SDK",
                    "An AWS region by its id. AwsEndpoint gives each client its region, and S3ObjectStore creates a"
                            + " bucket outside us-east-1 with its region as the location constraint.",
                    "software.amazon.awssdk.regions."),
            library("AWS SDK `RequestBody`", "AWS SDK",
                    "The bytes of one S3 put. The archive stores a finished run's summary as that body.",
                    "software.amazon.awssdk.core.sync.RequestBody"),
            library("AWS SDK `SdkBytes`", "AWS SDK",
                    "A binary attribute value. A snapshot's or a context's body goes into DynamoDB as chunks of"
                            + " bytes, one item each, so a body larger than one item is kept whole.",
                    "software.amazon.awssdk.core.SdkBytes"),
            library("AWS SDK `DynamoDbClient`", "AWS SDK",
                    "DynamoDB tables: factory-spend holds the shared spend, one item per recorded call, when"
                            + " factory.spend.backend is dynamodb, and the memory tables hold run snapshots, contexts"
                            + " and propositions when a memory part uses dynamodb. A snapshot or a context is one"
                            + " versioned document whose body may span several items, and a save writes them in one"
                            + " TransactWriteItems call on the condition that the version is still the one it read. A"
                            + " proposition and the index item naming its context go in one transaction too.",
                    "software.amazon.awssdk.services.dynamodb."),
            library("AWS SDK `SqsClient`", "AWS SDK",
                    "One SQS queue. The factory uses it for run intake when the messages backend is aws. Receiving"
                            + " deletes the messages it returns. Floci emulates the queue in tests.",
                    "software.amazon.awssdk.services.sqs."),
            library("AWS SDK `SnsClient`", "AWS SDK",
                    "One SNS topic. The factory publishes a status notice (work id, status, reason code) and does not"
                            + " include prompt text.",
                    "software.amazon.awssdk.services.sns."),
            library("AWS SDK `S3Client`", "AWS SDK",
                    "One bucket, addressed by its DNS name on AWS and path-style on an emulator such as Floci. Outside"
                            + " us-east-1 a new bucket is created with the region as its location constraint, which S3"
                            + " requires. The object is one finished run's summary.",
                    "software.amazon.awssdk.services.s3."),
            library("AWS SDK `S3Configuration`", "AWS SDK",
                    "Turns on path-style access when the client has an endpoint override.",
                    "software.amazon.awssdk.services.s3.S3Configuration"),
            library("AWS SDK `SecretsManagerClient`", "AWS SDK",
                    "Reads one named secret. A missing secret fails the same way a missing environment variable"
                            + " fails.",
                    "software.amazon.awssdk.services.secretsmanager."),
            library(null, null, null, "software.amazon.awssdk."),
            library("Google Cloud Firestore", "Google Cloud Firestore",
                    "Firestore and FirestoreOptions over gRPC. On Google the options take the project and credentials"
                            + " and keep the client's default TLS host. For an emulator, InstantiatingGrpcChannelProvider"
                            + " and FixedCredentialsProvider open a plaintext channel with emulator credentials. The"
                            + " collection is spend.",
                    "com.google.cloud.firestore.", "com.google.api.gax.", "io.grpc."),
            library("Google Cloud Firestore `ApiFuture`", "Google Cloud Firestore",
                    "The Firestore client's asynchronous result. The store waits on it and wraps a failure as an"
                            + " illegal state.",
                    "com.google.api.core.ApiFuture"),
            library("Google Auth Library `Credentials`", "Google Auth Library",
                    "Google credentials, which GcpAutoConfiguration looks up only for a service that calls Google."
                            + " GcpHttp asks them for each call's request metadata, which carries the bearer token, and"
                            + " the Firestore client takes them in its options. With an emulator endpoint none are"
                            + " looked up.",
                    "com.google.auth.Credentials"),
            library("Google Auth Library `GoogleCredentials`", "Google Auth Library",
                    "`getApplicationDefault()` reads `GOOGLE_APPLICATION_CREDENTIALS`, the gcloud login, or the"
                            + " metadata server on Google Cloud, scoped to `cloud-platform`.",
                    "com.google.auth.oauth2.GoogleCredentials"),
            library(null, null, null, "com.google."),
            library("Azure Cosmos DB SDK", "Azure Cosmos DB SDK",
                    "CosmosClient and CosmosContainer in gateway mode. A run's snapshot and a context are each one"
                            + " document, and a replace names the ETag of the document it read, so Cosmos DB refuses it"
                            + " when another writer got there first. A proposition is one document in its context's"
                            + " partition.",
                    "com.azure."),
            library("Spring for Apache Kafka", "Spring for Apache Kafka",
                    "KafkaTemplate, ProducerFactory, ConsumerFactory, and TopicBuilder, over the Apache Kafka client."
                            + " Run intake, run notices and board events are records on topics. A send waits a bounded"
                            + " time, and intake offsets are committed before the messages are returned.",
                    "org.springframework.kafka."),
            library("Apache Kafka client", "Apache Kafka client",
                    "Consumer, ConsumerRecord, TopicPartition, OffsetAndMetadata, ProducerConfig, and NewTopic. One"
                            + " consumer per queue, used by one thread at a time, with offsets committed by hand. Board"
                            + " events are keyed by work, so one work's events keep the order they were sent in.",
                    "org.apache.kafka."),
            library("Spring Data Redis", "Spring Data Redis",
                    "StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from"
                            + " spring.data.redis.*. A snapshot save, a context save and a context's propositions each"
                            + " run as one Lua script, so the version check and the writes are one atomic step.",
                    "org.springframework.data.redis."),
            library("Spring Data MongoDB", "Spring Data MongoDB",
                    "MongoDatabaseFactory, which Boot builds from the spring.mongodb settings. The module takes its"
                            + " database from it.",
                    "org.springframework.data.mongodb."),
            library("MongoDB Java driver", "MongoDB Java driver",
                    "MongoDatabase, MongoCollection, Filters, Updates, Indexes, and ReplaceOptions. A snapshot or a"
                            + " context save replaces its document only while the stored version is still the one"
                            + " expected, and a proposition is one document keyed by its id, indexed by its context.",
                    "com.mongodb.", "org.bson."),
            library("Anthropic Java SDK", "Anthropic Java SDK",
                    "The Anthropic client under Embabel's Claude models. StepFailures reads its errors: a service"
                            + " error by its status code, a billing error as a spend limit, and an I/O or retryable"
                            + " error as the provider being unreachable.",
                    "com.anthropic."),
            library("OpenAI Java SDK", "OpenAI Java SDK",
                    "The OpenAI client under Embabel's OpenAI-compatible models. StepFailures reads its errors the"
                            + " same way it reads Anthropic's.",
                    "com.openai."),
            library("ModelJars", "ModelJars",
                    "Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and"
                            + " record the chat templates it was qualified with. ModelJarsCatalog reads the markers on"
                            + " the classpath, which loads no weights. ModelJarsChatModel opens a model through"
                            + " ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsDecisions opens"
                            + " one through ModelJars.openDecisionRuntime; on first use either downloads the weights"
                            + " into ~/.modeljars/cache and checks them against the marker's SHA-256.",
                    "org.modeljars."),
            library("Integrallis models", "Integrallis models",
                    "The engine under ModelJars. It runs a GGUF model on the CPU through the JDK's Vector API, which"
                            + " is why the JVM needs --add-modules=jdk.incubator.vector and"
                            + " --enable-native-access=ALL-UNNAMED. ModelsSpringAiChatModel serves an open model as a"
                            + " Spring AI ChatModel, with a ChatTemplate that formats the prompt and SamplingOptions"
                            + " that set its sampler. Its decisions API asks a model multiple-choice questions, each a"
                            + " Choice of labels with what each covers, and reads the answer as a Verdict: the"
                            + " probability of each label from the model's next-token logits, with nothing generated.",
                    "com.integrallis.models."),
            library("JTokkit", "JTokkit",
                    "The tokenizer under Spring AI's JTokkitTokenCountEstimator, which JTokkitTokenEstimator hands"
                            + " Embabel's prompt guard. EncodingType picks the o200k_base encoding.",
                    "com.knuddels.jtokkit."),
            library("JSON Schema Validator", "JSON Schema Validator",
                    "networknt's validator for JSON Schema draft 2020-12. A step's human rules use it: an output"
                            + " rule's schema is matched against the step's result, and a person's answer is checked"
                            + " against its request's form.",
                    "com.networknt.schema."),
            library("commonmark-java", "commonmark-java",
                    "Renders a request's page from the Markdown a step's rule writes, with raw HTML escaped and unsafe"
                            + " URLs dropped. Values from the run go in as escaped text, so a model's output cannot"
                            + " add a link, an image or markup to the page a person reads.",
                    "org.commonmark."),
            library("Jakarta Mail", "Jakarta Mail",
                    "The mail API under Spring Boot's JavaMailSender, with Eclipse Angus as its implementation. An"
                            + " email inbox builds its multipart text and HTML message with it and sends it through the"
                            + " spring.mail relay.",
                    "jakarta.mail."),
            library("SnakeYAML", "SnakeYAML",
                    "Parses YAML into maps and lists: the front matter of an agent pack's agent.md. YamlBinding then"
                            + " binds the maps to records.",
                    "org.yaml.snakeyaml."),
            library("JUnit Jupiter", "JUnit",
                    "JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a"
                            + " @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each"
                            + " subclass, so each implementation's test class proves the same behavior on its own"
                            + " adapter.",
                    "org.junit."),
            library("AssertJ", "AssertJ",
                    "Fluent assertions: assertThat and its checks on values, collections and exceptions."
                            + " ThrowingCallable is a call a test expects to throw.",
                    "org.assertj."),
            library("Testcontainers", "Testcontainers",
                    "Starts the Docker containers integration tests run against, such as the Floci emulators,"
                            + " Postgres, Kafka, Redis, MongoDB and Prometheus. DockerImageName names an image."
                            + " TestImages pins every image, and TestCodeArchitecture fails a test that names an image"
                            + " or builds a container from a String anywhere else.",
                    "org.testcontainers."),
            library("ArchUnit", "ArchUnit",
                    "Architecture rules run as tests. A module's test picks its classes with @AnalyzeClasses and an"
                            + " ImportOption, and each @ArchTest field holds an ArchRule: what those classes may"
                            + " depend on, call or declare, and the reason a broken rule reports.",
                    "com.tngtech.archunit."),
            library(null, null, null, "org.springframework.ai."),
            library("Spring AI prompt", "Spring AI",
                    "Prompt, the messages of one call, which ModelJarsChatModel formats with the model's chat"
                            + " template.",
                    "org.springframework.ai.chat.prompt.Prompt"),
            library("Spring AI `ChatModel`", "Spring AI",
                    "One provider's model. Embabel's LlmServices wrap one each, and ModelJarsChatModel is the one"
                            + " for the models ModelJars runs inside the JVM.",
                    "org.springframework.ai.chat.model.ChatModel"),
            library("Spring AI `ChatResponse`", "Spring AI",
                    "The raw reply, including metadata such as usage and finish reason.",
                    "org.springframework.ai.chat.model.ChatResponse"),
            library("Spring AI `Generation`", "Spring AI",
                    "One generation inside a ChatResponse. ModelJarsChatModel returns the assistant text in one.",
                    "org.springframework.ai.chat.model.Generation"),
            library("Spring AI `ChatOptions`", "Spring AI",
                    "Per-call options such as temperature, the model name, and provider-specific settings.",
                    "org.springframework.ai.chat.prompt.ChatOptions"),
            library("Spring AI `SyncMcpToolCallbackProvider`", "Spring AI",
                    "Exposes a configured MCP client's tools as ToolCallbacks. RunConfig wraps each as an Embabel"
                            + " tool that sends only the allowed metadata and reports the call.",
                    "org.springframework.ai.mcp.SyncMcpToolCallbackProvider"),
            library("Spring AI `ToolCallingManager`", "Spring AI",
                    "Runs a chat model's tool calls. OllamaModels builds one on the application's"
                            + " ObservationRegistry, so each tool call is observed like the chat call around it.",
                    "org.springframework.ai.model.tool.ToolCallingManager"),
            library("Spring AI `DefaultToolCallingChatOptions`", "Spring AI",
                    "Spring AI's own ToolCallingChatOptions, with a builder that merges two option sets."
                            + " ModelJarsChatOptions extends it with the window, seed and think switch the in-JVM"
                            + " models read.",
                    "org.springframework.ai.model.tool.DefaultToolCallingChatOptions"),
            library("Spring AI Anthropic client", "Spring AI",
                    "AnthropicCacheTtl, the lifetime of what Embabel's Anthropic caching writes: five minutes, or an"
                            + " hour when prompt-cache-ttl is 1h.",
                    "org.springframework.ai.anthropic."),
            library("Spring AI Ollama client", "Spring AI",
                    "OllamaChatModel, OllamaApi, and OllamaChatOptions are a local Ollama model, its API, and the"
                            + " options OllamaModels sends with each call: the window, the seed, the think switch,"
                            + " keep-alive, and truncate off.",
                    "org.springframework.ai.ollama."),
            library("Spring AI retry exceptions", "Spring AI",
                    "NonTransientAiException and TransientAiException are Spring AI's split between failures that must"
                            + " not be retried and failures that may be. StepFailures trusts an HTTP status at the"
                            + " start of the message over that split, so a NonTransientAiException that starts with"
                            + " 429 is still a rate limit.",
                    "org.springframework.ai.retry."),
            library("Spring AI `JTokkitTokenCountEstimator`", "Spring AI",
                    "A local token count on the o200k_base encoding. It is exact for current OpenAI models and a"
                            + " close stand-in for Qwen and Claude.",
                    "org.springframework.ai.tokenizer.JTokkitTokenCountEstimator"),
            library("Spring AI `ToolCallback`", "Spring AI",
                    "One tool the model may call. ModelJarsChatOptions carries the list a request names.",
                    "org.springframework.ai.tool.ToolCallback"));

    /** A project type that holds a library for its callers, which then use the library without importing it. */
    private record Indirect(String library, String sentence, String catalogSuffix) {
    }

    private static final Map<String, Indirect> INDIRECT = Map.of(PROJECT + ".adapter.gcp.GcpHttp",
            new Indirect("JDK `java.net.http`",
                    "%s does not import the JDK client. It uses GcpHttp, which holds the HttpClient.", " through GcpHttp"));

    private static final Pattern BLANK_LINE = Pattern.compile("\\n[ \\t]*\\n");

    /** A Jinja loop, whose first group is the name each item takes. */
    private static final Pattern JINJA_LOOP = Pattern.compile("\\{%-?\\s*for\\s+(\\w+)\\s+in\\s");

    /** A value a Jinja template reads: printed, tested by an if, or looped over. */
    private static final Pattern JINJA_READ = Pattern.compile("\\{\\{-?\\s*(\\w+)"
            + "|\\{%-?\\s*(?:if|elif)\\s+(?:not\\s+)?(\\w+)" + "|\\{%-?\\s*for\\s+\\w+\\s+in\\s+(\\w+)");

    private static final Set<String> BLOCK_ELEMENTS = Set.of("p", "ul", "ol", "li", "pre", "table", "dl", "blockquote",
            "h1", "h2", "h3", "h4", "h5", "h6", "hr");

    private static final Pattern LINK = Pattern.compile("\\[[^\\]]*\\]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)");

    private static final Pattern PACK_ROW = Pattern.compile("^- \\*\\*([\\w.-]+)\\*\\*\\. (.*?) Model role ", Pattern.MULTILINE);

    /** A resource's path inside its module's resources directory. */
    private static final Pattern RESOURCES = Pattern.compile("^.*?/src/[^/]+/resources/(.+)$");

    /** A SQL statement that creates, changes or drops a table or an index, with the table an index is on, or updates rows. */
    private static final Pattern SQL_STATEMENT = Pattern.compile("(?im)^\\s*(CREATE\\s+(?:UNIQUE\\s+)?INDEX|CREATE\\s+TABLE"
            + "|ALTER\\s+TABLE|DROP\\s+(?:TABLE|INDEX)|UPDATE|DELETE\\s+FROM|INSERT\\s+INTO)\\s+(?:IF\\s+(?:NOT\\s+)?EXISTS\\s+)?"
            + "(\\w+)(?:\\s+ON\\s+(\\w+))?");

    /** The comment an XML file writes before its root element. */
    private static final Pattern XML_HEADER = Pattern.compile("^(?:<\\?xml[^>]*\\?>\\s*)?<!--(.*?)-->", Pattern.DOTALL);

    /** A YAML line that sets a key: its indent, a list item's dash, the key, and what follows the colon. */
    private static final Pattern YAML_KEY = Pattern.compile(
            "^( *)(- +)?(\"[^\"]+\"|'[^']+'|[^\\s#\"'-][^:#]*?|-[^\\s:][^:#]*?):(?:\\s+(.*))?$");

    /** A comment line that is a commented-out key, such as an example a reader may switch on. */
    private static final Pattern COMMENTED_KEY = Pattern.compile("^\\s*(- )?(\"[^\"]+\"|[a-z0-9\\[][\\w.\\[\\]-]*):(\\s.*)?$");

    private record Unit(String rel, String module, String set, CompilationUnitTree tree, String text, String pkg,
            List<String> imports) {

        String simpleName() {
            String file = this.rel.substring(this.rel.lastIndexOf('/') + 1);
            return file.substring(0, file.length() - ".java".length());
        }
    }

    /** A project type that gets a chapter: a top-level type in main sources, or a package-info. */
    private record Type(Unit unit, ClassTree tree, TreePath path, String name, String fqn) {

        String pkg() {
            return this.unit.pkg();
        }

        boolean packageInfo() {
            return this.tree == null;
        }
    }

    /** A test method, its Javadoc's first paragraph, and the project types that Javadoc links. */
    private record TestMethod(String name, String doc, Set<String> links) {
    }

    private record TestFile(Unit unit, List<TestMethod> tests, Unit contract, int contractTests) {
    }

    /** A library a type uses: the sentence its chapter says it with, and the simple names the type imports from it. */
    private record Usage(Library library, String sentence, String catalog, List<String> names) {
    }

    /**
     * An agent pack; {@code system} is its system template, or empty when it has none, and
     * {@code values} and {@code systemValues} are what each template reads.
     */
    private record Pack(String name, String dir, String id, String role, String frontMatter, String firstLine,
            String template, String system, List<String> values, List<String> systemValues) {

        List<String> files() {
            List<String> files = new ArrayList<>(List.of(this.dir + "/agent.md", this.template));
            if (!this.system.isEmpty()) {
                files.add(this.system);
            }
            return files;
        }
    }

    /** A titled list of chapters, as the index and the sidebar show it. */
    private record Section(String title, String intro, List<Listing> listings) {
    }

    private record Listing(String title, String page) {
    }

    /**
     * Project files that get a chapter each, in reading order: the repository paths the globs match, in
     * the order of the globs. A file outside the modules that no section matches fails the build.
     */
    private record FileSection(String title, String dir, String intro, List<String> globs) {
    }

    private static final List<FileSection> FILE_SECTIONS = List.of(
            new FileSection("Configuration files", "configuration",
                    "The Spring Boot settings: application.yml, the profiles beside it, what the tests and the E2E"
                            + " stacks add to them, and the model profiles.",
                    List.of(APP + "/src/main/resources/application*.yml", APP + "/src/test/resources/config/*.yml",
                            APP + "/src/integration/resources/application-*.yml", "*/src/main/resources/models/*.yml")),
            new FileSection("Database migrations", "migrations",
                    "The Flyway migrations that build the Postgres schema the jdbc module keeps memory in.",
                    List.of("**/src/main/resources/db/migration/*.sql")),
            new FileSection("Behavior specs", "features",
                    "The Cucumber features: the factory's behavior as Given, When and Then, run against the whole"
                            + " application with scripted models.",
                    List.of("**/src/test/resources/features/*.feature")),
            new FileSection("Test suites", "suites",
                    "The E2E and live suites: the application against real backends, real models and the deployment"
                            + " stacks, each run by its own Maven profile or by every verify.",
                    List.of(APP + "/src/integration/java/**/*IT.java")),
            new FileSection("Cloud Foundry", "cloudfoundry",
                    "Deploying the factory to Cloud Foundry on GCP, Azure, or AWS, and running it on this machine the"
                            + " same way.",
                    List.of("ops/cloudfoundry/**")),
            new FileSection("Local services", "local",
                    "Postgres, Redis, MongoDB and Kafka for trying the factory on this machine, outside the end-to-end"
                            + " suite.",
                    List.of("ops/local/**")),
            new FileSection("Prometheus", "prometheus",
                    "The scrape configuration and the alert rules for the factory's meters, with the rules' own tests.",
                    List.of("ops/prometheus/**")),
            new FileSection("Build and CI", "build",
                    "The GitHub workflows, the local command that runs them, and the build tools factory-app runs on the sources as single-file Java"
                            + " programs.",
                    List.of(".github/workflows/*", "ops/ci.sh", APP + "/src/*/*.java")));

    /** A project file with a chapter: the section that claims it, its path, its title and its page. */
    private record ProjectFile(FileSection section, int glob, String rel, String title, String page) {
    }

    /** A Maven module as its POM describes it; the root's directory is empty. */
    private record Module(String dir, String pom, Element project, String artifactId, String page) {
    }

    /** A registration file, the role it registers its classes in, and who loads them. */
    private record Registration(String rel, String module, String role, String loader, List<String> classes) {
    }

    /** A YAML key: its dotted path, its depth, the comment written above it, and its value when it has one. */
    private record YamlKey(String path, int depth, String comment, String value) {
    }

    /** A Cucumber feature: its tags, its description, its scenarios and the steps of its background. */
    private record Feature(List<String> tags, List<String> description, List<Scenario> scenarios,
            List<String> background) {
    }

    /** A scenario: its name, its tags, its steps with an outline's first example filled in, and its examples. */
    private record Scenario(String name, List<String> tags, List<String> steps, boolean outline, int examples) {
    }

    private record StepDefinition(Unit unit, Pattern pattern) {
    }

    private final Path root;

    private final List<String> modules;

    private final List<Unit> units = new ArrayList<>();

    private final DocTrees docs;

    private final SourcePositions positions;

    private final Set<String> projectTypes = new HashSet<>();

    private final List<Type> types = new ArrayList<>();

    private final Map<String, Type> typesByFqn = new HashMap<>();

    private final Map<String, List<Unit>> testUnits = new HashMap<>();

    private final Map<String, Unit> contractsByFqn = new HashMap<>();

    /** Main classes that implement or extend each project type, with the type that holds each. */
    private final Map<String, Map<String, Type>> subtypes = new HashMap<>();

    /** Documented test methods whose Javadoc links each project type. */
    private final Map<String, List<Map.Entry<Unit, TestMethod>>> linkedTests = new HashMap<>();

    /** The other main types whose code names each project type, in name order. */
    private final Map<String, Map<String, Type>> users = new HashMap<>();

    /** Test classes, in any module, that extend each contract suite, by module and name. */
    private final Map<String, List<Unit>> extenders = new HashMap<>();

    /** Test classes whose code names each project type, in name order. */
    private final Map<String, Map<String, Unit>> testUsers = new HashMap<>();

    private final List<Registration> registrations = new ArrayList<>();

    /** The registration files that name each project type. */
    private final Map<String, List<Registration>> registeredBy = new HashMap<>();

    /** The @ConfigurationProperties classes, by the prefix each binds. */
    private final Map<String, Type> propertiesByPrefix = new TreeMap<>();

    /** Java files a module runs from outside its source sets, as build tools. */
    private final List<Unit> tools = new ArrayList<>();

    /** The text of each project file the chapters read, by repository path. */
    private final Map<String, String> fileTexts = new HashMap<>();

    /** Reasons the book cannot be generated, reported together. */
    private final List<String> problems = new ArrayList<>();

    /** The files the coverage rule looks at, as {@link #scanned(List)} finds them. */
    private List<String> scanned = List.of();

    private final List<String> warnings = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        if (args.length != 2 || !List.of("write", "check").contains(args[0])) {
            System.err.println("usage: java Chapters.java write|check <repository-root>");
            System.exit(2);
        }
        Path root = Path.of(args[1]).toAbsolutePath().normalize();
        Chapters book;
        Map<String, String> pages;
        try {
            book = new Chapters(root);
            pages = book.pages();
        }
        catch (IllegalStateException ex) {
            System.err.println("chapters: " + ex.getMessage());
            System.exit(1);
            return;
        }
        List<String> orphans = book.orphans(pages);
        List<String> changed = new ArrayList<>();
        for (Map.Entry<String, String> page : pages.entrySet()) {
            Path file = root.resolve(page.getKey());
            if (!Files.exists(file) || !Files.readString(file).equals(page.getValue())) {
                changed.add(page.getKey());
            }
        }
        List<String> deadLinks = book.deadLinks(pages, orphans);
        book.warnings.forEach(warning -> System.out.println("chapters: warning: " + warning));
        if (args[0].equals("check")) {
            for (String page : changed) {
                System.err.println("chapters: " + (Files.exists(root.resolve(page)) ? "stale   " : "missing ") + page);
            }
            orphans.forEach(orphan -> System.err.println("chapters: orphan  " + orphan));
            deadLinks.forEach(link -> System.err.println("chapters: dead link " + link));
            if (!changed.isEmpty() || !orphans.isEmpty()) {
                System.err.println("chapters: the docs differ from the code. Run mvn package, or"
                        + " java factory-app/src/docs/Chapters.java write . from the repository root, and commit the"
                        + " result.");
            }
            if (!changed.isEmpty() || !orphans.isEmpty() || !deadLinks.isEmpty()) {
                System.exit(1);
            }
            System.out.println("chapters: all " + pages.size() + " generated pages match the code");
            return;
        }
        for (String orphan : orphans) {
            Files.delete(root.resolve(orphan));
        }
        removeEmptyDirectories(root.resolve(CHAPTERS));
        for (String page : changed) {
            Path file = root.resolve(page);
            Files.createDirectories(file.getParent());
            Files.writeString(file, pages.get(page));
        }
        deadLinks.forEach(link -> System.out.println("chapters: warning: dead link " + link));
        System.out.printf("chapters: %d written, %d removed, %d unchanged%n", changed.size(), orphans.size(),
                pages.size() - changed.size());
    }

    private Chapters(Path root) throws IOException {
        this.root = root;
        this.modules = modules(root);
        List<Path> files = new ArrayList<>();
        Map<Path, String[]> where = new HashMap<>();
        for (String module : this.modules) {
            List<Path> sets;
            try (Stream<Path> dirs = Files.list(root.resolve(module).resolve("src"))) {
                sets = dirs.filter(Files::isDirectory).sorted().toList();
            }
            for (Path dir : sets) {
                String set = dir.getFileName().toString();
                boolean sourceSet = List.of("main", "test", "integration").contains(set);
                Path java = sourceSet ? dir.resolve("java") : dir;
                if (!Files.isDirectory(java)) {
                    continue;
                }
                try (Stream<Path> walk = sourceSet ? Files.walk(java) : Files.list(java)) {
                    for (Path file : walk.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                        files.add(file);
                        where.put(file, new String[] {module, sourceSet ? set : "tool"});
                    }
                }
            }
        }
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> problems = new DiagnosticCollector<>();
        StandardJavaFileManager fileManager = javac.getStandardFileManager(problems, Locale.ROOT,
                StandardCharsets.UTF_8);
        JavacTask task = (JavacTask) javac.getTask(null, fileManager, problems, List.of("-proc:none"), null,
                fileManager.getJavaFileObjectsFromPaths(files));
        this.docs = DocTrees.instance(task);
        this.positions = this.docs.getSourcePositions();
        for (CompilationUnitTree tree : task.parse()) {
            Path file = Path.of(tree.getSourceFile().toUri()).toAbsolutePath().normalize();
            String[] place = where.get(file);
            String pkg = tree.getPackageName() == null ? "" : tree.getPackageName().toString();
            List<String> imports = tree.getImports().stream().filter(i -> !i.isStatic())
                    .map(i -> i.getQualifiedIdentifier().toString()).toList();
            this.units.add(new Unit(rel(root, file), place[0], place[1], tree,
                    tree.getSourceFile().getCharContent(true).toString(), pkg, imports));
        }
        List<String> errors = problems.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                .map(Object::toString).toList();
        if (!errors.isEmpty()) {
            throw new IllegalStateException("the sources do not parse:\n" + String.join("\n", errors));
        }
        buildIndexes();
        readRegistrations();
        readConfigurationProperties();
    }

    private void buildIndexes() {
        for (Unit unit : this.units) {
            if (unit.set().equals("tool")) {
                continue;
            }
            for (Tree declaration : unit.tree().getTypeDecls()) {
                if (declaration instanceof ClassTree type) {
                    collectTypeNames(unit.pkg().isEmpty() ? "" : unit.pkg() + ".", type);
                }
            }
        }
        for (Unit unit : this.units) {
            if (unit.set().equals("tool")) {
                this.tools.add(unit);
                continue;
            }
            if (!unit.set().equals("main")) {
                this.testUnits.computeIfAbsent(unit.simpleName(), name -> new ArrayList<>()).add(unit);
                continue;
            }
            if (unit.module().equals(CONTRACTS) && unit.simpleName().endsWith("Contract")) {
                this.contractsByFqn.put(unit.pkg() + "." + unit.simpleName(), unit);
            }
            if (unit.simpleName().equals("package-info")) {
                Type info = new Type(unit, null, new TreePath(new TreePath(unit.tree()), unit.tree().getPackage()),
                        "package-info", unit.pkg() + ".package-info");
                this.types.add(info);
                continue;
            }
            ClassTree top = topLevel(unit);
            if (top == null) {
                throw new IllegalStateException(unit.rel() + " declares no type named " + unit.simpleName());
            }
            Type type = new Type(unit, top, new TreePath(new TreePath(unit.tree()), top), unit.simpleName(),
                    unit.pkg() + "." + unit.simpleName());
            this.types.add(type);
            this.typesByFqn.put(type.fqn(), type);
        }
        for (Type type : this.types) {
            if (type.packageInfo()) {
                continue;
            }
            new TreeScanner<Void, Void>() {

                private final List<String> enclosing = new ArrayList<>();

                @Override
                public Void visitClass(ClassTree node, Void unused) {
                    if (node.getSimpleName().isEmpty()) {
                        return super.visitClass(node, unused);
                    }
                    this.enclosing.add(node.getSimpleName().toString());
                    String display = String.join(".", this.enclosing);
                    List<Tree> supertypes = new ArrayList<>(node.getImplementsClause());
                    if (node.getExtendsClause() != null) {
                        supertypes.add(node.getExtendsClause());
                    }
                    for (Tree supertype : supertypes) {
                        String resolved = resolve(type.unit(), typeName(supertype));
                        if (resolved != null && Chapters.this.projectTypes.contains(resolved)) {
                            Chapters.this.subtypes.computeIfAbsent(resolved, key -> new TreeMap<>()).put(display, type);
                        }
                    }
                    super.visitClass(node, unused);
                    this.enclosing.removeLast();
                    return null;
                }

                @Override
                public Void visitMethod(MethodTree node, Void unused) {
                    return null;
                }

                @Override
                public Void visitVariable(VariableTree node, Void unused) {
                    return null;
                }
            }.scan(type.tree(), null);
        }
        for (Type user : this.types) {
            if (user.packageInfo()) {
                continue;
            }
            new TreeScanner<Void, Void>() {

                @Override
                public Void visitIdentifier(IdentifierTree node, Void unused) {
                    String used = topLevelType(resolve(user.unit(), node.getName().toString()));
                    if (used != null && !used.equals(user.fqn())) {
                        Chapters.this.users.computeIfAbsent(used, key -> new TreeMap<>())
                                .put(user.name() + " " + user.fqn(), user);
                    }
                    return null;
                }
            }.scan(user.tree(), null);
        }
        for (List<Unit> tests : this.testUnits.values()) {
            for (Unit unit : tests) {
                ClassTree top = topLevel(unit);
                if (top == null) {
                    continue;
                }
                for (TestMethod test : testMethods(unit, top, new TreePath(new TreePath(unit.tree()), top))) {
                    for (String target : test.links()) {
                        this.linkedTests.computeIfAbsent(target, key -> new ArrayList<>()).add(Map.entry(unit, test));
                    }
                }
                String parent = top.getExtendsClause() == null ? null : resolve(unit, typeName(top.getExtendsClause()));
                if (parent != null && this.contractsByFqn.containsKey(parent)) {
                    this.extenders.computeIfAbsent(parent, key -> new ArrayList<>()).add(unit);
                }
                new TreeScanner<Void, Void>() {

                    @Override
                    public Void visitIdentifier(IdentifierTree node, Void unused) {
                        String used = topLevelType(resolve(unit, node.getName().toString()));
                        if (used != null) {
                            Chapters.this.testUsers.computeIfAbsent(used, key -> new TreeMap<>())
                                    .put(unit.simpleName() + " " + unit.rel(), unit);
                        }
                        return null;
                    }
                }.scan(unit.tree(), null);
            }
        }
        this.extenders.values().forEach(list -> list.sort(Comparator.comparing((Unit u) -> !u.module().equals(CONTRACTS))
                .thenComparing(Unit::module).thenComparing(Unit::simpleName)));
    }

    /** The classes each module's registration files name, so that ServiceLoader or Spring Boot loads them. */
    private void readRegistrations() throws IOException {
        for (String module : this.modules) {
            Path services = this.root.resolve(module).resolve(SERVICES);
            if (Files.isDirectory(services)) {
                try (Stream<Path> files = Files.list(services)) {
                    for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                        String service = simple(file.getFileName().toString());
                        register(file, module, article(service) + " `" + service + "` service", "`ServiceLoader`",
                                classLines(file));
                    }
                }
            }
            Path imports = this.root.resolve(module).resolve(AUTO_CONFIGURATIONS);
            if (Files.isRegularFile(imports)) {
                register(imports, module, "an auto-configuration", "Spring Boot", classLines(imports));
            }
            Path factories = this.root.resolve(module).resolve(SPRING_FACTORIES);
            if (Files.isRegularFile(factories)) {
                String text = Files.readString(factories).replaceAll("\\\\\\R\\s*", "");
                for (String line : text.split("\\R")) {
                    String entry = line.strip();
                    if (entry.isEmpty() || entry.startsWith("#") || !entry.contains("=")) {
                        continue;
                    }
                    List<String> classes = Arrays.stream(entry.substring(entry.indexOf('=') + 1).split(","))
                            .map(String::strip).filter(name -> !name.isEmpty()).toList();
                    String role = simple(entry.substring(0, entry.indexOf('=')).strip());
                    register(factories, module, article(role) + " `" + role + "`", "Spring Boot", classes);
                }
            }
        }
    }

    private void register(Path file, String module, String role, String loader, List<String> classes) {
        Registration registration = new Registration(rel(this.root, file), module, role, loader, classes);
        this.registrations.add(registration);
        for (String name : classes) {
            String owner = topLevelType(name.replace('$', '.'));
            if (owner == null) {
                throw new IllegalStateException(registration.rel() + " names " + name + ", which is not a project type");
            }
            List<Registration> by = this.registeredBy.computeIfAbsent(owner, key -> new ArrayList<>());
            if (!by.contains(registration)) {
                by.add(registration);
            }
        }
    }

    /** A registered class's name as its source spells it: {@code Outer.Inner} for a nested class's {@code Outer$Inner}. */
    private static String registered(String binaryName) {
        return binaryName.substring(binaryName.lastIndexOf('.') + 1).replace('$', '.');
    }

    private static List<String> classLines(Path file) throws IOException {
        return Files.readAllLines(file).stream().map(String::strip).filter(l -> !l.isEmpty() && !l.startsWith("#"))
                .toList();
    }

    private void readConfigurationProperties() {
        for (Type type : this.types) {
            if (type.packageInfo()) {
                continue;
            }
            for (AnnotationTree annotation : type.tree().getModifiers().getAnnotations()) {
                if (!annotationName(annotation).equals("ConfigurationProperties")) {
                    continue;
                }
                for (ExpressionTree argument : annotation.getArguments()) {
                    String prefix = argument instanceof AssignmentTree assignment
                            ? List.of("prefix", "value").contains(assignment.getVariable().toString())
                                    ? stringValue(assignment.getExpression()) : null
                            : stringValue(argument);
                    if (prefix != null) {
                        this.propertiesByPrefix.put(prefix, type);
                    }
                }
            }
        }
    }

    private void collectTypeNames(String prefix, ClassTree type) {
        String name = prefix + type.getSimpleName();
        this.projectTypes.add(name);
        for (Tree member : type.getMembers()) {
            if (member instanceof ClassTree nested) {
                collectTypeNames(name + ".", nested);
            }
        }
    }

    // ---------------------------------------------------------------- pages

    private Map<String, String> pages() throws IOException {
        Map<String, String> pages = new TreeMap<>();
        Map<String, List<Type>> byPackage = new TreeMap<>();
        Map<Type, List<Usage>> usages = new HashMap<>();
        for (Type type : this.types) {
            if (!TITLES.containsKey(type.pkg())) {
                throw new IllegalStateException("package " + type.pkg() + " has no section title; add it to TITLES in"
                        + " factory-app/src/docs/Chapters.java");
            }
            if (RESERVED.stream().anyMatch(chapterPath(type)::startsWith)) {
                throw new IllegalStateException("package " + type.pkg() + " would put its chapters in "
                        + directory(chapterPath(type)) + ", which holds the book's other chapters; rename the package");
            }
            byPackage.computeIfAbsent(type.pkg(), pkg -> new ArrayList<>()).add(type);
            usages.put(type, usages(type));
        }
        for (String pkg : TITLES.keySet()) {
            if (!byPackage.containsKey(pkg)) {
                throw new IllegalStateException("TITLES names package " + pkg + ", which has no types; remove it from"
                        + " factory-app/src/docs/Chapters.java");
            }
        }
        byPackage.values().forEach(list -> list.sort(Comparator.comparing(Type::name)));
        for (Type type : this.types) {
            pages.put(chapterPath(type), chapter(type, usages.get(type), byPackage));
        }
        List<Pack> packs = packs();
        for (Pack pack : packs) {
            pages.put(CHAPTERS + "/agents/" + pack.name() + ".md", packChapter(pack));
        }
        List<Module> reactor = reactor();
        this.scanned = scanned(reactor);
        Set<String> candidates = new TreeSet<>(this.scanned);
        this.units.forEach(unit -> candidates.add(unit.rel()));
        Map<String, ProjectFile> files = projectFiles(candidates);
        for (Module module : reactor) {
            pages.put(module.page(), moduleChapter(module, reactor, byPackage, files, packs));
        }
        for (ProjectFile file : files.values()) {
            pages.put(file.page(), fileChapter(file, files, reactor));
        }
        checkCoverage(reactor, files, packs);
        if (!this.problems.isEmpty()) {
            throw new IllegalStateException(String.join("\n", this.problems));
        }
        List<Section> sections = sections(reactor, byPackage, packs, files);
        pages.put(CHAPTERS + "/README.md", index(sections, reactor, packs, files));
        pages.put(SIDEBAR, sidebar(sections));
        pages.put(CATALOG, catalog(byPackage, usages, packs));
        return pages;
    }

    private String chapter(Type type, List<Usage> usages, Map<String, List<Type>> byPackage) {
        String here = directory(chapterPath(type));
        Unit unit = type.unit();
        List<String> out = new ArrayList<>();
        out.add("# " + type.name());
        out.add("");
        out.add("Package `" + type.pkg() + "`. Source: " + link(here, unit.rel()) + ".");
        out.add("");
        out.add("## The type");
        out.add("");
        String doc = paragraph(type.path());
        if (doc.isEmpty()) {
            this.warnings.add(unit.rel() + " has no Javadoc, so its chapter has no description");
            doc = "There is no Javadoc for `" + type.name() + "` yet.";
        }
        out.add(doc);
        out.add("");
        if (type.packageInfo()) {
            List<Type> members = byPackage.get(type.pkg()).stream().filter(t -> !t.packageInfo()).toList();
            List<String> inside = byPackage.keySet().stream()
                    .filter(p -> p.startsWith(type.pkg() + ".") && p.indexOf('.', type.pkg().length() + 1) < 0)
                    .sorted().toList();
            if (!members.isEmpty()) {
                out.add("Types in this package:");
                out.add("");
                members.forEach(member -> out.add("- [" + member.name() + "](" + member.name() + ".md)"));
                out.add("");
            }
            if (!inside.isEmpty()) {
                out.add("Packages inside it:");
                out.add("");
                for (String pkg : inside) {
                    Type entry = byPackage.get(pkg).stream().filter(Type::packageInfo).findFirst()
                            .orElse(byPackage.get(pkg).getFirst());
                    out.add("- " + link(here, chapterPath(entry), code(pkg)));
                }
                out.add("");
            }
            out.add("## Training");
            out.add("");
            out.add("1. What is the package `" + type.pkg() + "` for?");
            out.add(members.isEmpty() ? "2. Which packages does it hold?" : "2. Which types does it hold?");
            out.add("");
            out.add("### Answers");
            out.add("");
            out.add("1. " + firstSentence(doc));
            out.add("2. " + names(members.isEmpty() ? inside : members.stream().map(Type::name).toList()) + ".");
            out.add("");
            return String.join("\n", out);
        }
        Surface surface = surface(unit, type.tree(), type.path(), type.name());
        Surface hidden = surface.bullets().isEmpty() && surface.beans().isEmpty()
                ? packageSurface(unit, type.tree(), type.path(), type.name()) : null;
        List<String> annotations = annotations(unit, type.tree());
        if (!annotations.isEmpty()) {
            out.add("Annotations: " + annotations.stream().map(Chapters::code).collect(Collectors.joining(", ")) + ".");
            out.add("");
        }
        if (!surface.bullets().isEmpty()) {
            out.add("Public surface:");
            out.add("");
            out.addAll(surface.bullets());
            out.add("");
        }
        if (hidden != null && !hidden.bullets().isEmpty()) {
            out.add("Package-private and protected members:");
            out.add("");
            out.addAll(hidden.bullets());
            out.add("");
        }
        for (String nested : surface.nested()) {
            out.add(nested);
            out.add("");
        }
        if (!surface.beans().isEmpty()) {
            out.add("Beans:");
            out.add("");
            out.addAll(surface.beans());
            out.add("");
        }
        if (this.contractsByFqn.containsKey(type.fqn())) {
            out.add("Tests every implementation runs:");
            out.add("");
            for (TestMethod test : contractTests(unit)) {
                out.add("- `" + test.name() + "`: " + (test.doc().isEmpty() ? capitalize(humanize(test.name())) + "."
                        : firstSentence(test.doc())));
            }
            out.add("");
            List<Unit> runners = this.extenders.getOrDefault(type.fqn(), List.of());
            if (!runners.isEmpty()) {
                out.add("Run by " + list(runners.stream().map(r -> link(here, r.rel(), r.simpleName()) + " in `"
                        + r.module() + "`").toList()) + ".");
                out.add("");
            }
            this.types.stream().filter(t -> !t.packageInfo() && contractFor(t) == unit).findFirst().ifPresent(port -> {
                out.add("The port it proves is [" + port.name() + "](" + relative(here, chapterPath(port)) + ").");
                out.add("");
            });
        }
        Map<String, Type> subs = this.subtypes.getOrDefault(type.fqn(), Map.of());
        String kind = kind(type.tree());
        if (!subs.isEmpty()) {
            String verb = kind.equals("interface") ? "Implemented by " : "Extended by ";
            out.add(verb + list(subs.entrySet().stream()
                    .map(sub -> "[" + sub.getKey() + "](" + relative(here, chapterPath(sub.getValue())) + ")").toList())
                    + ".");
            out.add("");
        }
        for (Registration registration : this.registeredBy.getOrDefault(type.fqn(), List.of())) {
            out.add("Registered as " + registration.role() + " in "
                    + link(here, registration.rel(), registrationName(registration.rel())) + ".");
            out.add("");
        }
        Unit contract = contractFor(type);
        if (contract != null) {
            out.add("The shared test suite for implementations is " + contractLink(here, contract) + ".");
            out.add("");
        }
        if (!usages.isEmpty()) {
            out.add("## Libraries in this chapter");
            out.add("");
            out.add("These types belong to a library. The same explanation is repeated in every chapter that calls them.");
            out.add("");
            for (Usage usage : usages) {
                out.add("- **" + usage.library().label() + ".** " + usage.library().blurb() + " " + usage.sentence());
            }
            out.add("");
        }
        String[] q2 = secondQuestion(type, surface, hidden);
        String[] q3 = thirdQuestion(type, surface, here, subs);
        String[] q4 = embabelQuestion(type, usages);
        out.add("## Training");
        out.add("");
        out.add("1. What is `" + type.name() + "` responsible for?");
        out.add("2. " + q2[0]);
        out.add("3. " + q3[0]);
        if (q4 != null) {
            out.add("4. " + q4[0]);
        }
        out.add("");
        out.add("### Answers");
        out.add("");
        out.add("1. " + firstSentence(doc));
        out.add("2. " + q2[1]);
        out.add("3. " + q3[1]);
        if (q4 != null) {
            out.add("4. " + q4[1]);
        }
        out.add("");
        return String.join("\n", out);
    }

    /**
     * The question on the Embabel and DICE pieces a type uses, answered with where its code uses each
     * class it imports from them, or {@code null} when it uses none.
     */
    private static String[] embabelQuestion(Type type, List<Usage> usages) {
        List<String> pieces = usages.stream().filter(Chapters::embabel)
                .map(usage -> usage.library().label() + ": " + whereUsed(type, usage.names()) + ".").toList();
        return pieces.isEmpty() ? null : new String[] {
            "Which Embabel pieces does `" + type.name() + "` use, and where?", String.join(" ", pieces)};
    }

    private static boolean embabel(Usage usage) {
        return EMBABEL.contains(usage.library().catalog()) && !usage.names().isEmpty();
    }

    /** Where a type's code uses each of {@code names}, the names used in the same places listed together. */
    private static String whereUsed(Type type, List<String> names) {
        Map<String, List<String>> byPlace = new LinkedHashMap<>();
        for (String name : names) {
            String shown = "`" + (annotates(type.tree(), name) ? "@" : "") + name + "`";
            byPlace.computeIfAbsent(places(type, name), place -> new ArrayList<>()).add(shown);
        }
        return byPlace.entrySet().stream().map(entry -> list(entry.getValue()) + entry.getKey())
                .collect(Collectors.joining("; "));
    }

    /**
     * Where a type's code names one class it imports, as the words that follow the class's name: the
     * types that implement or extend it, the members it annotates, and the members whose declaration
     * or body use it. A member of a nested type is named with that type, as {@code Screening.screen}.
     */
    private static String places(Type type, String name) {
        List<String> implementers = new ArrayList<>();
        List<String> extenders = new ArrayList<>();
        List<String> on = new ArrayList<>();
        List<String> in = new ArrayList<>();
        places(type.tree(), "", type.name(), name, implementers, extenders, on, in);
        List<String> parts = new ArrayList<>();
        if (!implementers.isEmpty()) {
            parts.add(", which " + list(implementers) + (implementers.size() == 1 ? " implements" : " implement"));
        }
        if (!extenders.isEmpty()) {
            parts.add(", which " + list(extenders) + (extenders.size() == 1 ? " extends" : " extend"));
        }
        if (!on.isEmpty()) {
            parts.add(" on " + placed(on));
        }
        if (!in.isEmpty()) {
            parts.add(" in " + placed(in));
        }
        if (parts.isEmpty()) {
            return identifiers(type.tree()).contains(name) ? " in `" + type.name() + "`" : " in its Javadoc";
        }
        return String.join(", and", parts);
    }

    private static void places(ClassTree owner, String path, String top, String name, List<String> implementers,
            List<String> extenders, List<String> on, List<String> in) {
        String self = "`" + (path.isEmpty() ? top : path) + "`";
        if (owner.getModifiers().getAnnotations().stream().anyMatch(a -> annotationName(a).equals(name))) {
            on.add(self);
        }
        if (owner.getImplementsClause().stream().anyMatch(t -> head(typeName(t)).equals(name))) {
            (owner.getKind() == Tree.Kind.INTERFACE ? extenders : implementers).add(self);
        }
        if (owner.getExtendsClause() != null && head(typeName(owner.getExtendsClause())).equals(name)) {
            extenders.add(self);
        }
        String prefix = path.isEmpty() ? "" : path + ".";
        for (Tree member : owner.getMembers()) {
            switch (member) {
                case ClassTree nested -> places(nested, prefix + nested.getSimpleName(), top, name, implementers,
                        extenders, on, in);
                case MethodTree method -> {
                    String label = !method.getName().contentEquals("<init>") ? "`" + prefix + method.getName() + "`"
                            : path.isEmpty() ? "the constructor" : "the `" + path + "` constructor";
                    if (method.getModifiers().getAnnotations().stream().anyMatch(a -> annotationName(a).equals(name))) {
                        on.add(label);
                    }
                    else if (uses(name, method.getReturnType(), method.getParameters(), method.getTypeParameters(),
                            method.getThrows(), method.getBody(), method.getDefaultValue())) {
                        in.add(label);
                    }
                }
                case VariableTree field -> {
                    String label = "`" + prefix + field.getName() + "`";
                    if (field.getModifiers().getAnnotations().stream().anyMatch(a -> annotationName(a).equals(name))) {
                        on.add(label);
                    }
                    else if (uses(name, field.getType(), field.getInitializer())) {
                        in.add(label);
                    }
                }
                default -> {
                    if (identifiers(member).contains(name)) {
                        in.add(path.isEmpty() ? "an initializer" : "an initializer of `" + path + "`");
                    }
                }
            }
        }
    }

    private static boolean uses(String name, Object... parts) {
        for (Object part : parts) {
            boolean found = switch (part) {
                case null -> false;
                case Tree tree -> identifiers(tree).contains(name);
                case List<?> trees -> trees.stream().anyMatch(t -> identifiers((Tree) t).contains(name));
                default -> false;
            };
            if (found) {
                return true;
            }
        }
        return false;
    }

    /** Whether {@code name} is used as an annotation anywhere in {@code tree}. */
    private static boolean annotates(Tree tree, String name) {
        boolean[] found = {false};
        new TreeScanner<Void, Void>() {

            @Override
            public Void visitAnnotation(AnnotationTree node, Void unused) {
                found[0] |= annotationName(node).equals(name);
                return super.visitAnnotation(node, unused);
            }
        }.scan(tree, null);
        return found[0];
    }

    /** Places as a list, the first PLACES_SHOWN and how many more there are. */
    private static String placed(List<String> places) {
        List<String> distinct = List.copyOf(new LinkedHashSet<>(places));
        if (distinct.size() <= PLACES_SHOWN + 1) {
            return list(distinct);
        }
        return String.join(", ", distinct.subList(0, PLACES_SHOWN)) + " and " + (distinct.size() - PLACES_SHOWN) + " more";
    }

    private String[] secondQuestion(Type type, Surface surface, Surface hidden) {
        String name = type.name();
        String kind = kind(type.tree());
        if (this.contractsByFqn.containsKey(type.fqn())) {
            return new String[] {"Which tests does `" + name + "` run against each implementation?",
                names(contractTests(type.unit()).stream().map(TestMethod::name).toList()) + "."};
        }
        if (!surface.methods().isEmpty()) {
            String noun = kind.equals("annotation") ? "elements does `" + name + "` take" : "methods does `" + name
                    + "` expose";
            return new String[] {"Which " + noun + "?", names(surface.methods()) + "."};
        }
        if (!surface.beanNames().isEmpty()) {
            return new String[] {"Which beans does `" + name + "` define?", names(surface.beanNames()) + "."};
        }
        if (kind.equals("record")) {
            return new String[] {"How is a `" + name + "` constructed?", "`" + surface.canonical() + "`"};
        }
        if (!surface.constants().isEmpty()) {
            return new String[] {"Which values does `" + name + "` have?", names(surface.constants()) + "."};
        }
        if (!surface.rules().isEmpty()) {
            return new String[] {"Which rules does `" + name + "` hold?", names(surface.rules()) + "."};
        }
        if (!surface.fields().isEmpty()) {
            return new String[] {"Which fields does `" + name + "` expose?", names(surface.fields()) + "."};
        }
        if (!surface.nestedNames().isEmpty()) {
            return new String[] {"Which types does `" + name + "` nest?", names(surface.nestedNames()) + "."};
        }
        if (hidden != null && !hidden.methods().isEmpty()) {
            return new String[] {"Which package-private or protected methods does `" + name + "` declare?",
                names(hidden.methods()) + "."};
        }
        Type parent = type.tree().getExtendsClause() == null ? null
                : Optional.ofNullable(resolve(type.unit(), typeName(type.tree().getExtendsClause())))
                        .map(this::topLevelType).map(this.typesByFqn::get).orElse(null);
        if (parent != null) {
            List<String> overrides = type.tree().getMembers().stream()
                    .filter(m -> m instanceof MethodTree method && annotated(method, "Override"))
                    .map(m -> ((MethodTree) m).getName().toString()).distinct().toList();
            return new String[] {"Which class does `" + name + "` extend?", "[" + parent.name() + "]("
                + relative(directory(chapterPath(type)), chapterPath(parent)) + ")"
                + (overrides.isEmpty() ? "." : ", overriding " + names(overrides) + ".")};
        }
        return new String[] {"Where does `" + name + "` live?", "`" + type.unit().rel() + "`."};
    }

    private String[] thirdQuestion(Type type, Surface surface, String here, Map<String, Type> subs) {
        List<Unit> runners = this.extenders.getOrDefault(type.fqn(), List.of());
        if (!runners.isEmpty()) {
            return new String[] {"Which test classes run `" + type.name() + "`?",
                list(runners.stream().map(r -> link(here, r.rel(), r.simpleName()) + " in `" + r.module() + "`").toList())
                        + ". Each extends it and supplies its own subject."};
        }
        List<TestFile> files = testFiles(type);
        List<Map.Entry<TestFile, TestMethod>> tests = new ArrayList<>();
        files.forEach(file -> file.tests().forEach(test -> tests.add(Map.entry(file, test))));
        if (!tests.isEmpty()) {
            Map.Entry<TestFile, TestMethod> chosen = tests.stream().filter(t -> !t.getValue().doc().isEmpty())
                    .findFirst().orElse(tests.getFirst());
            TestFile file = chosen.getKey();
            TestMethod test = chosen.getValue();
            StringBuilder answer = new StringBuilder("`" + test.name() + "` in " + link(here, file.unit().rel()));
            if (test.doc().isEmpty()) {
                answer.append(" is the first test of `").append(type.name())
                        .append("`. It exercises the behavior named by that method: ").append(humanize(test.name()))
                        .append('.');
            }
            else {
                answer.append(": ").append(test.doc());
            }
            List<String> others = file.tests().stream().map(TestMethod::name).filter(n -> !n.equals(test.name()))
                    .toList();
            if (!others.isEmpty()) {
                answer.append(" Other tests in that file: ").append(names(others)).append('.');
            }
            for (TestFile other : files) {
                if (other != file && !other.tests().isEmpty()) {
                    answer.append(" Tests in ").append(link(here, other.unit().rel())).append(": ")
                            .append(names(other.tests().stream().map(TestMethod::name).toList())).append('.');
                }
            }
            appendContracts(answer, files, here);
            return new String[] {"What does the test `" + test.name() + "` cover?", answer.toString()};
        }
        if (!files.isEmpty()) {
            StringBuilder answer = new StringBuilder();
            for (TestFile file : files) {
                if (file.contract() != null) {
                    answer.append(answer.isEmpty() ? "" : " ").append(link(here, file.unit().rel())).append(" runs the ")
                            .append(file.contractTests()).append(" tests of ").append(contractLink(here, file.contract()))
                            .append(" against `").append(type.name()).append("`.");
                }
            }
            if (!answer.isEmpty()) {
                return new String[] {"Which suite tests `" + type.name() + "`?", answer.toString()};
            }
        }
        List<Map.Entry<Unit, TestMethod>> linked = this.linkedTests.getOrDefault(type.fqn(), List.of());
        if (!linked.isEmpty()) {
            Map.Entry<Unit, TestMethod> chosen = linked.getFirst();
            return new String[] {"What does the test `" + chosen.getValue().name() + "` cover?",
                "`" + chosen.getValue().name() + "` in " + link(here, chosen.getKey().rel()) + ": "
                        + chosen.getValue().doc()};
        }
        if (kind(type.tree()).equals("interface") && !subs.isEmpty()) {
            return new String[] {"Which classes implement `" + type.name() + "`?",
                names(new ArrayList<>(subs.keySet())) + "."};
        }
        Map<String, Type> users = this.users.getOrDefault(type.fqn(), Map.of());
        if (!users.isEmpty()) {
            List<String> links = users.values().stream()
                    .map(user -> "[" + user.name() + "](" + relative(here, chapterPath(user)) + ")").toList();
            return new String[] {"Which project types use `" + type.name() + "`?", shown(links) + "."};
        }
        List<Registration> registered = this.registeredBy.getOrDefault(type.fqn(), List.of());
        if (!registered.isEmpty()) {
            return new String[] {"How is `" + type.name() + "` registered?", registered.stream()
                .map(r -> link(here, r.rel(), registrationName(r.rel())) + " in `" + r.module() + "` names it, so "
                        + r.loader() + " loads it as " + r.role() + ".")
                .collect(Collectors.joining(" "))};
        }
        Map<String, Unit> exercised = this.testUsers.getOrDefault(type.fqn(), Map.of());
        if (!exercised.isEmpty()) {
            return new String[] {"Which tests use `" + type.name() + "`?",
                shown(exercised.values().stream().map(u -> link(here, u.rel(), u.simpleName())).toList()) + "."};
        }
        MethodTree richest = type.tree() == null ? null : type.tree().getMembers().stream()
                .filter(m -> m instanceof MethodTree method && annotated(method, "Bean")).map(MethodTree.class::cast)
                .max(Comparator.comparingInt(m -> m.getParameters().size())).orElse(null);
        if (richest != null && !richest.getParameters().isEmpty()) {
            return new String[] {"What does the `" + richest.getName() + "` bean of `" + type.name() + "` take?",
                "`" + richest.getName() + "` takes " + list(richest.getParameters().stream()
                    .map(p -> "`" + p.getName() + "` (" + code(source(type.unit(), p.getType())) + ")").toList())
                    + ", which Spring injects. Source: " + link(here, type.unit().rel()) + "."};
        }
        String traced = !surface.methods().isEmpty() ? surface.methods().getFirst()
                : !surface.beanNames().isEmpty() ? surface.beanNames().getFirst() : type.name();
        List<String> calls = calls(type.unit(), methodBody(type.tree(), traced.equals(type.name()) ? "<init>" : traced));
        String question = "Trace `" + traced + "`. There is no unit test named for this type.";
        if (calls.isEmpty()) {
            return new String[] {question, "Open " + link(here, type.unit().rel()) + " and follow `" + traced + "`."};
        }
        return new String[] {question,
            "`" + traced + "` calls " + names(calls) + ". Source: " + link(here, type.unit().rel()) + "."};
    }

    private void appendContracts(StringBuilder answer, List<TestFile> files, String here) {
        Set<Unit> seen = new LinkedHashSet<>();
        for (TestFile file : files) {
            if (file.contract() != null && seen.add(file.contract())) {
                answer.append(" ").append(link(here, file.unit().rel(), file.unit().simpleName()))
                        .append(" also runs the ").append(file.contractTests()).append(" tests of ")
                        .append(contractLink(here, file.contract())).append('.');
            }
        }
    }

    // ---------------------------------------------------------------- surface

    private record Surface(List<String> bullets, List<String> nested, List<String> beans, List<String> methods,
            List<String> beanNames, List<String> constants, List<String> fields, List<String> rules,
            List<String> nestedNames, String canonical) {
    }

    private Surface surface(Unit unit, ClassTree type, TreePath path, String display) {
        String kind = kind(type);
        boolean implicitlyPublic = kind.equals("interface") || kind.equals("annotation");
        List<String> bullets = new ArrayList<>();
        List<String> nested = new ArrayList<>();
        List<String> beans = new ArrayList<>();
        List<String> methods = new ArrayList<>();
        List<String> beanNames = new ArrayList<>();
        List<String> constants = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        List<String> rules = new ArrayList<>();
        List<String> nestedNames = new ArrayList<>();
        List<VariableTree> components = new ArrayList<>();
        for (Tree member : type.getMembers()) {
            TreePath memberPath = new TreePath(path, member);
            switch (member) {
                case VariableTree field when kind.equals("record") && !has(field, Modifier.STATIC) ->
                    components.add(field);
                case VariableTree field when kind.equals("enum") && enumConstant(type, field) -> {
                    constants.add(field.getName().toString());
                    bullets.add(bullet(enumConstantText(unit, field), memberPath));
                }
                case VariableTree field when implicitlyPublic || has(field, Modifier.PUBLIC) -> {
                    bullets.add(fieldBullet(unit, field, memberPath, ""));
                    fields.add(field.getName().toString());
                    if (field.getModifiers().getAnnotations().stream().anyMatch(a -> annotationName(a).equals("ArchTest"))) {
                        rules.add(field.getName().toString());
                    }
                }
                case MethodTree method -> {
                    boolean constructor = method.getName().contentEquals("<init>");
                    if (constructor && (kind.equals("enum") || kind.equals("record") && canonical(unit, method,
                            components))) {
                        continue;
                    }
                    boolean visible = implicitlyPublic ? !has(method, Modifier.PRIVATE) : has(method, Modifier.PUBLIC);
                    if (visible) {
                        bullets.add(bullet(signature(unit, method, display), memberPath));
                        if (!constructor && !methods.contains(method.getName().toString())) {
                            methods.add(method.getName().toString());
                        }
                    }
                    else if (annotated(method, "Bean")) {
                        String conditions = method.getModifiers().getAnnotations().stream()
                                .filter(a -> annotationName(a).startsWith("Conditional"))
                                .map(a -> code(source(unit, a))).collect(Collectors.joining(" and "));
                        String text = code(signature(unit, method, display))
                                + (conditions.isEmpty() ? "" : " when " + conditions);
                        String doc = firstSentence(paragraph(memberPath));
                        beans.add("- " + text + (doc.isEmpty() ? "" : ": " + doc));
                        beanNames.add(method.getName().toString());
                    }
                }
                case ClassTree inner when implicitlyPublic || has(inner, Modifier.PUBLIC) -> {
                    nested.addAll(nestedSection(unit, inner, memberPath, display + "." + inner.getSimpleName()));
                    nestedNames.add(inner.getSimpleName().toString());
                }
                default -> {
                }
            }
        }
        String canonical = null;
        if (kind.equals("record")) {
            canonical = type.getSimpleName() + "(" + components.stream().map(c -> parameter(unit, c))
                    .collect(Collectors.joining(", ")) + ")";
            bullets.addFirst("- " + code(canonical));
        }
        return new Surface(bullets, nested, beans, methods, beanNames, constants, fields, rules, nestedNames, canonical);
    }

    /**
     * What a type with no public surface gives its package and its subclasses: its non-private fields and
     * methods, leaving out constructors, tests and test lifecycle methods.
     */
    private Surface packageSurface(Unit unit, ClassTree type, TreePath path, String display) {
        List<String> bullets = new ArrayList<>();
        List<String> methods = new ArrayList<>();
        for (Tree member : type.getMembers()) {
            TreePath memberPath = new TreePath(path, member);
            switch (member) {
                case VariableTree field when !has(field, Modifier.PRIVATE) ->
                    bullets.add(fieldBullet(unit, field, memberPath, has(field, Modifier.PROTECTED) ? "protected " : ""));
                case MethodTree method when !has(method, Modifier.PRIVATE) && !method.getName().contentEquals("<init>")
                        && method.getModifiers().getAnnotations().stream().map(Chapters::annotationName)
                                .noneMatch(a -> TEST_ANNOTATIONS.contains(a) || LIFECYCLE_ANNOTATIONS.contains(a)) -> {
                    String modifiers = (has(method, Modifier.PROTECTED) ? "protected " : "")
                            + (has(method, Modifier.ABSTRACT) ? "abstract " : "");
                    bullets.add(bullet(modifiers + signature(unit, method, display), memberPath));
                    if (!methods.contains(method.getName().toString())) {
                        methods.add(method.getName().toString());
                    }
                }
                default -> {
                }
            }
        }
        return new Surface(bullets, List.of(), List.of(), methods, List.of(), List.of(), List.of(), List.of(), List.of(),
                null);
    }

    /** A field's bullet; an ArchUnit rule without Javadoc is described by the reason it gives. */
    private String fieldBullet(Unit unit, VariableTree field, TreePath path, String modifiers) {
        String doc = firstSentence(paragraph(path));
        String reason = doc.isEmpty() ? because(field.getInitializer()) : null;
        if (reason != null) {
            doc = "Because " + reason + (reason.endsWith(".") ? "" : ".");
        }
        return "- " + code(modifiers + fieldText(unit, field)) + (doc.isEmpty() ? "" : ": " + doc);
    }

    /** The reason an ArchUnit rule gives in {@code because(...)}, or null. */
    private static String because(Tree initializer) {
        if (initializer == null) {
            return null;
        }
        String[] reason = {null};
        new TreeScanner<Void, Void>() {

            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void unused) {
                if (node.getMethodSelect() instanceof MemberSelectTree select
                        && select.getIdentifier().contentEquals("because") && node.getArguments().size() == 1) {
                    reason[0] = stringValue(node.getArguments().getFirst());
                }
                return super.visitMethodInvocation(node, unused);
            }
        }.scan(initializer, null);
        return reason[0];
    }

    /** A string constant as the source writes it: a literal, or literals joined with {@code +}; else null. */
    private static String stringValue(Tree tree) {
        return switch (tree) {
            case com.sun.source.tree.LiteralTree literal when literal.getValue() instanceof String text -> text;
            case BinaryTree binary when binary.getKind() == Tree.Kind.PLUS -> {
                String left = stringValue(binary.getLeftOperand());
                String right = stringValue(binary.getRightOperand());
                yield left == null || right == null ? null : left + right;
            }
            case ParenthesizedTree parenthesized -> stringValue(parenthesized.getExpression());
            case null, default -> null;
        };
    }

    private List<TestMethod> contractTests(Unit contract) {
        ClassTree suite = topLevel(contract);
        return testMethods(contract, suite, new TreePath(new TreePath(contract.tree()), suite));
    }

    private String contractLink(String here, Unit contract) {
        Type type = this.typesByFqn.get(contract.pkg() + "." + contract.simpleName());
        return "[" + contract.simpleName() + "](" + relative(here, chapterPath(type)) + ")";
    }

    /** A registration file's path inside its module's resources. */
    private static String registrationName(String rel) {
        return rel.substring(rel.indexOf("/src/main/resources/") + "/src/main/resources/".length());
    }

    private List<String> nestedSection(Unit unit, ClassTree inner, TreePath path, String display) {
        Surface surface = surface(unit, inner, path, inner.getSimpleName().toString());
        String doc = firstSentence(paragraph(path));
        List<String> out = new ArrayList<>();
        StringBuilder heading = new StringBuilder("Nested " + kind(inner) + " `" + display + "`");
        heading.append(doc.isEmpty() ? (surface.bullets().isEmpty() ? "." : ":") : ": " + doc);
        if (!surface.bullets().isEmpty()) {
            heading.append("\n\n").append(String.join("\n", surface.bullets()));
        }
        out.add(heading.toString());
        out.addAll(surface.nested());
        return out;
    }

    private String bullet(String text, TreePath path) {
        String doc = firstSentence(paragraph(path));
        return "- " + code(text) + (doc.isEmpty() ? "" : ": " + doc);
    }

    private String signature(Unit unit, MethodTree method, String typeName) {
        StringBuilder out = new StringBuilder();
        if (has(method, Modifier.STATIC)) {
            out.append("static ");
        }
        if (has(method, Modifier.DEFAULT)) {
            out.append("default ");
        }
        if (!method.getTypeParameters().isEmpty()) {
            out.append('<').append(method.getTypeParameters().stream().map(t -> source(unit, t))
                    .collect(Collectors.joining(", "))).append("> ");
        }
        boolean constructor = method.getName().contentEquals("<init>");
        if (!constructor) {
            out.append(source(unit, method.getReturnType())).append(' ');
        }
        out.append(constructor ? typeName : method.getName()).append('(')
                .append(method.getParameters().stream().map(p -> parameter(unit, p)).collect(Collectors.joining(", ")))
                .append(')');
        if (method.getDefaultValue() != null) {
            out.append(" default ").append(source(unit, method.getDefaultValue()));
        }
        return out.toString();
    }

    /** A parameter or record component as written, without its annotations or {@code final}. */
    private String parameter(Unit unit, VariableTree variable) {
        long start = this.positions.getStartPosition(unit.tree(), variable.getType());
        long end = this.positions.getEndPosition(unit.tree(), variable);
        if (start < 0 || end <= start) {
            return variable.getType() + " " + variable.getName();
        }
        return collapse(unit.text().substring((int) start, (int) end));
    }

    private String fieldText(Unit unit, VariableTree field) {
        String text = source(unit, field.getType()) + " " + field.getName();
        if (field.getInitializer() != null) {
            String value = source(unit, field.getInitializer());
            if (value.length() <= 70) {
                text += " = " + value;
            }
        }
        return text;
    }

    private String enumConstantText(Unit unit, VariableTree constant) {
        NewClassTree creation = (NewClassTree) constant.getInitializer();
        if (creation.getArguments().isEmpty()) {
            return constant.getName().toString();
        }
        String text = constant.getName() + "(" + creation.getArguments().stream().map(a -> source(unit, a))
                .collect(Collectors.joining(", ")) + ")";
        return text.length() <= 70 ? text : constant.getName().toString();
    }

    /** In an enum, a field created with {@code new} of the enum itself can only be one of its constants. */
    private static boolean enumConstant(ClassTree type, VariableTree field) {
        return field.getInitializer() instanceof NewClassTree creation
                && typeName(creation.getIdentifier()).equals(type.getSimpleName().toString());
    }

    private boolean canonical(Unit unit, MethodTree constructor, List<VariableTree> components) {
        if (constructor.getParameters().size() != components.size()) {
            return false;
        }
        for (int i = 0; i < components.size(); i++) {
            if (!source(unit, constructor.getParameters().get(i).getType())
                    .equals(source(unit, components.get(i).getType()))) {
                return false;
            }
        }
        return true;
    }

    private List<String> annotations(Unit unit, ClassTree type) {
        return type.getModifiers().getAnnotations().stream()
                .filter(a -> !Set.of("SuppressWarnings", "Generated").contains(annotationName(a)))
                .map(a -> source(unit, a)).toList();
    }

    // ---------------------------------------------------------------- libraries

    private List<Usage> usages(Type type) {
        Map<Library, List<String>> found = new LinkedHashMap<>();
        for (String imported : type.unit().imports()) {
            Library library = libraryOf(imported, type.unit().rel());
            if (library != null) {
                found.computeIfAbsent(library, key -> new ArrayList<>()).add(simple(imported));
            }
        }
        if (type.packageInfo()) {
            return found.entrySet().stream().map(entry -> new Usage(entry.getKey(),
                    "The package is annotated with `" + entry.getValue().getFirst() + "`.", entry.getKey().catalog(),
                    entry.getValue())).toList();
        }
        Set<String> implemented = new LinkedHashSet<>();
        type.tree().getImplementsClause().forEach(t -> implemented.add(head(typeName(t))));
        String extended = type.tree().getExtendsClause() == null ? null : head(typeName(type.tree().getExtendsClause()));
        Set<String> constructorTypes = new LinkedHashSet<>();
        Map<String, String> methodTypes = new LinkedHashMap<>();
        boolean implicitlyPublic = List.of("interface", "annotation").contains(kind(type.tree()));
        for (Tree member : type.tree().getMembers()) {
            if (member instanceof VariableTree component && kind(type.tree()).equals("record")
                    && !has(component, Modifier.STATIC)) {
                constructorTypes.addAll(identifiers(component.getType()));
            }
            if (member instanceof MethodTree method
                    && (implicitlyPublic ? !has(method, Modifier.PRIVATE) : has(method, Modifier.PUBLIC))) {
                Set<String> names = new LinkedHashSet<>();
                if (method.getReturnType() != null) {
                    names.addAll(identifiers(method.getReturnType()));
                }
                method.getParameters().forEach(p -> names.addAll(identifiers(p.getType())));
                method.getTypeParameters().forEach(p -> names.addAll(identifiers(p)));
                if (method.getName().contentEquals("<init>")) {
                    constructorTypes.addAll(names);
                }
                else {
                    names.forEach(n -> methodTypes.putIfAbsent(n, method.getName().toString()));
                }
            }
        }
        String name = type.name();
        List<Usage> usages = new ArrayList<>();
        for (Map.Entry<Library, List<String>> entry : found.entrySet()) {
            List<String> simples = entry.getValue();
            String sentence = simples.stream().filter(implemented::contains).findFirst()
                    .map(s -> name + " implements `" + s + "`.")
                    .or(() -> simples.stream().filter(s -> s.equals(extended)).findFirst()
                            .map(s -> name + " extends `" + s + "`."))
                    .or(() -> simples.stream().filter(constructorTypes::contains).findFirst()
                            .map(s -> "The `" + name + "` constructor takes `" + s + "`."))
                    .or(() -> simples.stream().filter(methodTypes::containsKey).findFirst()
                            .map(s -> "`" + name + "." + methodTypes.get(s) + "` uses `" + s + "`."))
                    .orElse(name + " uses `" + simples.getFirst() + "` in this file.");
            if (EMBABEL.contains(entry.getKey().catalog())) {
                sentence = "In `" + name + "`: " + whereUsed(type, simples) + ".";
            }
            usages.add(new Usage(entry.getKey(), sentence, entry.getKey().catalog(), simples));
        }
        Set<String> referenced = referencedTypes(type.unit());
        for (Map.Entry<String, Indirect> indirect : INDIRECT.entrySet()) {
            Library library = LIBRARIES.stream().filter(l -> indirect.getValue().library().equals(l.label()))
                    .findFirst().orElseThrow();
            if (!type.fqn().equals(indirect.getKey()) && referenced.contains(indirect.getKey())
                    && !found.containsKey(library)) {
                usages.add(new Usage(library, indirect.getValue().sentence().formatted(name),
                        library.catalog() + indirect.getValue().catalogSuffix(), List.of()));
            }
        }
        return usages;
    }

    private static Library library(String label, String catalog, String blurb, String... imports) {
        return new Library(label, catalog, blurb, List.of(imports));
    }

    private static Library libraryOf(String imported, String where) {
        Library best = null;
        int length = -1;
        for (Library library : LIBRARIES) {
            for (String name : library.imports()) {
                boolean matches = name.endsWith(".") ? imported.startsWith(name)
                        : imported.equals(name) || imported.startsWith(name + ".");
                if (matches && name.length() > length) {
                    best = library;
                    length = name.length();
                }
            }
        }
        boolean notLibrary = NOT_LIBRARIES.stream().anyMatch(imported::startsWith);
        if (best == null && notLibrary) {
            return null;
        }
        if (best == null || best.label() == null) {
            throw new IllegalStateException(where + " imports " + imported + ", which no library entry covers; add"
                    + " one to LIBRARIES in factory-app/src/docs/Chapters.java");
        }
        return best;
    }

    private Set<String> referencedTypes(Unit unit) {
        Set<String> referenced = new HashSet<>();
        new TreeScanner<Void, Void>() {

            @Override
            public Void visitIdentifier(IdentifierTree node, Void unused) {
                String resolved = resolve(unit, node.getName().toString());
                if (resolved != null) {
                    referenced.add(resolved);
                }
                return null;
            }
        }.scan(unit.tree(), null);
        return referenced;
    }

    // ---------------------------------------------------------------- tests

    private List<TestFile> testFiles(Type type) {
        List<TestFile> files = new ArrayList<>();
        for (String suffix : List.of("Test", "IT")) {
            List<Unit> candidates = this.testUnits.getOrDefault(type.name() + suffix, List.of());
            Unit chosen = candidates.stream().filter(u -> u.pkg().equals(type.pkg()))
                    .min(Comparator.comparing((Unit u) -> !u.module().equals(type.unit().module()))).orElse(null);
            if (chosen == null) {
                chosen = candidates.stream().filter(u -> type.fqn().equals(resolve(u, type.name()))).findFirst()
                        .orElse(null);
            }
            if (chosen == null) {
                continue;
            }
            ClassTree top = topLevel(chosen);
            if (top == null) {
                continue;
            }
            List<TestMethod> tests = testMethods(chosen, top, new TreePath(new TreePath(chosen.tree()), top));
            Unit contract = null;
            int contractTests = 0;
            if (top.getExtendsClause() != null) {
                contract = this.contractsByFqn.get(resolve(chosen, typeName(top.getExtendsClause())));
                if (contract != null) {
                    ClassTree suite = topLevel(contract);
                    contractTests = testMethods(contract, suite, new TreePath(new TreePath(contract.tree()), suite))
                            .size();
                }
            }
            files.add(new TestFile(chosen, tests, contract, contractTests));
        }
        return files;
    }

    private List<TestMethod> testMethods(Unit unit, ClassTree type, TreePath path) {
        List<TestMethod> tests = new ArrayList<>();
        for (Tree member : type.getMembers()) {
            TreePath memberPath = new TreePath(path, member);
            if (member instanceof MethodTree method && method.getModifiers().getAnnotations().stream()
                    .anyMatch(a -> TEST_ANNOTATIONS.contains(annotationName(a)))) {
                Set<String> links = new LinkedHashSet<>();
                DocCommentTree doc = this.docs.getDocCommentTree(memberPath);
                for (DocTree node : doc == null ? List.<DocTree>of() : doc.getFullBody()) {
                    if (node instanceof LinkTree link && link.getReference() != null) {
                        String signature = link.getReference().getSignature();
                        String target = signature.contains("#") ? signature.substring(0, signature.indexOf('#'))
                                : signature;
                        String resolved = target.isEmpty() ? null : resolve(unit, target);
                        if (resolved != null && this.typesByFqn.containsKey(resolved)) {
                            links.add(resolved);
                        }
                    }
                }
                tests.add(new TestMethod(method.getName().toString(), paragraph(memberPath), links));
            }
            if (member instanceof ClassTree nested) {
                tests.addAll(testMethods(unit, nested, memberPath));
            }
        }
        return tests;
    }

    private Unit contractFor(Type type) {
        return this.contractsByFqn.values().stream().filter(c -> c.simpleName().equals(type.name() + "Contract"))
                .filter(c -> type.fqn().equals(resolve(c, type.name()))).findFirst().orElse(null);
    }

    // ---------------------------------------------------------------- calls

    private static Tree methodBody(ClassTree type, String name) {
        for (Tree member : type.getMembers()) {
            if (member instanceof MethodTree method && method.getName().contentEquals(name) && method.getBody() != null) {
                return method.getBody();
            }
        }
        return null;
    }

    private List<String> calls(Unit unit, Tree body) {
        if (body == null) {
            return List.of();
        }
        TreeMap<Long, String> found = new TreeMap<>();
        new TreeScanner<Void, Void>() {

            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void unused) {
                Tree select = node.getMethodSelect();
                String name = select instanceof MemberSelectTree member ? member.getIdentifier().toString()
                        : select instanceof IdentifierTree identifier ? identifier.getName().toString() : null;
                if (name != null && !name.equals("super") && !name.equals("this")) {
                    found.put(Chapters.this.positions.getEndPosition(unit.tree(), select), name);
                }
                return super.visitMethodInvocation(node, unused);
            }

            @Override
            public Void visitClass(ClassTree node, Void unused) {
                return null;
            }
        }.scan(body, null);
        return new ArrayList<>(new LinkedHashSet<>(found.values()));
    }

    // ---------------------------------------------------------------- packs

    private List<Pack> packs() throws IOException {
        List<Pack> packs = new ArrayList<>();
        for (String module : this.modules) {
            Path agents = this.root.resolve(module).resolve("src/main/resources/agents");
            if (!Files.isDirectory(agents)) {
                continue;
            }
            try (Stream<Path> dirs = Files.list(agents)) {
                for (Path dir : dirs.filter(d -> Files.isRegularFile(d.resolve("agent.md"))).sorted().toList()) {
                    List<String> lines = Files.readAllLines(dir.resolve("agent.md"));
                    int end = lines.isEmpty() ? 0 : lines.subList(1, lines.size()).indexOf("---") + 1;
                    if (end < 1 || !lines.getFirst().equals("---")) {
                        throw new IllegalStateException(rel(this.root, dir.resolve("agent.md"))
                                + " has no front matter between --- lines");
                    }
                    List<String> front = lines.subList(1, end);
                    String id = yamlValue(front, "id");
                    Path template = agents.resolveSibling("prompts").resolve(id + ".jinja");
                    if (!Files.isRegularFile(template)) {
                        throw new IllegalStateException(rel(this.root, dir.resolve("agent.md")) + " has id " + id
                                + ", but " + rel(this.root, template) + " does not exist");
                    }
                    Path system = template.resolveSibling(id + ".system.jinja");
                    boolean hasSystem = Files.isRegularFile(system);
                    String firstLine = Files.readAllLines(hasSystem ? system : template).stream()
                            .filter(l -> !l.isBlank()).findFirst().orElse("").strip();
                    packs.add(new Pack(dir.getFileName().toString(), rel(this.root, dir), id,
                            yamlValue(front, "model-role"), String.join("\n", front), firstLine,
                            rel(this.root, template), hasSystem ? rel(this.root, system) : "",
                            templateValues(Files.readString(template)),
                            hasSystem ? templateValues(Files.readString(system)) : List.of()));
                }
            }
        }
        return packs;
    }

    private static String yamlValue(List<String> front, String key) {
        return front.stream().filter(l -> l.startsWith(key + ":")).findFirst()
                .map(l -> l.substring(key.length() + 1).strip().replaceAll("^[\"']|[\"']$", "")).orElse("");
    }

    /** A top-level list, written inline as {@code [a, b]} or as the {@code - item} lines under its key. */
    private static List<String> yamlList(List<String> front, String key) {
        String inline = yamlValue(front, key);
        if (inline.startsWith("[")) {
            return Arrays.stream(inline.replaceAll("^\\[|]$", "").split(",")).map(String::strip)
                    .filter(item -> !item.isEmpty()).toList();
        }
        return yamlBlock(front, key).stream().filter(l -> l.strip().startsWith("- "))
                .map(l -> l.strip().substring(2).strip()).toList();
    }

    /** The indented lines under a top-level key, without their comments. */
    private static List<String> yamlBlock(List<String> front, String key) {
        int at = front.indexOf(front.stream().filter(l -> l.startsWith(key + ":")).findFirst().orElse(""));
        List<String> block = new ArrayList<>();
        for (int i = at + 1; at >= 0 && i < front.size(); i++) {
            String line = front.get(i);
            if (!line.isBlank() && !Character.isWhitespace(line.charAt(0))) {
                break;
            }
            if (!line.isBlank() && !line.strip().startsWith("#")) {
                block.add(line);
            }
        }
        return block;
    }

    /** The values a Jinja template reads, in the order it first reads them, leaving out its loops' own names. */
    private static List<String> templateValues(String template) {
        Set<String> loops = new HashSet<>();
        Matcher loop = JINJA_LOOP.matcher(template);
        while (loop.find()) {
            loops.add(loop.group(1));
        }
        Set<String> values = new LinkedHashSet<>();
        Matcher read = JINJA_READ.matcher(template);
        while (read.find()) {
            String value = read.group(1) != null ? read.group(1) : read.group(2) != null ? read.group(2) : read.group(3);
            if (!loops.contains(value)) {
                values.add(value);
            }
        }
        return List.copyOf(values);
    }

    private String packChapter(Pack pack) {
        String here = CHAPTERS + "/agents";
        boolean system = !pack.system().isEmpty();
        String firstOf = system ? "system template" : "prompt template";
        List<String> out = new ArrayList<>();
        out.add("# " + pack.name());
        out.add("");
        out.add("Project prompt pack. Files: " + list(pack.files().stream().map(f -> link(here, f)).toList()) + ".");
        out.add("");
        out.add("## The type");
        out.add("");
        out.add("Agent id `" + pack.id() + "`. Model role `" + pack.role() + "`. `AgentPacks` reads `agent.md`, which"
                + " must set `id` and `model-role`, and requires the prompt template `prompts/" + pack.id()
                + ".jinja`, which Embabel renders with Jinja for each try of the step, " + reads(pack.values()) + ". "
                + (system ? "Its system template `prompts/" + pack.id() + ".system.jinja`, "
                        + (pack.systemValues().isEmpty() ? "which reads none of them," : reads(pack.systemValues()) + ",")
                        + " is rendered into Embabel's system prompt, which Embabel sends in one system message with"
                        + " the step's memory and the reply's format, ahead of the message the prompt template"
                        + " renders. "
                        : "")
                + "A `human` block in the front matter holds the rules"
                + " that stop the run at this agent's step for a person's decision, with the page, outcomes, answer"
                + " form and inboxes of each; "
                + (pack.frontMatter().lines().anyMatch(l -> l.startsWith("human:")) ? "this pack's are below."
                        : "this pack has none, so its step never waits for one."));
        out.add("");
        out.add("Front matter:");
        out.add("");
        out.add("```yaml");
        out.add(pack.frontMatter());
        out.add("```");
        out.add("");
        out.add(Character.toUpperCase(firstOf.charAt(0)) + firstOf.substring(1) + ", first line:");
        out.add("");
        out.add(pack.firstLine());
        out.add("");
        out.add("## Training");
        out.add("");
        out.add("1. What model role does the `" + pack.name() + "` pack use?");
        out.add("2. What is the first line of the " + firstOf + "?");
        out.add("3. Who loads this pack?");
        out.add("4. Which Embabel pieces does a call through this pack run on?");
        out.add("");
        out.add("### Answers");
        out.add("");
        out.add("1. `" + pack.role() + "`.");
        out.add("2. " + pack.firstLine());
        out.add("3. `AgentPacks` reads every `classpath*:agents/*/agent.md` at startup and checks that its template"
                + " `prompts/<id>.jinja` exists; each try of the step asks Embabel for the agent's object through"
                + " that template, on the model the agent's role resolves to.");
        out.add("4. " + packPieces(pack));
        out.add("");
        return String.join("\n", out);
    }

    /** What a template reads, as a pack chapter says it. */
    private static String reads(List<String> values) {
        return values.isEmpty() ? "which reads none of the step's values"
                : "from " + (values.size() == 1 ? "the value " : "the values ") + list(values.stream().map(v -> "`" + v + "`").toList());
    }

    /**
     * The Embabel and DICE pieces a call through a pack runs on, read from its front matter and
     * templates. An {@code improvement.} pack is the improvement agent's, which asks it on a bare
     * prompt runner; every other pack is a step of the factory pass.
     */
    private static String packPieces(Pack pack) {
        boolean improvement = pack.id().startsWith("improvement.");
        List<String> front = pack.frontMatter().lines().toList();
        List<String> out = new ArrayList<>();
        out.add((improvement ? "`ImprovementAgent`'s `judge` action" : "Each try of the step, in `PassSteps`,")
                + " opens Embabel's prompt runner on the role `" + pack.id() + "`, which `FactoryRoleResolver`"
                + " answers on every call with the first of the agent's `" + pack.role() + "` models that is neither"
                + " cooling down nor over a spend budget.");
        out.add(pack.role().equals("decision")
                ? "On the `decision` role Embabel's current date is left out, so the same text gets the same prompt on"
                        + " any day."
                : "Embabel puts the current date at the head of the prompt.");
        out.add("Embabel's Jinja renderer turns `prompts/" + pack.id() + ".jinja` into the message"
                + (pack.system().isEmpty() ? "" : " and `prompts/" + pack.id() + ".system.jinja` into the system prompt")
                + (improvement ? "" : ", Embabel's guardrails `SpendGuardRail` and `TokenBudgetGuardRail` check the"
                        + " prompt before it is sent,")
                + " and Embabel binds the reply to the step's record.");
        if (improvement) {
            out.add("The improvement agent gives it no long-term memory, no tools and no person's review.");
            return String.join(" ", out);
        }
        List<String> longTerm = yamlBlock(front, "long-term");
        if (longTerm.isEmpty()) {
            out.add("It reads nothing from DICE's long-term memory.");
        }
        else {
            String eager = longTerm.stream().map(String::strip).filter(l -> l.startsWith("eager:")).findFirst()
                    .map(l -> l.substring("eager:".length()).strip()).orElse("5");
            boolean search = longTerm.stream().map(String::strip).anyMatch(l -> l.equals("search-tool: true"));
            out.add("DICE's `Memory`, over the run's first context, lists its " + eager + " most important"
                    + " propositions in the prompt" + (search ? ", and DICE's memory tool lets the model search the rest"
                            : ", without the memory tool") + ".");
        }
        List<String> tools = yamlList(front, "tools");
        out.add((tools.isEmpty() ? "Its pack lists no tools of its own"
                : "Its pack lists " + list(tools.stream().map(tool -> tool.equals("board")
                        ? "`board`, which is the `@LlmTool` method `BoardTools.boardLast`" : "`" + tool + "`").toList()))
                + "; every MCP tool the factory's MCP clients found is added, guarded by `GuardedMcpTool`, and a"
                + " `CountedTool` counts and caps each tool's calls.");
        out.add(front.stream().anyMatch(l -> l.startsWith("human:"))
                ? "Its `human` block can hold the run on a `PersonRequest`, an Embabel `Awaitable`."
                : "It has no `human` block, so its step never waits on a `PersonRequest`.");
        return String.join(" ", out);
    }

    // ---------------------------------------------------------------- index, sidebar, catalog

    /** The book's chapters in reading order: modules, the packages, agent packs, then the project files. */
    private List<Section> sections(List<Module> reactor, Map<String, List<Type>> byPackage, List<Pack> packs,
            Map<String, ProjectFile> files) {
        List<Section> sections = new ArrayList<>();
        sections.add(new Section("Modules", "Each Maven module, from its POM: what it holds, what it uses and what it"
                + " registers.", reactor.stream().map(m -> new Listing(m.artifactId(), m.page())).toList()));
        for (Map.Entry<String, String> title : TITLES.entrySet()) {
            List<Type> members = byPackage.get(title.getKey());
            sections.add(new Section(title.getValue(), "`" + title.getKey() + "` in " + modulesOf(members),
                    members.stream().map(t -> new Listing(t.name(), chapterPath(t))).toList()));
        }
        sections.add(new Section("Agent packs", "Prompt text owned by this repository.",
                packs.stream().map(p -> new Listing(p.name(), CHAPTERS + "/agents/" + p.name() + ".md")).toList()));
        for (FileSection section : FILE_SECTIONS) {
            List<Listing> listings = files.values().stream().filter(f -> f.section() == section)
                    .map(f -> new Listing(f.title(), f.page())).toList();
            if (listings.isEmpty()) {
                throw new IllegalStateException("FILE_SECTIONS names " + section.title() + ", which matches no file;"
                        + " remove it from factory-app/src/docs/Chapters.java");
            }
            sections.add(new Section(section.title(), section.intro(), listings));
        }
        return sections;
    }

    private String index(List<Section> sections, List<Module> reactor, List<Pack> packs,
            Map<String, ProjectFile> files) {
        String here = CHAPTERS;
        List<String> out = new ArrayList<>();
        out.add("# Chapters");
        out.add("");
        out.add("One chapter for every part of the project: each Maven module; each project type in"
                + " [the component catalog](../component-catalog.md), with the contract suites and test support every"
                + " backend's tests use; each agent pack; each configuration file, migration, behavior spec,"
                + " deployment and monitoring file; each E2E and live suite; and the build. A library type has no"
                + " chapter of its own: its explanation is repeated in every chapter whose type imports it, and"
                + " Embabel and DICE are explained piece by piece. Each chapter ends with three training questions"
                + " and their answers; a chapter whose code uses Embabel or DICE, and each agent pack's, adds a"
                + " fourth on the Embabel pieces it runs on and where. " + link(here, "docs/embabel.md",
                        "The Embabel course") + " teaches those pieces in the order a pass meets them.");
        out.add("");
        out.add("Every `mvn package` regenerates these pages from the code with "
                + link(here, APP + "/src/docs/Chapters.java", "Chapters.java") + ". A chapter's prose is its source's"
                + " own comment: a type's Javadoc, a POM's description, a file's header comment or a feature's"
                + " description. So a correction belongs in the source, not here, and a project file that no chapter"
                + " covers fails the build.");
        out.add("");
        out.add("Modules: " + reactor.size() + ". Project types: " + this.types.size() + ". Agent packs: " + packs.size()
                + ". Project files, suites and build tools: " + files.size() + ".");
        for (Section section : sections) {
            out.add("");
            out.add("## " + section.title());
            out.add("");
            out.add(section.intro());
            out.add("");
            section.listings().forEach(l -> out.add("- [" + l.title() + "](" + relative(here, l.page()) + ")"));
        }
        out.add("");
        return String.join("\n", out);
    }

    private String sidebar(List<Section> sections) throws IOException {
        List<String> out = new ArrayList<>();
        out.add("<!-- Generated by factory-app/src/docs/Chapters.java on every mvn package. -->");
        out.add("");
        out.add("- [Overview](/README.md)");
        out.add("- Guides");
        Set<String> guides = new LinkedHashSet<>(GUIDES);
        try (Stream<Path> files = Files.list(this.root.resolve("docs"))) {
            files.filter(f -> f.toString().endsWith(".md") && !f.getFileName().toString().startsWith("_"))
                    .map(f -> rel(this.root, f)).sorted().forEach(guides::add);
        }
        for (String guide : guides) {
            out.add("  - [" + title(guide) + "](/" + guide + ")");
        }
        out.add("- [Chapters](/" + CHAPTERS + "/README.md)");
        for (Section section : sections) {
            out.add("  - " + section.title());
            section.listings().forEach(l -> out.add("    - [" + l.title() + "](/" + l.page() + ")"));
        }
        out.add("");
        return String.join("\n", out);
    }

    private String title(String page) throws IOException {
        return Files.readAllLines(this.root.resolve(page)).stream().filter(l -> l.startsWith("# ")).findFirst()
                .map(l -> l.substring(2).strip()).orElse(page);
    }

    private String catalog(Map<String, List<Type>> byPackage, Map<Type, List<Usage>> usages, List<Pack> packs)
            throws IOException {
        String text = Files.readString(this.root.resolve(CATALOG));
        String marker = "## Project code\n";
        int at = text.indexOf(marker);
        if (at < 0) {
            throw new IllegalStateException(CATALOG + " has no '## Project code' section to generate");
        }
        String project = text.substring(at + marker.length());
        int firstSection = project.indexOf("\n### ");
        String intro = (firstSection < 0 ? project : project.substring(0, firstSection)).strip();
        Map<String, String> descriptions = new LinkedHashMap<>();
        Matcher row = PACK_ROW.matcher(project);
        while (row.find()) {
            descriptions.put(row.group(1), row.group(2));
        }
        List<String> out = new ArrayList<>();
        out.add(intro);
        for (Map.Entry<String, String> section : TITLES.entrySet()) {
            List<Type> members = byPackage.get(section.getKey()).stream()
                    .filter(t -> !t.unit().module().equals(CONTRACTS)).toList();
            if (members.isEmpty()) {
                continue;
            }
            out.add("");
            out.add("### " + section.getValue());
            out.add("");
            out.add("`" + section.getKey() + "` in " + modulesOf(members));
            out.add("");
            for (Type type : members) {
                String sentence = firstSentence(paragraph(type.path()));
                List<String> labels = usages.get(type).stream().map(Usage::catalog).distinct().toList();
                out.add("- **" + type.name() + "**. " + (sentence.isEmpty() ? "" : sentence + " ") + "Library: "
                        + (labels.isEmpty() ? "none" : String.join(", ", labels)) + ".");
            }
        }
        out.add("");
        out.add("### Agent packs");
        out.add("");
        out.add("Prompt packs owned by this repository, loaded by AgentPacks. Not a library.");
        out.add("");
        Map<String, Pack> byName = new LinkedHashMap<>();
        packs.forEach(p -> byName.put(p.name(), p));
        List<String> order = new ArrayList<>(descriptions.keySet().stream().filter(byName::containsKey).toList());
        byName.keySet().stream().filter(n -> !order.contains(n)).forEach(order::add);
        for (String name : order) {
            Pack pack = byName.get(name);
            String description = descriptions.getOrDefault(name, pack.firstLine());
            List<String> files = pack.files().stream().map(f -> "`" + f + "`").toList();
            out.add("- **" + name + "**. " + description + " Model role " + pack.role() + ". Files: " + list(files)
                    + ".");
        }
        out.add("");
        out.add("Project types cataloged: "
                + this.types.stream().filter(t -> !t.unit().module().equals(CONTRACTS)).count() + ".");
        out.add("");
        return text.substring(0, at) + marker + "\n" + String.join("\n", out);
    }

    private String modulesOf(List<Type> members) {
        return members.stream().map(t -> "`" + t.unit().module() + "`").distinct().collect(Collectors.joining(" and "));
    }

    // ---------------------------------------------------------------- modules

    /** The reactor's modules: the root POM's, then each module a POM lists, depth first, in the POM's order. */
    private List<Module> reactor() throws IOException {
        List<Module> found = new ArrayList<>();
        addModule("", found);
        return found;
    }

    private void addModule(String dir, List<Module> found) throws IOException {
        String pom = dir.isEmpty() ? "pom.xml" : dir + "/pom.xml";
        Element project = xml(this.root.resolve(pom)).getDocumentElement();
        String artifactId = text(child(project, "artifactId"));
        found.add(new Module(dir, pom, project, artifactId, MODULES + "/" + artifactId + ".md"));
        for (Element module : children(child(project, "modules"), "module")) {
            addModule(dir.isEmpty() ? text(module) : dir + "/" + text(module), found);
        }
    }

    private String moduleChapter(Module module, List<Module> reactor, Map<String, List<Type>> byPackage,
            Map<String, ProjectFile> files, List<Pack> packs) throws IOException {
        String here = MODULES;
        Element project = module.project();
        String name = module.artifactId();
        String packaging = text(child(project, "packaging"));
        List<String> out = new ArrayList<>();
        out.add("# " + name);
        out.add("");
        out.add("Maven module `" + groupId(module, reactor) + ":" + name + "`, packaged as "
                + (packaging.isEmpty() ? "a jar" : "a " + packaging) + ". Source: " + link(here, module.pom()) + ".");
        out.add("");
        out.add("## The module");
        out.add("");
        String description = prose(sentence(text(child(project, "description"))));
        if (description.isEmpty()) {
            this.problems.add(module.pom() + " has no <description>, which its chapter needs");
        }
        out.add(description);
        out.add("");
        String note = moduleComment(project);
        if (!note.isEmpty()) {
            out.add(prose(sentence(note)));
            out.add("");
        }
        Module parent = parentOf(module, reactor);
        Element parentElement = child(project, "parent");
        if (parent != null) {
            out.add("Parent: " + link(here, parent.page(), parent.artifactId()) + ".");
            out.add("");
        }
        else if (parentElement != null) {
            out.add("Parent: `" + text(child(parentElement, "groupId")) + ":" + text(child(parentElement, "artifactId"))
                    + ":" + text(child(parentElement, "version")) + "`.");
            out.add("");
        }
        List<Module> built = builtBy(module, reactor);
        if (!built.isEmpty()) {
            out.add("Modules it builds: " + list(built.stream().map(m -> link(here, m.page(), m.artifactId())).toList())
                    + ".");
            out.add("");
        }
        String inheritedByAll = packaging.equals("pom") && !built.isEmpty()
                && !children(child(project, "dependencies"), "dependency").isEmpty()
                ? " Every module it builds inherits these dependencies." : "";
        List<String> usedNames = new ArrayList<>();
        for (Module from = module; from != null; from = parentOf(from, reactor)) {
            List<String> links = new ArrayList<>();
            List<String> plain = new ArrayList<>();
            for (Element dependency : children(child(from.project(), "dependencies"), "dependency")) {
                String artifact = text(child(dependency, "artifactId"));
                Module target = reactor.stream().filter(m -> m.artifactId().equals(artifact)).findFirst().orElse(null);
                if (target != null) {
                    links.add(link(here, target.page(), artifact) + scope(dependency));
                    plain.add("`" + artifact + "`" + scope(dependency));
                }
            }
            if (links.isEmpty()) {
                continue;
            }
            if (from == module) {
                out.add("Project modules it uses: " + list(links) + "." + inheritedByAll);
                usedNames.addAll(plain);
            }
            else {
                out.add("It inherits " + list(links) + " from " + link(here, from.page(), from.artifactId()) + ".");
                usedNames.add(list(plain) + ", inherited from `" + from.artifactId() + "`");
            }
            out.add("");
        }
        List<String> libraries = children(child(project, "dependencies"), "dependency").stream()
                .filter(d -> reactor.stream().noneMatch(m -> m.artifactId().equals(text(child(d, "artifactId")))))
                .map(d -> "`" + text(child(d, "groupId")) + ":" + text(child(d, "artifactId")) + "`" + scope(d))
                .toList();
        if (!libraries.isEmpty()) {
            out.add("Libraries: " + list(libraries) + "." + (usedNames.isEmpty() ? inheritedByAll : ""));
            out.add("");
        }
        List<String> versions = children(child(project, "properties"), null).stream()
                .filter(p -> p.getTagName().endsWith(".version"))
                .map(p -> "`" + p.getTagName() + "` " + code(text(p))).toList();
        if (!versions.isEmpty()) {
            out.add("Versions it sets: " + list(versions) + ".");
            out.add("");
        }
        if (module.dir().isEmpty() && Files.isRegularFile(this.root.resolve(".java-version"))) {
            out.add("`.java-version`, beside this POM, names the JDK: "
                    + code(Files.readString(this.root.resolve(".java-version")).strip()) + ".");
            out.add("");
        }
        Map<String, List<Type>> packages = new TreeMap<>();
        byPackage.values().forEach(members -> members.stream().filter(t -> t.unit().module().equals(module.dir()))
                .forEach(t -> packages.computeIfAbsent(t.pkg(), key -> new ArrayList<>()).add(t)));
        if (!packages.isEmpty()) {
            out.add("Packages:");
            out.add("");
            for (Map.Entry<String, List<Type>> pkg : packages.entrySet()) {
                Type first = pkg.getValue().stream().filter(Type::packageInfo).findFirst()
                        .orElse(pkg.getValue().getFirst());
                long count = pkg.getValue().stream().filter(t -> !t.packageInfo()).count();
                out.add("- " + link(here, chapterPath(first), code(pkg.getKey())) + ", in " + TITLES.get(pkg.getKey())
                        + ": " + count + (count == 1 ? " type" : " types"));
            }
            out.add("");
        }
        List<Registration> registered = this.registrations.stream().filter(r -> r.module().equals(module.dir()))
                .toList();
        if (!registered.isEmpty()) {
            out.add("Registers:");
            out.add("");
            for (Registration registration : registered) {
                List<String> classes = registration.classes().stream()
                        .map(binary -> "[" + registered(binary) + "](" + relative(here,
                                chapterPath(this.typesByFqn.get(topLevelType(binary.replace('$', '.'))))) + ")")
                        .toList();
                out.add("- " + link(here, registration.rel(), code(registrationName(registration.rel()))) + ": "
                        + list(classes) + (classes.size() == 1 ? ", " : ", each ") + registration.role() + ".");
            }
            out.add("");
        }
        List<String> fileLines = new ArrayList<>();
        Set<String> packNames = new TreeSet<>();
        Set<String> registrationFiles = registered.stream().map(Registration::rel).collect(Collectors.toSet());
        for (String rel : module.dir().isEmpty() ? List.<String>of() : this.scanned) {
            if (!rel.startsWith(module.dir() + "/") || rel.equals(module.pom()) || registrationFiles.contains(rel)
                    || built.stream().anyMatch(m -> rel.startsWith(m.dir() + "/"))) {
                continue;
            }
            Pack pack = packs.stream().filter(p -> rel.startsWith(p.dir() + "/")).findFirst().orElse(null);
            if (pack != null) {
                packNames.add(pack.name());
                continue;
            }
            String inModule = rel.substring(module.dir().length() + 1);
            String sentence = fileSentence(rel);
            ProjectFile own = files.get(rel);
            if (own != null) {
                fileLines.add("- " + link(here, own.page(), code(inModule)) + (sentence.isEmpty() ? "" : ": " + sentence));
                continue;
            }
            List<String> readers = namedBy(rel, here, files);
            if (sentence.isEmpty() && readers.isEmpty()) {
                this.problems.add(rel + " has no header comment and nothing in the project names it; give it a comment"
                        + " that says what it is for");
            }
            fileLines.add("- " + link(here, rel, code(inModule)) + ":" + (sentence.isEmpty() ? "" : " " + sentence)
                    + (readers.isEmpty() ? "" : " Read by " + shown(readers) + "."));
        }
        if (!packNames.isEmpty()) {
            fileLines.add("- Agent packs: " + list(packNames.stream()
                    .map(p -> "[" + p + "](" + relative(here, CHAPTERS + "/agents/" + p + ".md") + ")").toList()) + ".");
        }
        if (!fileLines.isEmpty()) {
            out.add("Files:");
            out.add("");
            out.addAll(fileLines);
            out.add("");
        }
        long tests = this.units.stream().filter(u -> u.module().equals(module.dir()) && u.set().equals("test")).count();
        long integration = this.units.stream()
                .filter(u -> u.module().equals(module.dir()) && u.set().equals("integration")).count();
        if (tests + integration > 0) {
            out.add("Test sources: " + tests + " files under `src/test/java` and " + integration
                    + " under `src/integration/java`.");
            out.add("");
        }
        List<String> profiles = new ArrayList<>();
        List<String> profileIds = new ArrayList<>();
        for (Element profile : children(child(project, "profiles"), "profile")) {
            String id = text(child(profile, "id"));
            String activation = activation(child(profile, "activation"));
            String comment = prose(firstSentence(commentBefore(profile)));
            profileIds.add(id);
            profiles.add("- `" + id + "`" + (activation.isEmpty() ? "" : ", " + activation)
                    + (comment.isEmpty() ? "" : ": " + comment));
        }
        if (!profiles.isEmpty()) {
            out.add("Profiles:");
            out.add("");
            out.addAll(profiles);
            out.add("");
        }
        List<String> plugins = new ArrayList<>();
        List<String> pluginIds = new ArrayList<>();
        for (Element plugin : children(child(child(project, "build"), "plugins"), "plugin")) {
            String artifact = text(child(plugin, "artifactId"));
            String comment = prose(firstSentence(commentBefore(plugin)));
            pluginIds.add(artifact);
            plugins.add("- `" + artifact + "`" + (comment.isEmpty() ? "" : ": " + comment));
        }
        if (!plugins.isEmpty()) {
            out.add("Plugins:");
            out.add("");
            out.addAll(plugins);
            out.add("");
        }
        String[] q2 = !built.isEmpty()
                ? new String[] {"Which modules does `" + name + "` build?",
                    names(built.stream().map(Module::artifactId).toList()) + "."}
                : new String[] {"Which project modules does `" + name + "` use?",
                    usedNames.isEmpty() ? "None. It uses libraries only." : list(usedNames) + "."};
        String[] q3;
        if (!registered.isEmpty()) {
            q3 = new String[] {"How does `" + name + "` register its classes?", registered.stream()
                .map(r -> "`" + registrationName(r.rel()) + "` names " + names(r.classes().stream()
                        .map(Chapters::registered).toList()))
                .collect(Collectors.joining("; ")) + "."};
        }
        else if (!profileIds.isEmpty()) {
            q3 = new String[] {"Which profiles does `" + name + "` define?", names(profileIds) + "."};
        }
        else if (!pluginIds.isEmpty()) {
            q3 = new String[] {"Which plugins does `" + name + "` configure?", names(pluginIds) + "."};
        }
        else if (!packages.isEmpty()) {
            q3 = new String[] {"Which packages does `" + name + "` hold?", names(new ArrayList<>(packages.keySet())) + "."};
        }
        else {
            q3 = new String[] {"Where is the POM of `" + name + "`?", "`" + module.pom() + "`."};
        }
        out.add("## Training");
        out.add("");
        out.add("1. What does the `" + name + "` module hold?");
        out.add("2. " + q2[0]);
        out.add("3. " + q3[0]);
        out.add("");
        out.add("### Answers");
        out.add("");
        out.add("1. " + firstSentence(description));
        out.add("2. " + q2[1]);
        out.add("3. " + q3[1]);
        out.add("");
        return String.join("\n", out);
    }

    private static Module parentOf(Module module, List<Module> reactor) {
        Element parent = child(module.project(), "parent");
        return parent == null ? null : reactor.stream()
                .filter(m -> m.artifactId().equals(text(child(parent, "artifactId")))).findFirst().orElse(null);
    }

    private static List<Module> builtBy(Module module, List<Module> reactor) {
        return children(child(module.project(), "modules"), "module").stream()
                .map(m -> module.dir().isEmpty() ? text(m) : module.dir() + "/" + text(m))
                .map(dir -> reactor.stream().filter(r -> r.dir().equals(dir)).findFirst().orElseThrow()).toList();
    }

    private static String groupId(Module module, List<Module> reactor) {
        String own = text(child(module.project(), "groupId"));
        Module parent = parentOf(module, reactor);
        return !own.isEmpty() ? own : parent != null ? groupId(parent, reactor)
                : text(child(child(module.project(), "parent"), "groupId"));
    }

    /** A dependency's type when it is not a jar, its scope and whether it is optional, as the chapters print them after its name. */
    private static String scope(Element dependency) {
        String type = text(child(dependency, "type"));
        String scope = text(child(dependency, "scope"));
        String shown = scope.isEmpty() || scope.equals("compile") ? "" : scope.startsWith("${") ? "scope " + code(scope)
                : scope;
        String optional = text(child(dependency, "optional")).equals("true") ? "optional" : "";
        String detail = Stream.of(type.equals("jar") ? "" : type, shown, optional).filter(s -> !s.isEmpty())
                .collect(Collectors.joining(", "));
        return detail.isEmpty() ? "" : " (" + detail + ")";
    }

    private static String activation(Element activation) {
        if (activation == null) {
            return "";
        }
        if (text(child(activation, "activeByDefault")).equals("true")) {
            return "active by default";
        }
        Element property = child(activation, "property");
        if (property == null) {
            return "";
        }
        String name = text(child(property, "name"));
        String value = text(child(property, "value"));
        if (name.startsWith("!")) {
            return "active unless `-D" + name.substring(1) + "` is set";
        }
        return value.isEmpty() ? "active when `-D" + name + "` is set" : "active when `-D" + name + "=" + value + "`";
    }

    /** The comment a POM writes right after its description, before the next element. */
    private static String moduleComment(Element project) {
        Element description = child(project, "description");
        for (Node node = description == null ? null : description.getNextSibling(); node != null;
                node = node.getNextSibling()) {
            if (node instanceof Comment comment) {
                return collapse(comment.getData());
            }
            if (node instanceof Element) {
                return "";
            }
        }
        return "";
    }

    // ---------------------------------------------------------------- project files

    /**
     * Every file the coverage rule looks at: the root's own files, the workflows, ops, and each module's
     * POM and other files, leaving out hidden files, build output, the docs and the Java source sets,
     * whose types have chapters of their own.
     */
    private List<String> scanned(List<Module> reactor) throws IOException {
        Set<String> found = new TreeSet<>();
        try (Stream<Path> top = Files.list(this.root)) {
            top.filter(Files::isRegularFile).map(f -> f.getFileName().toString())
                    .filter(name -> !name.startsWith(".") && !name.equals("README.md")).forEach(found::add);
        }
        List<String> moduleDirs = reactor.stream().map(Module::dir).filter(d -> !d.isEmpty()).toList();
        for (String dir : Stream.concat(Stream.of(".github", "ops"), moduleDirs.stream()).toList()) {
            Path start = this.root.resolve(dir);
            if (!Files.isDirectory(start)) {
                continue;
            }
            Files.walkFileTree(start, new SimpleFileVisitor<>() {

                @Override
                public FileVisitResult preVisitDirectory(Path path, BasicFileAttributes attributes) {
                    String name = path.getFileName().toString();
                    String inside = rel(Chapters.this.root, path);
                    boolean skipped = !path.equals(start) && (name.startsWith(".") || name.equals("target")
                            || moduleDirs.contains(inside));
                    return skipped ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path path, BasicFileAttributes attributes) {
                    String file = rel(Chapters.this.root, path);
                    if (!path.getFileName().toString().startsWith(".")
                            && !file.matches(".*/src/(main|test|integration)/java/.*\\.java")) {
                        found.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        return new ArrayList<>(found);
    }

    /** The files FILE_SECTIONS claims, each with its title and page, in reading order. */
    private static Map<String, ProjectFile> projectFiles(Set<String> candidates) {
        List<ProjectFile> found = new ArrayList<>();
        for (String rel : candidates) {
            for (FileSection section : FILE_SECTIONS) {
                int glob = matchingGlob(section, rel);
                if (glob >= 0) {
                    found.add(new ProjectFile(section, glob, rel, fileTitle(section, glob, rel), null));
                    break;
                }
            }
        }
        found.sort(Comparator.comparing((ProjectFile f) -> FILE_SECTIONS.indexOf(f.section()))
                .thenComparing(ProjectFile::glob).thenComparing(f -> f.title().replaceFirst("\\.[^./]+$", "")));
        Map<String, ProjectFile> files = new LinkedHashMap<>();
        Map<String, String> pages = new HashMap<>();
        for (ProjectFile file : found) {
            String slug = file.rel().endsWith(".java") ? file.title() : file.title().replace('/', '-').replace('.', '-');
            String page = FILES + "/" + file.section().dir() + "/" + slug + ".md";
            String other = pages.putIfAbsent(page, file.rel());
            if (other != null) {
                throw new IllegalStateException(file.rel() + " and " + other + " would share the chapter " + page);
            }
            files.put(file.rel(), new ProjectFile(file.section(), file.glob(), file.rel(), file.title(), page));
        }
        return files;
    }

    private static int matchingGlob(FileSection section, String rel) {
        for (int i = 0; i < section.globs().size(); i++) {
            if (FileSystems.getDefault().getPathMatcher("glob:" + section.globs().get(i)).matches(Path.of(rel))) {
                return i;
            }
        }
        return -1;
    }

    /** A file's title: a class's name, a resource's path inside its resources, or the path under its section's directory. */
    private static String fileTitle(FileSection section, int glob, String rel) {
        if (rel.endsWith(".java")) {
            return rel.substring(rel.lastIndexOf('/') + 1, rel.length() - ".java".length());
        }
        Matcher resource = RESOURCES.matcher(rel);
        if (resource.matches()) {
            String path = resource.group(1);
            return section.globs().size() == 1 ? path.substring(path.lastIndexOf('/') + 1) : path;
        }
        String pattern = section.globs().get(glob);
        int wildcard = pattern.indexOf('*');
        return rel.substring(pattern.lastIndexOf('/', wildcard < 0 ? pattern.length() : wildcard) + 1);
    }

    private String fileChapter(ProjectFile file, Map<String, ProjectFile> files, List<Module> reactor)
            throws IOException {
        String rel = file.rel();
        if (rel.endsWith(".java")) {
            Unit unit = this.units.stream().filter(u -> u.rel().equals(rel)).findFirst().orElseThrow();
            return unit.set().equals("tool") ? toolChapter(file, unit, reactor) : suiteChapter(file, unit, reactor, files);
        }
        String here = directory(file.page());
        String title = file.title();
        String extension = rel.substring(rel.lastIndexOf('.') + 1);
        List<String> out = new ArrayList<>();
        out.add("# " + title);
        out.add("");
        out.add(fileKind(rel) + ". Source: " + link(here, rel) + ".");
        out.add("");
        out.add("## The file");
        out.add("");
        List<List<String>> header = header(rel);
        String purpose = firstProse(header);
        if (purpose.isEmpty()) {
            this.problems.add(rel + " has no header comment, which its chapter needs: say at the top of the file what it"
                    + " is for");
        }
        out.addAll(render(header));
        List<String[]> questions = switch (extension) {
            case "yml", "yaml" -> yamlFile(file, out, here, files);
            case "sql" -> sqlFile(file, out, here, files);
            case "feature" -> featureFile(file, out, here);
            case "sh" -> shellFile(file, header, here, files);
            case "json" -> jsonFile(file, out, here, files);
            case "conf" -> nginxFile(file, out, here, files);
            default -> throw new IllegalStateException(rel + " is in " + file.section().title() + ", but no chapter reads"
                    + " its format; add one to factory-app/src/docs/Chapters.java");
        };
        String first = switch (extension) {
            case "sql", "sh" -> "What does `" + title + "` do?";
            case "feature" -> "What behavior does `" + title + "` specify?";
            default -> "What is `" + title + "` for?";
        };
        out.add("## Training");
        out.add("");
        out.add("1. " + first);
        out.add("2. " + questions.get(0)[0]);
        out.add("3. " + questions.get(1)[0]);
        out.add("");
        out.add("### Answers");
        out.add("");
        out.add("1. " + purpose);
        out.add("2. " + questions.get(0)[1]);
        out.add("3. " + questions.get(1)[1]);
        out.add("");
        return String.join("\n", out);
    }

    /** What a file is and where it lives, as a chapter's first line says it. */
    private String fileKind(String rel) {
        String module = moduleOf(rel);
        String where = "`" + (module != null ? module : rel.substring(0, rel.lastIndexOf('/'))) + "`";
        String kind = switch (rel.substring(rel.lastIndexOf('.') + 1)) {
            case "yml", "yaml" -> rel.startsWith(".github/workflows/") ? "GitHub Actions workflow"
                    : !springConfig(rel) ? "YAML file"
                    : rel.contains("/src/main/") ? "Spring Boot configuration" : "Spring Boot test configuration";
            case "sql" -> "Flyway migration";
            case "feature" -> "Cucumber feature";
            case "sh" -> "Shell script";
            case "json" -> "JSON file";
            case "conf" -> "nginx configuration";
            default -> "File";
        };
        return kind + " in " + where;
    }

    private static boolean springConfig(String rel) {
        Matcher resource = RESOURCES.matcher(rel);
        return resource.matches() && resource.group(1).replaceFirst("^config/", "").matches("application(-[\\w-]+)?\\.ya?ml");
    }

    private List<String[]> yamlFile(ProjectFile file, List<String> out, String here, Map<String, ProjectFile> files)
            throws IOException {
        String rel = file.rel();
        String title = file.title();
        List<YamlKey> keys = yamlKeys(fileText(rel).lines().toList());
        boolean spring = springConfig(rel);
        List<YamlKey> alerts = keys.stream().filter(k -> leaf(k.path()).equals("alert")).toList();
        List<String> tested = keys.stream().filter(k -> leaf(k.path()).equals("alertname")).map(k -> unquote(k.value()))
                .distinct().toList();
        List<String> jobs = keys.stream().filter(k -> leaf(k.path()).equals("job_name")).map(k -> unquote(k.value()))
                .toList();
        List<String> services = childKeys(keys, "services");
        if (!alerts.isEmpty()) {
            out.add("Alerts:");
            out.add("");
            for (int i = 0; i < keys.size(); i++) {
                YamlKey alert = keys.get(i);
                if (!leaf(alert.path()).equals("alert")) {
                    continue;
                }
                String summary = "";
                for (int j = i + 1; j < keys.size() && !leaf(keys.get(j).path()).equals("alert"); j++) {
                    summary = leaf(keys.get(j).path()).equals("summary") ? unquote(keys.get(j).value()) : summary;
                }
                out.add("- `" + unquote(alert.value()) + "`" + (!alert.comment().isEmpty()
                        ? ": " + prose(firstSentence(alert.comment()))
                        : summary.isEmpty() ? "" : ", summarized as " + code(summary)));
            }
            out.add("");
        }
        else {
            List<YamlKey> shown = keys.stream()
                    .filter(k -> k.depth() <= 2 || k.depth() == 3 && !k.comment().isEmpty()).toList();
            if (shown.size() > 80) {
                shown = keys.stream().filter(k -> k.depth() <= 2).toList();
                if (shown.size() > 40) {
                    shown = keys.stream().filter(k -> k.depth() == 1).toList();
                }
            }
            if (!shown.isEmpty()) {
                out.add(spring ? "Settings:" : "Keys:");
                out.add("");
                shown.forEach(key -> out.add(keyBullet(key, spring, here)));
                out.add("");
            }
        }
        List<String> settings = keys.stream().filter(k -> k.depth() == 2 || k.depth() == 1 && !k.value().isEmpty())
                .map(YamlKey::path).toList();
        String[] second;
        if (rel.startsWith(".github/workflows/")) {
            second = new String[] {"Which jobs does `" + title + "` run?", names(childKeys(keys, "jobs")) + "."};
        }
        else if (!alerts.isEmpty()) {
            second = new String[] {"Which alerts does `" + title + "` define?",
                names(alerts.stream().map(k -> unquote(k.value())).toList()) + "."};
        }
        else if (!tested.isEmpty()) {
            second = new String[] {"Which alerts do the tests in `" + title + "` expect?", names(tested) + "."};
        }
        else if (!jobs.isEmpty()) {
            second = new String[] {"Which jobs does `" + title + "` scrape?", names(jobs) + "."};
        }
        else if (!services.isEmpty()) {
            second = new String[] {"Which services does `" + title + "` start?", names(services) + "."};
        }
        else if (spring) {
            second = new String[] {"Which settings does `" + title + "` set?", capped(settings) + "."};
        }
        else {
            List<String> top = keys.stream().filter(k -> k.depth() == 1).map(YamlKey::path).toList();
            second = top.size() > 1 ? new String[] {"Which top-level keys does `" + title + "` set?", capped(top) + "."}
                    : new String[] {"Which keys does `" + title + "` set?", capped(settings) + "."};
        }
        String[] third;
        if (rel.startsWith(".github/workflows/")) {
            third = new String[] {"What starts `" + title + "`?", names(childKeys(keys, "on")) + "."};
        }
        else if (spring) {
            third = springQuestion(file, here, files);
        }
        else {
            third = readersQuestion(file, here, files,
                    keys.stream().filter(k -> k.depth() == 1).map(YamlKey::path).toList());
        }
        return List.of(second, third);
    }

    private String keyBullet(YamlKey key, boolean spring, String here) {
        StringBuilder line = new StringBuilder("- `" + key.path() + "`");
        if (!key.value().isEmpty() && key.value().length() <= 60) {
            line.append(" = ").append(code(key.value()));
        }
        String comment = prose(firstSentence(key.comment()));
        Type bound = spring ? this.propertiesByPrefix.get(key.path()) : null;
        if (!comment.isEmpty()) {
            line.append(": ").append(comment);
        }
        if (bound != null) {
            line.append(comment.isEmpty() ? ": bound to " : " Bound to ").append("[").append(bound.name()).append("](")
                    .append(relative(here, chapterPath(bound))).append(").");
        }
        return line.toString();
    }

    /** Which tests run with a Spring profile, which classes bind application.yml, or which tests read a test configuration. */
    private String[] springQuestion(ProjectFile file, String here, Map<String, ProjectFile> files) throws IOException {
        String title = file.title();
        String module = moduleOf(file.rel());
        if (title.startsWith("config/")) {
            List<String> tests = this.units.stream().filter(u -> u.module().equals(module) && u.set().equals("test"))
                    .filter(u -> u.text().contains("@SpringBootTest") || u.text().contains("@CucumberContextConfiguration"))
                    .sorted(Comparator.comparing(Unit::simpleName)).map(u -> unitLink(here, u, files)).toList();
            return new String[] {"Which tests read `" + title + "`?", "Every test in `" + module + "/src/test` that"
                    + " starts the application reads it after `application.yml`, so its settings win: " + shown(tests)
                    + "."};
        }
        String name = title.substring(title.lastIndexOf('/') + 1);
        if (name.matches("application\\.ya?ml")) {
            List<String> bound = this.propertiesByPrefix.entrySet().stream()
                    .filter(e -> e.getKey().equals("factory") || e.getKey().startsWith("factory."))
                    .map(e -> "[" + e.getValue().name() + "](" + relative(here, chapterPath(e.getValue())) + ") binds `"
                            + e.getKey() + "`")
                    .toList();
            return new String[] {"Which classes bind the settings under `factory`?", list(bound) + "."};
        }
        String profile = name.substring("application-".length(), name.lastIndexOf('.'));
        Pattern quoted = Pattern.compile("\"" + Pattern.quote(profile) + "\"");
        Pattern active = Pattern.compile("profiles\\.active=[\\w,-]*(?<![\\w-])" + Pattern.quote(profile) + "(?![\\w-])");
        List<String> tests = this.units.stream()
                .filter(u -> u.module().equals(module) && !u.set().equals("main") && !u.set().equals("tool"))
                .filter(u -> u.text().contains(name) || active.matcher(u.text()).find()
                        || quoted.matcher(u.text()).find() && (u.text().contains("Profiles") || u.text().contains("profiles")))
                .sorted(Comparator.comparing(Unit::simpleName)).map(u -> unitLink(here, u, files)).toList();
        if (!tests.isEmpty()) {
            return new String[] {"Which tests run with the `" + profile + "` profile?", shown(tests) + " name it."};
        }
        List<String> readers = namedBy(file.rel(), here, files);
        if (!readers.isEmpty()) {
            return new String[] {"Which files name `" + title + "`?", shown(readers) + "."};
        }
        this.warnings.add(file.rel() + ": nothing names the " + profile + " profile or its file");
        return new String[] {"Which tests run with the `" + profile + "` profile?", "None names it. It applies"
                + " wherever `spring.profiles.active` includes `" + profile + "`."};
    }

    /** Which files name a file; failing that, which files read the values it sets as ((variables)). */
    private String[] readersQuestion(ProjectFile file, String here, Map<String, ProjectFile> files, List<String> keys)
            throws IOException {
        List<String> readers = namedBy(file.rel(), here, files);
        if (!readers.isEmpty()) {
            return new String[] {"Which files name `" + file.title() + "`?", shown(readers) + "."};
        }
        if (!keys.isEmpty()) {
            Pattern variables = Pattern.compile("\\(\\((" + keys.stream().map(Pattern::quote)
                    .collect(Collectors.joining("|")) + ")\\)\\)");
            List<String> users = mentions(variables, file.rel(), here, files);
            if (!users.isEmpty()) {
                Set<String> used = new LinkedHashSet<>();
                for (String rel : this.scanned) {
                    if (!rel.equals(file.rel()) && !rel.endsWith(".java")) {
                        variables.matcher(fileText(rel)).results().forEach(r -> used.add("((" + r.group(1) + "))"));
                    }
                }
                return new String[] {"Which file reads the values `" + file.title() + "` sets?", shown(users)
                        + " reads " + list(used.stream().map(Chapters::code).toList()) + " from it."};
            }
        }
        this.warnings.add(file.rel() + ": nothing in the project names it");
        return new String[] {"Where does `" + file.title() + "` live?", "`" + file.rel() + "`."};
    }

    private List<String[]> sqlFile(ProjectFile file, List<String> out, String here, Map<String, ProjectFile> files)
            throws IOException {
        String rel = file.rel();
        String text = fileText(rel);
        List<String> lines = text.lines().toList();
        int header = 0;
        while (header < lines.size() && lines.get(header).strip().startsWith("--")) {
            header++;
        }
        List<String> bullets = new ArrayList<>();
        List<String> statements = new ArrayList<>();
        List<String> created = new ArrayList<>();
        Set<String> tables = new LinkedHashSet<>();
        boolean changes = false;
        Matcher statement = SQL_STATEMENT.matcher(text);
        while (statement.find()) {
            String verb = collapse(statement.group(1)).toUpperCase(Locale.ROOT);
            String name = statement.group(2);
            String on = statement.group(3);
            statements.add(verb + " " + name);
            if (verb.startsWith("CREATE")) {
                created.add(name);
            }
            if (!verb.endsWith("INDEX")) {
                tables.add(name);
            }
            if (on != null) {
                tables.add(on);
            }
            changes |= !verb.startsWith("CREATE");
            int line = (int) text.substring(0, statement.start(1)).chars().filter(c -> c == '\n').count();
            List<String> comment = new ArrayList<>();
            for (int i = line - 1; i >= header && lines.get(i).strip().startsWith("--"); i--) {
                comment.addFirst(lines.get(i).strip().substring(2).strip());
            }
            String described = prose(firstSentence(collapse(String.join(" ", comment))));
            bullets.add("- `" + verb + " " + name + (on == null ? "" : " ON " + on) + "`"
                    + (described.isEmpty() ? "" : ": " + described));
        }
        if (!bullets.isEmpty()) {
            out.add("Statements:");
            out.add("");
            out.addAll(bullets);
            out.add("");
        }
        String title = file.title();
        String[] second = changes ? new String[] {"Which statements does `" + title + "` run?", names(statements) + "."}
                : new String[] {"Which tables and indexes does `" + title + "` create?", names(created) + "."};
        Pattern named = Pattern.compile("\\b(?:FROM|INTO|UPDATE|JOIN|TABLE)\\s+(" + String.join("|", tables) + ")\\b");
        List<String> users = tables.isEmpty() ? List.of() : this.types.stream()
                .filter(t -> !t.packageInfo() && named.matcher(t.unit().text()).find())
                .map(t -> "[" + t.name() + "](" + relative(here, chapterPath(t)) + ")").sorted().toList();
        String[] third = users.isEmpty()
                ? new String[] {"Which tables does `" + title + "` touch?", names(new ArrayList<>(tables)) + "."}
                : new String[] {"Which classes use its tables?", shown(users) + "."};
        return List.of(second, third);
    }

    private List<String[]> featureFile(ProjectFile file, List<String> out, String here) throws IOException {
        Feature feature = feature(fileText(file.rel()).lines().toList());
        String module = moduleOf(file.rel());
        if (!feature.tags().isEmpty()) {
            out.add("Tags: " + names(feature.tags()) + ".");
            out.add("");
        }
        out.add("Scenarios:");
        out.add("");
        for (Scenario scenario : feature.scenarios()) {
            out.add("- " + prose(scenario.name()) + (scenario.outline() ? ", an outline with " + scenario.examples()
                    + (scenario.examples() == 1 ? " example" : " examples") : "")
                    + (scenario.tags().isEmpty() ? "" : " " + names(scenario.tags())));
        }
        out.add("");
        List<StepDefinition> definitions = stepDefinitions(module);
        Map<String, Unit> used = new TreeMap<>();
        int unmatched = 0;
        List<String> steps = new ArrayList<>(feature.background());
        feature.scenarios().forEach(s -> steps.addAll(s.steps()));
        for (String step : steps) {
            StepDefinition definition = definitions.stream().filter(d -> d.pattern().matcher(step).matches()).findFirst()
                    .orElse(null);
            if (definition == null) {
                unmatched++;
            }
            else {
                used.put(definition.unit().simpleName(), definition.unit());
            }
        }
        Unit runner = this.units.stream().filter(u -> u.module().equals(module) && !u.set().equals("main")
                && u.text().contains("@IncludeEngines(\"cucumber\")")).findFirst().orElse(null);
        StringBuilder answer = new StringBuilder(list(used.values().stream()
                .map(u -> link(here, u.rel(), u.simpleName())).toList()));
        answer.append(used.size() == 1 ? " holds its step definitions" : " hold its step definitions");
        if (runner != null) {
            answer.append(", and ").append(link(here, runner.rel(), runner.simpleName())).append(" runs it");
            Matcher filter = Pattern.compile("FILTER_TAGS_PROPERTY_NAME,\\s*value\\s*=\\s*\"([^\"]+)\"")
                    .matcher(runner.text());
            if (filter.find()) {
                String expression = filter.group(1);
                Matcher excluded = Pattern.compile("not\\s+(@[\\w-]+)").matcher(expression);
                while (excluded.find()) {
                    String tag = excluded.group(1);
                    if (feature.tags().contains(tag)) {
                        answer.append(". Its filter `").append(expression).append("` leaves out this whole feature, which"
                                + " is tagged `").append(tag).append("`");
                    }
                    else if (feature.scenarios().stream().anyMatch(s -> s.tags().contains(tag))) {
                        answer.append(". Its filter `").append(expression).append("` leaves out the scenarios tagged `")
                                .append(tag).append("`");
                    }
                }
            }
        }
        answer.append('.');
        if (unmatched > 0) {
            answer.append(" ").append(unmatched).append(unmatched == 1 ? " step matches" : " steps match")
                    .append(" no step definition yet.");
        }
        String[] second = {"Which scenarios does `" + file.title() + "` hold?",
            list(feature.scenarios().stream().map(s -> "\"" + prose(s.name()) + "\"").toList()) + "."};
        String[] third = {"Which classes run its steps?", answer.toString()};
        return List.of(second, third);
    }

    private List<String[]> shellFile(ProjectFile file, List<List<String>> header, String here,
            Map<String, ProjectFile> files) throws IOException {
        String title = file.title();
        String name = file.rel().substring(file.rel().lastIndexOf('/') + 1);
        List<String> usage = usage(header, name);
        Pattern names = Pattern.compile(this.scanned.stream().filter(f -> !f.equals(file.rel()) && !f.endsWith(".java"))
                .map(f -> f.substring(f.lastIndexOf('/') + 1)).distinct()
                .map(f -> "(?<![\\w.-])" + Pattern.quote(f) + "(?![\\w-])").collect(Collectors.joining("|")));
        Matcher mention = names.matcher(fileText(file.rel()));
        Set<String> uses = new TreeSet<>();
        while (mention.find()) {
            uses.add(mention.group());
        }
        List<String> used = uses.stream().map(u -> this.scanned.stream().filter(f -> f.endsWith("/" + u) || f.equals(u))
                .map(f -> files.containsKey(f) ? link(here, files.get(f).page(), files.get(f).title()) : link(here, f, u))
                .collect(Collectors.joining(" and "))).toList();
        String[] second = !usage.isEmpty() ? new String[] {"How do you run `" + title + "`?", String.join("; ", usage) + "."}
                : new String[] {"Which project files does `" + title + "` use?",
                    used.isEmpty() ? "None." : list(used) + "."};
        List<String> readers = namedBy(file.rel(), here, files);
        String[] third = !readers.isEmpty() ? new String[] {"Which files name `" + title + "`?", shown(readers) + "."}
                : !usage.isEmpty() && !used.isEmpty() ? new String[] {"Which project files does `" + title + "` use?",
                    list(used) + "."}
                : readersQuestion(file, here, files, List.of());
        return List.of(second, third);
    }

    /** The commands a script's header shows for running it, each with what it does when the header says. */
    private static List<String> usage(List<List<String>> header, String name) {
        for (List<String> paragraph : header) {
            List<String> block = paragraph.stream().filter(l -> l.startsWith("  ")).toList();
            if (block.stream().noneMatch(l -> l.contains(name))) {
                continue;
            }
            List<String> commands = new ArrayList<>();
            StringBuilder pending = new StringBuilder();
            for (String line : block) {
                String text = line.strip();
                if (text.endsWith("\\")) {
                    pending.append(text, 0, text.length() - 1).append(' ');
                    continue;
                }
                String full = pending + text;
                pending.setLength(0);
                String[] parts = full.split("\\s{3,}", 2);
                commands.add(code(collapse(parts[0])) + (parts.length > 1 ? ": " + prose(parts[1]) : ""));
            }
            return commands;
        }
        return List.of();
    }

    private List<String[]> jsonFile(ProjectFile file, List<String> out, String here, Map<String, ProjectFile> files)
            throws IOException {
        String text = fileText(file.rel());
        Matcher binding = Pattern.compile("\"name\":\\s*\"([^\"]+)\",\\s*\"label\":\\s*\"([^\"]+)\"").matcher(text);
        List<String> bindings = new ArrayList<>();
        List<String> bound = new ArrayList<>();
        while (binding.find()) {
            bound.add(binding.group(1));
            bindings.add("- `" + binding.group(1) + "`, a `" + binding.group(2) + "` service");
        }
        if (!bindings.isEmpty()) {
            out.add("Bindings:");
            out.add("");
            out.addAll(bindings);
            out.add("");
        }
        List<String> top = Pattern.compile("(?m)^  \"([^\"]+)\":").matcher(text).results().map(r -> r.group(1)).toList();
        String[] second = !bound.isEmpty()
                ? new String[] {"Which services does `" + file.title() + "` bind?", names(bound) + "."}
                : new String[] {"Which top-level keys does `" + file.title() + "` hold?", names(top) + "."};
        return List.of(second, readersQuestion(file, here, files, List.of()));
    }

    /** An nginx configuration: the paths its locations answer, or else the project files it includes. */
    private List<String[]> nginxFile(ProjectFile file, List<String> out, String here, Map<String, ProjectFile> files)
            throws IOException {
        String text = fileText(file.rel()).replaceAll("(?m)#.*$", "");
        List<String> locations = Pattern.compile("(?m)^\\s*location\\s+([^{]+?)\\s*\\{").matcher(text).results()
                .map(r -> code(r.group(1))).toList();
        if (!locations.isEmpty()) {
            out.add("Locations:");
            out.add("");
            locations.forEach(location -> out.add("- " + location));
            out.add("");
        }
        List<String> included = Pattern.compile("(?m)^\\s*include\\s+([^;]+);").matcher(text).results()
                .map(r -> r.group(1).strip()).map(include -> {
                    String name = include.substring(include.lastIndexOf('/') + 1);
                    return files.values().stream().filter(f -> f.rel().endsWith("/" + name)).findFirst()
                            .map(f -> link(here, f.page(), f.title())).orElse(code(include));
                }).toList();
        String[] second = !locations.isEmpty()
                ? new String[] {"Which paths does `" + file.title() + "` answer?", list(locations) + "."}
                : new String[] {"Which files does `" + file.title() + "` include?",
                    included.isEmpty() ? "None." : list(included) + "."};
        return List.of(second, readersQuestion(file, here, files, List.of()));
    }

    // ---------------------------------------------------------------- suites and build tools

    private String suiteChapter(ProjectFile file, Unit unit, List<Module> reactor, Map<String, ProjectFile> files) {
        String here = directory(file.page());
        ClassTree top = topLevel(unit);
        TreePath path = new TreePath(new TreePath(unit.tree()), top);
        String name = unit.simpleName();
        List<String> out = new ArrayList<>();
        out.add("# " + name);
        out.add("");
        out.add("Integration suite in `" + unit.module() + "`, package `" + unit.pkg() + "`. Source: "
                + link(here, unit.rel()) + ".");
        out.add("");
        out.add("## The suite");
        out.add("");
        String doc = paragraph(path);
        if (doc.isEmpty()) {
            this.warnings.add(unit.rel() + " has no Javadoc, so its chapter has no description");
            doc = "There is no Javadoc for `" + name + "` yet.";
        }
        out.add(doc);
        out.add("");
        List<String> annotations = annotations(unit, top);
        if (!annotations.isEmpty()) {
            out.add("Annotations: " + annotations.stream().map(Chapters::code).collect(Collectors.joining(", ")) + ".");
            out.add("");
        }
        String runs = howItRuns(name, reactor.getFirst());
        out.add("How it runs: " + runs);
        out.add("");
        List<TestMethod> tests = testMethods(unit, top, path);
        if (!tests.isEmpty()) {
            out.add("Tests:");
            out.add("");
            tests.forEach(t -> out.add("- `" + t.name() + "`: " + (t.doc().isEmpty() ? capitalize(humanize(t.name())) + "."
                    : firstSentence(t.doc()))));
            out.add("");
        }
        List<String> helpers = helpers(unit, here, files);
        if (!helpers.isEmpty()) {
            out.add("Helpers it uses:");
            out.add("");
            out.addAll(helpers);
            out.add("");
        }
        out.add("## Training");
        out.add("");
        out.add("1. What does `" + name + "` prove?");
        out.add("2. Which tests does `" + name + "` run?");
        out.add("3. How do you run `" + name + "`?");
        out.add("");
        out.add("### Answers");
        out.add("");
        out.add("1. " + firstSentence(doc));
        out.add("2. " + (tests.isEmpty() ? "None of its own." : names(tests.stream().map(TestMethod::name).toList()) + "."));
        out.add("3. " + runs);
        out.add("");
        return String.join("\n", out);
    }

    /** Which failsafe run includes a suite: the default one in every verify, or a profile's. */
    private String howItRuns(String className, Module root) {
        String file = className + ".java";
        Element failsafe = plugin(child(child(root.project(), "build"), "plugins"), "maven-failsafe-plugin");
        List<String> includes = texts(child(child(failsafe, "configuration"), "includes"), "include");
        List<String> excludes = texts(child(child(failsafe, "configuration"), "excludes"), "exclude");
        if (includes.stream().anyMatch(p -> globMatches(p, file)) && excludes.stream().noneMatch(p -> globMatches(p, file))) {
            return "every `mvn verify` runs it: failsafe runs " + names(includes)
                    + (excludes.isEmpty() ? "" : " except " + names(excludes)) + ".";
        }
        for (Element profile : children(child(root.project(), "profiles"), "profile")) {
            Element plugin = plugin(child(child(profile, "build"), "plugins"), "maven-failsafe-plugin");
            List<String> matching = texts(child(child(plugin, "configuration"), "includes"), "include").stream()
                    .filter(p -> globMatches(p, file)).toList();
            if (!matching.isEmpty()) {
                String comment = prose(firstSentence(commentBefore(profile)));
                return "`mvn verify -P" + text(child(profile, "id")) + "` runs it: that profile's failsafe run includes "
                        + names(matching) + "." + (comment.isEmpty() ? "" : " " + comment);
            }
        }
        this.warnings.add(file + " is in no failsafe run");
        return "no failsafe run includes it.";
    }

    /** The other classes of a suite's source set, and the test support types, that the suite names. */
    private List<String> helpers(Unit suite, String here, Map<String, ProjectFile> files) {
        Map<String, Unit> local = new HashMap<>();
        this.units.stream().filter(u -> u.module().equals(suite.module()) && u.set().equals(suite.set())
                && !u.simpleName().endsWith("IT")).forEach(u -> local.put(u.pkg() + "." + u.simpleName(), u));
        Map<String, String> found = new TreeMap<>();
        for (String name : identifiers(suite.tree())) {
            String resolved = resolve(suite, name);
            if (resolved == null) {
                continue;
            }
            for (Map.Entry<String, Unit> helper : local.entrySet()) {
                if (resolved.equals(helper.getKey()) || resolved.startsWith(helper.getKey() + ".")) {
                    Unit unit = helper.getValue();
                    ClassTree top = topLevel(unit);
                    String doc = top == null ? "" : firstSentence(paragraph(new TreePath(new TreePath(unit.tree()), top)));
                    found.put(unit.simpleName(), "- " + unitLink(here, unit, files) + (doc.isEmpty() ? "" : ": " + doc));
                }
            }
            String support = topLevelType(resolved);
            Type type = support == null ? null : this.typesByFqn.get(support);
            if (type != null && type.unit().module().equals(CONTRACTS)) {
                String doc = firstSentence(paragraph(type.path()));
                found.put(type.name(), "- [" + type.name() + "](" + relative(here, chapterPath(type)) + ")"
                        + (doc.isEmpty() ? "" : ": " + doc));
            }
        }
        return new ArrayList<>(found.values());
    }

    private String toolChapter(ProjectFile file, Unit unit, List<Module> reactor) {
        String here = directory(file.page());
        ClassTree top = topLevel(unit);
        String name = unit.simpleName();
        List<String> out = new ArrayList<>();
        out.add("# " + name);
        out.add("");
        out.add("Build tool in `" + unit.module() + "`, a single-file Java program that `java` runs from source. Source: "
                + link(here, unit.rel()) + ".");
        out.add("");
        out.add("## The tool");
        out.add("");
        String doc = top == null ? "" : paragraph(new TreePath(new TreePath(unit.tree()), top));
        if (doc.isEmpty()) {
            this.problems.add(unit.rel() + " has no Javadoc, which its chapter needs");
        }
        out.add(doc);
        out.add("");
        Module module = reactor.stream().filter(m -> m.dir().equals(unit.module())).findFirst().orElseThrow();
        Element execution = execution(module.project(), unit.rel().substring(unit.module().length() + 1));
        String runs;
        List<String> properties = new ArrayList<>();
        if (execution == null) {
            this.problems.add(unit.rel() + " is a build tool, but no execution in " + module.pom() + " runs it");
            runs = "";
        }
        else {
            Element plugin = (Element) execution.getParentNode().getParentNode();
            String comment = prose(firstSentence(commentBefore(execution)));
            runs = "the `" + text(child(execution, "id")) + "` execution of `" + text(child(plugin, "artifactId"))
                    + "` runs it in the `" + text(child(execution, "phase")) + "` phase of " + link(here, module.pom())
                    + "." + (comment.isEmpty() ? "" : " " + comment);
            Matcher reference = Pattern.compile("\\$\\{([\\w.-]+)}").matcher(execution.getTextContent());
            Set<String> seen = new LinkedHashSet<>();
            while (reference.find()) {
                String value = property(module, reference.group(1), reactor);
                if (value != null && seen.add(reference.group(1))) {
                    properties.add("`-D" + reference.group(1) + "` (default " + code(value) + ")");
                }
            }
        }
        out.add("How the build runs it: " + runs);
        out.add("");
        if (!properties.isEmpty()) {
            out.add("Properties: " + list(properties) + ".");
            out.add("");
        }
        out.add("## Training");
        out.add("");
        out.add("1. What does `" + name + "` do?");
        out.add("2. When does the build run `" + name + "`?");
        out.add("3. Which properties control `" + name + "`?");
        out.add("");
        out.add("### Answers");
        out.add("");
        out.add("1. " + firstSentence(doc));
        out.add("2. " + capitalize(runs));
        out.add("3. " + (properties.isEmpty() ? "None." : list(properties) + "."));
        out.add("");
        return String.join("\n", out);
    }

    private static Element execution(Element project, String file) {
        for (Element plugin : children(child(child(project, "build"), "plugins"), "plugin")) {
            for (Element execution : children(child(plugin, "executions"), "execution")) {
                if (execution.getTextContent().contains(file)) {
                    return execution;
                }
            }
        }
        return null;
    }

    /** A property's value in a module's POM or the nearest POM above it that sets it, or null. */
    private static String property(Module module, String name, List<Module> reactor) {
        for (Module from = module; from != null; from = parentOf(from, reactor)) {
            Element value = child(child(from.project(), "properties"), name);
            if (value != null) {
                return text(value);
            }
        }
        return null;
    }

    private static Element plugin(Element plugins, String artifactId) {
        return children(plugins, "plugin").stream().filter(p -> text(child(p, "artifactId")).equals(artifactId))
                .findFirst().orElse(null);
    }

    private static List<String> texts(Element parent, String name) {
        return children(parent, name).stream().map(Chapters::text).toList();
    }

    private static boolean globMatches(String pattern, String file) {
        return FileSystems.getDefault().getPathMatcher("glob:" + pattern.replaceFirst("^\\*\\*/", "")).matches(Path.of(file));
    }

    // ---------------------------------------------------------------- coverage

    /** Fails the book when a file outside the modules belongs to no chapter; a module's own files are in its chapter. */
    private void checkCoverage(List<Module> reactor, Map<String, ProjectFile> files, List<Pack> packs) {
        Set<String> claimed = new HashSet<>(files.keySet());
        reactor.forEach(module -> claimed.add(module.pom()));
        for (Pack pack : packs) {
            claimed.addAll(pack.files());
        }
        this.registrations.forEach(registration -> claimed.add(registration.rel()));
        List<String> unclaimed = new ArrayList<>();
        for (String rel : this.scanned) {
            boolean listed = !rel.endsWith(".java")
                    && reactor.stream().anyMatch(m -> !m.dir().isEmpty() && rel.startsWith(m.dir() + "/src/"));
            if (!claimed.contains(rel) && !listed) {
                unclaimed.add(rel);
            }
        }
        if (!unclaimed.isEmpty()) {
            this.problems.add("these files belong to no chapter. Give each a header comment and match it with a"
                    + " FILE_SECTIONS entry in factory-app/src/docs/Chapters.java:\n  " + String.join("\n  ", unclaimed));
        }
    }

    // ---------------------------------------------------------------- file text

    private String fileText(String rel) throws IOException {
        String text = this.fileTexts.get(rel);
        if (text == null) {
            text = Files.readString(this.root.resolve(rel));
            this.fileTexts.put(rel, text);
        }
        return text;
    }

    /**
     * The comment a file opens with, by its format, as paragraphs of lines: a {@code #} comment after any
     * shebang, a SQL {@code --} comment, an XML comment before the root element, a feature's description,
     * or the description this class holds for a format without comments. A line indented under its comment
     * marker is preformatted.
     */
    private List<List<String>> header(String rel) throws IOException {
        String name = rel.substring(rel.lastIndexOf('/') + 1);
        List<String> comment = new ArrayList<>();
        if (DESCRIPTIONS.containsKey(rel)) {
            comment.add(DESCRIPTIONS.get(rel));
        }
        else if (name.matches(".*\\.(ya?ml|sh|properties|factories|sql|conf)")) {
            String marker = name.endsWith(".sql") ? "--" : "#";
            List<String> lines = fileText(rel).lines().toList();
            for (int i = !lines.isEmpty() && lines.getFirst().startsWith("#!") ? 1 : 0; i < lines.size(); i++) {
                String line = lines.get(i).strip();
                if (!line.startsWith(marker)) {
                    break;
                }
                comment.add(line.substring(marker.length()).replaceFirst("^ ", ""));
            }
        }
        else if (name.endsWith(".xml")) {
            Matcher xml = XML_HEADER.matcher(fileText(rel));
            if (xml.find()) {
                xml.group(1).strip().lines().map(String::strip).forEach(comment::add);
            }
        }
        else if (name.endsWith(".feature")) {
            comment.addAll(feature(fileText(rel).lines().toList()).description());
        }
        List<List<String>> paragraphs = new ArrayList<>();
        List<String> paragraph = new ArrayList<>();
        for (String line : comment) {
            if (line.isBlank()) {
                if (!paragraph.isEmpty()) {
                    paragraphs.add(paragraph);
                    paragraph = new ArrayList<>();
                }
            }
            else {
                paragraph.add(line);
            }
        }
        if (!paragraph.isEmpty()) {
            paragraphs.add(paragraph);
        }
        return paragraphs;
    }

    /** Header paragraphs as markdown: prose collapsed into one line, preformatted lines fenced as written. */
    private static List<String> render(List<List<String>> paragraphs) {
        List<String> out = new ArrayList<>();
        for (List<String> paragraph : paragraphs) {
            List<String> run = new ArrayList<>();
            for (int i = 0; i <= paragraph.size(); i++) {
                boolean end = i == paragraph.size();
                if (!run.isEmpty() && (end || paragraph.get(i).startsWith("  ") != run.getFirst().startsWith("  "))) {
                    if (run.getFirst().startsWith("  ")) {
                        int indent = run.stream().mapToInt(l -> l.length() - l.stripLeading().length()).min().orElse(0);
                        out.add("```");
                        run.forEach(l -> out.add(l.substring(indent).stripTrailing()));
                        out.add("```");
                    }
                    else {
                        out.add(prose(collapse(String.join(" ", run))));
                    }
                    out.add("");
                    run.clear();
                }
                if (!end) {
                    run.add(paragraph.get(i));
                }
            }
        }
        return out;
    }

    /** The first sentence of a header's first prose, as markdown. */
    private static String firstProse(List<List<String>> paragraphs) {
        for (List<String> paragraph : paragraphs) {
            List<String> prose = new ArrayList<>();
            for (String line : paragraph) {
                if (line.startsWith("  ")) {
                    break;
                }
                prose.add(line);
            }
            if (!prose.isEmpty()) {
                return prose(firstSentence(collapse(String.join(" ", prose))));
            }
        }
        return "";
    }

    /** What a file is for, in one sentence: its header's, or a build tool's Javadoc's. */
    private String fileSentence(String rel) throws IOException {
        if (rel.endsWith(".java")) {
            Unit unit = this.units.stream().filter(u -> u.rel().equals(rel)).findFirst().orElse(null);
            ClassTree top = unit == null ? null : topLevel(unit);
            return top == null ? "" : firstSentence(paragraph(new TreePath(new TreePath(unit.tree()), top)));
        }
        return firstProse(header(rel));
    }

    /** The project files and classes whose text names a file by its file name, as links from {@code here}. */
    private List<String> namedBy(String rel, String here, Map<String, ProjectFile> files) throws IOException {
        String name = rel.substring(rel.lastIndexOf('/') + 1);
        return mentions(Pattern.compile("(?<![\\w.-])" + Pattern.quote(name) + "(?![\\w-])"), rel, here, files);
    }

    private List<String> mentions(Pattern pattern, String self, String here, Map<String, ProjectFile> files)
            throws IOException {
        Map<String, String> found = new TreeMap<>();
        for (Unit unit : this.units) {
            if (!unit.rel().equals(self) && !unit.rel().equals(GENERATOR) && pattern.matcher(unit.text()).find()) {
                found.put(unit.simpleName() + " " + unit.rel(), unitLink(here, unit, files));
            }
        }
        for (String rel : this.scanned) {
            if (!rel.equals(self) && !rel.endsWith(".java") && pattern.matcher(fileText(rel)).find()) {
                String name = rel.substring(rel.lastIndexOf('/') + 1);
                ProjectFile own = files.get(rel);
                found.put(name + " " + rel, own != null ? link(here, own.page(), own.title()) : link(here, rel, name));
            }
        }
        return new ArrayList<>(found.values());
    }

    /** A link to a class's chapter, to its suite's or tool's chapter, or else to its source. */
    private String unitLink(String here, Unit unit, Map<String, ProjectFile> files) {
        ProjectFile own = files.get(unit.rel());
        if (own != null) {
            return link(here, own.page(), unit.simpleName());
        }
        Type type = this.typesByFqn.get(unit.pkg() + "." + unit.simpleName());
        if (type != null && type.unit() == unit) {
            return "[" + type.name() + "](" + relative(here, chapterPath(type)) + ")";
        }
        return link(here, unit.rel(), unit.simpleName());
    }

    private String moduleOf(String rel) {
        return this.modules.stream().filter(m -> rel.startsWith(m + "/")).max(Comparator.comparingInt(String::length))
                .orElse(null);
    }

    // ---------------------------------------------------------------- YAML

    /**
     * The keys of a YAML file, read line by line: each key's dotted path, with {@code []} for a list item,
     * the last paragraph of the comment written right above it, and its scalar value. The file's opening
     * comment describes the file, not its first key.
     */
    private static List<YamlKey> yamlKeys(List<String> lines) {
        List<YamlKey> keys = new ArrayList<>();
        List<Integer> indents = new ArrayList<>();
        List<String> segments = new ArrayList<>();
        List<String> comment = new ArrayList<>();
        boolean opening = true;
        int block = -1;
        for (String raw : lines) {
            String line = raw.stripTrailing();
            int indent = line.length() - line.stripLeading().length();
            if (block >= 0) {
                if (line.isBlank() || indent > block) {
                    continue;
                }
                block = -1;
            }
            String stripped = line.strip();
            if (stripped.isEmpty()) {
                opening = false;
                comment.clear();
                continue;
            }
            if (stripped.startsWith("#")) {
                if (!opening) {
                    comment.add(stripped.replaceFirst("^#+ ?", ""));
                }
                continue;
            }
            opening = false;
            Matcher key = YAML_KEY.matcher(line);
            if (stripped.equals("---") || stripped.equals("...") || !key.matches()) {
                comment.clear();
                continue;
            }
            int dash = key.group(1).length();
            int at = dash + (key.group(2) == null ? 0 : key.group(2).length());
            if (key.group(2) != null) {
                while (!indents.isEmpty() && indents.getLast() > dash) {
                    indents.removeLast();
                    segments.removeLast();
                }
                indents.add(dash + 1);
                segments.add("[]");
            }
            else {
                while (!indents.isEmpty() && indents.getLast() >= at) {
                    indents.removeLast();
                    segments.removeLast();
                }
            }
            indents.add(at);
            segments.add(key.group(3).strip().replaceAll("^[\"']|[\"']$", ""));
            String value = key.group(4) == null ? "" : key.group(4).replaceFirst("(^|\\s+)#.*$", "").strip();
            if (value.matches("[|>][-+0-9]*")) {
                block = at;
                value = "";
            }
            StringBuilder path = new StringBuilder();
            for (String segment : segments) {
                path.append(segment.equals("[]") || path.isEmpty() ? "" : ".").append(segment);
            }
            int depth = (int) segments.stream().filter(s -> !s.equals("[]")).count();
            List<String> paragraph = new ArrayList<>();
            boolean ended = false;
            for (String text : comment) {
                if (COMMENTED_KEY.matcher(text).matches()) {
                    paragraph.clear();
                    ended = false;
                }
                else if (text.isBlank()) {
                    ended = !paragraph.isEmpty();
                }
                else if (!ended && !text.startsWith("  ")) {
                    paragraph.add(text);
                }
            }
            keys.add(new YamlKey(path.toString(), depth, collapse(String.join(" ", paragraph)), value));
            comment.clear();
        }
        return keys;
    }

    private static String unquote(String value) {
        return value.replaceAll("^([\"'])(.*)\\1$", "$2");
    }

    /** The last name in a YAML key's path. */
    private static String leaf(String path) {
        return path.substring(Math.max(path.lastIndexOf('.'), path.lastIndexOf(']')) + 1);
    }

    /** The names of the keys right under a top-level key. */
    private static List<String> childKeys(List<YamlKey> keys, String parent) {
        return keys.stream().filter(k -> k.depth() == 2 && k.path().startsWith(parent + ".")).map(k -> leaf(k.path()))
                .toList();
    }

    // ---------------------------------------------------------------- Cucumber

    /** A feature's tags, its description, its scenarios and its background's steps, read line by line. */
    private static Feature feature(List<String> lines) {
        List<String> tags = new ArrayList<>();
        List<String> featureTags = new ArrayList<>();
        List<String> description = new ArrayList<>();
        List<String> background = new ArrayList<>();
        List<Scenario> scenarios = new ArrayList<>();
        String state = "start";
        String name = null;
        List<String> scenarioTags = List.of();
        List<String> steps = new ArrayList<>();
        boolean outline = false;
        List<String> columns = null;
        List<String> example = null;
        int examples = 0;
        boolean docString = false;
        for (String raw : lines) {
            String line = raw.strip();
            if (line.startsWith("\"\"\"") || line.startsWith("```")) {
                docString = !docString;
                continue;
            }
            if (docString || line.startsWith("#")) {
                continue;
            }
            Matcher heading = Pattern.compile("^(Feature|Background|Scenario Outline|Scenario Template|Scenario|Example|"
                    + "Examples|Scenarios):\\s*(.*)$").matcher(line);
            if (heading.matches()) {
                String keyword = heading.group(1);
                if (keyword.equals("Examples") || keyword.equals("Scenarios")) {
                    state = "examples";
                    columns = null;
                    continue;
                }
                if (name != null) {
                    scenarios.add(new Scenario(name, scenarioTags, fill(steps, columns, example), outline, examples));
                }
                name = null;
                if (keyword.equals("Feature")) {
                    featureTags = List.copyOf(tags);
                    state = "description";
                }
                else if (keyword.equals("Background")) {
                    state = "background";
                }
                else {
                    name = heading.group(2);
                    scenarioTags = List.copyOf(tags);
                    steps = new ArrayList<>();
                    outline = keyword.startsWith("Scenario O") || keyword.startsWith("Scenario T");
                    columns = null;
                    example = null;
                    examples = 0;
                    state = "scenario";
                }
                tags.clear();
                continue;
            }
            if (line.matches("(@\\S+\\s*)+")) {
                Arrays.stream(line.split("\\s+")).forEach(tags::add);
                continue;
            }
            if (state.equals("description")) {
                description.add(line);
                continue;
            }
            Matcher step = Pattern.compile("^(?:Given|When|Then|And|But|\\*)\\s+(.*)$").matcher(line);
            if ((state.equals("scenario") || state.equals("background")) && step.matches()) {
                (state.equals("background") ? background : steps).add(step.group(1));
            }
            else if (state.equals("examples") && line.startsWith("|")) {
                List<String> cells = Arrays.stream(line.substring(1, line.lastIndexOf('|')).split("\\|"))
                        .map(String::strip).toList();
                if (columns == null) {
                    columns = cells;
                }
                else {
                    example = example == null ? cells : example;
                    examples++;
                }
            }
        }
        if (name != null) {
            scenarios.add(new Scenario(name, scenarioTags, fill(steps, columns, example), outline, examples));
        }
        while (!description.isEmpty() && description.getLast().isBlank()) {
            description.removeLast();
        }
        return new Feature(featureTags, description, scenarios, background);
    }

    /** An outline's steps with each {@code <column>} replaced by its first example's value. */
    private static List<String> fill(List<String> steps, List<String> columns, List<String> example) {
        if (columns == null || example == null) {
            return List.copyOf(steps);
        }
        return steps.stream().map(step -> {
            String filled = step;
            for (int i = 0; i < columns.size() && i < example.size(); i++) {
                filled = filled.replace("<" + columns.get(i) + ">", example.get(i));
            }
            return filled;
        }).toList();
    }

    /** The step definitions in a module's tests, each a Cucumber expression made a regular expression. */
    private List<StepDefinition> stepDefinitions(String module) {
        Map<String, String> types = new HashMap<>();
        List<Map.Entry<Unit, String>> expressions = new ArrayList<>();
        for (Unit unit : this.units) {
            if (!unit.module().equals(module) || unit.set().equals("main") || unit.set().equals("tool")
                    || !unit.text().contains("io.cucumber")) {
                continue;
            }
            new TreeScanner<Void, Void>() {

                @Override
                public Void visitMethod(MethodTree method, Void unused) {
                    for (AnnotationTree annotation : method.getModifiers().getAnnotations()) {
                        String name = annotationName(annotation);
                        String value = annotationValue(annotation, "value");
                        if (value != null && STEP_ANNOTATIONS.contains(name)) {
                            expressions.add(Map.entry(unit, value));
                        }
                        if (value != null && name.equals("ParameterType")) {
                            String named = annotationValue(annotation, "name");
                            types.put(named != null ? named : method.getName().toString(), value);
                        }
                    }
                    return null;
                }
            }.scan(unit.tree(), null);
        }
        return expressions.stream().map(e -> new StepDefinition(e.getKey(), cucumberRegex(e.getValue(), types))).toList();
    }

    /** An annotation's string attribute: {@code value} may be written without its name. */
    private static String annotationValue(AnnotationTree annotation, String attribute) {
        for (ExpressionTree argument : annotation.getArguments()) {
            if (argument instanceof AssignmentTree assignment) {
                if (assignment.getVariable().toString().equals(attribute)) {
                    return stringValue(assignment.getExpression());
                }
            }
            else if (attribute.equals("value")) {
                return stringValue(argument);
            }
        }
        return null;
    }

    /**
     * A Cucumber expression as a regular expression: {@code {type}} parameters, {@code (optional)} text and
     * {@code a/b} alternatives. An expression that starts with ^ or ends with $ already is one.
     */
    private static Pattern cucumberRegex(String expression, Map<String, String> types) {
        if (expression.startsWith("^") || expression.endsWith("$")) {
            return Pattern.compile(expression);
        }
        StringBuilder regex = new StringBuilder("^");
        Matcher part = Pattern.compile("\\S+|\\s+").matcher(expression);
        while (part.find()) {
            String word = part.group();
            if (word.isBlank()) {
                regex.append("\\s+");
                continue;
            }
            if (word.contains("/") && !word.contains("{") && !word.contains("(")) {
                regex.append("(?:").append(Arrays.stream(word.split("/")).map(Pattern::quote)
                        .collect(Collectors.joining("|"))).append(')');
                continue;
            }
            for (int i = 0; i < word.length(); i++) {
                char c = word.charAt(i);
                int close = c == '{' ? word.indexOf('}', i) : c == '(' ? word.indexOf(')', i) : -1;
                if (close > i) {
                    String inside = word.substring(i + 1, close);
                    regex.append(c == '{' ? "(?:" + parameterRegex(inside, types) + ")" : "(?:" + Pattern.quote(inside) + ")?");
                    i = close;
                }
                else {
                    regex.append(Pattern.quote(String.valueOf(c)));
                }
            }
        }
        return Pattern.compile(regex.append('$').toString());
    }

    private static String parameterRegex(String name, Map<String, String> types) {
        return switch (name) {
            case "int", "long", "short", "byte", "biginteger" -> "-?\\d+";
            case "float", "double", "bigdecimal" -> "-?\\d*[.,]?\\d+";
            case "word" -> "\\S+";
            case "string" -> "\"[^\"]*\"|'[^']*'";
            case "" -> ".*";
            default -> types.getOrDefault(name, ".*");
        };
    }

    // ---------------------------------------------------------------- XML

    private static Document xml(Path file) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(file.toFile());
        }
        catch (ParserConfigurationException | SAXException ex) {
            throw new IllegalStateException(file + " is not well-formed XML: " + ex.getMessage(), ex);
        }
    }

    private static Element child(Element parent, String name) {
        List<Element> found = children(parent, name);
        return found.isEmpty() ? null : found.getFirst();
    }

    /** An element's child elements with a name, or all of them when the name is null. */
    private static List<Element> children(Element parent, String name) {
        List<Element> found = new ArrayList<>();
        for (Node node = parent == null ? null : parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && (name == null || element.getTagName().equals(name))) {
                found.add(element);
            }
        }
        return found;
    }

    private static String text(Element element) {
        return element == null ? "" : collapse(element.getTextContent());
    }

    /** The comment written right before an element, among its siblings, or an empty string. */
    private static String commentBefore(Element element) {
        for (Node node = element.getPreviousSibling(); node != null; node = node.getPreviousSibling()) {
            if (node instanceof Comment comment) {
                return collapse(comment.getData());
            }
            if (node instanceof Element) {
                return "";
            }
        }
        return "";
    }

    // ---------------------------------------------------------------- write and check

    private List<String> orphans(Map<String, String> pages) throws IOException {
        Path dir = this.root.resolve(CHAPTERS);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(Files::isRegularFile).map(f -> rel(this.root, f)).filter(f -> !pages.containsKey(f))
                    .sorted().toList();
        }
    }

    /** Relative links in the docs, as they will read once the pages are written, whose target does not exist. */
    private List<String> deadLinks(Map<String, String> pages, List<String> orphans) throws IOException {
        Set<String> markdown = new TreeSet<>(pages.keySet());
        markdown.add("README.md");
        try (Stream<Path> walk = Files.walk(this.root.resolve("docs"))) {
            walk.filter(f -> f.toString().endsWith(".md")).map(f -> rel(this.root, f)).forEach(markdown::add);
        }
        markdown.removeAll(orphans);
        List<String> dead = new ArrayList<>();
        for (String page : markdown) {
            if (!page.endsWith(".md")) {
                continue;
            }
            String text = pages.containsKey(page) ? pages.get(page) : Files.readString(this.root.resolve(page));
            Matcher link = LINK.matcher(text.replaceAll("(?s)```.*?```", ""));
            while (link.find()) {
                String target = link.group(1);
                if (target.startsWith("http:") || target.startsWith("https:") || target.startsWith("mailto:")
                        || target.startsWith("#")) {
                    continue;
                }
                String path = target.replaceAll("[#?].*$", "");
                Path resolved = path.startsWith("/") ? this.root.resolve(path.substring(1))
                        : this.root.resolve(page).getParent().resolve(path);
                String relative = rel(this.root, resolved.normalize());
                boolean exists = pages.containsKey(relative)
                        || Files.exists(resolved.normalize()) && !orphans.contains(relative);
                if (!exists) {
                    dead.add(page + " -> " + target);
                }
            }
        }
        return dead;
    }

    private static void removeEmptyDirectories(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                if (Files.isDirectory(path) && !path.equals(dir)) {
                    try (Stream<Path> children = Files.list(path)) {
                        if (children.findAny().isEmpty()) {
                            Files.delete(path);
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Javadoc

    private String paragraph(TreePath path) {
        DocCommentTree doc = this.docs.getDocCommentTree(path);
        return doc == null ? "" : firstParagraph(doc.getFullBody());
    }

    private static String firstParagraph(List<? extends DocTree> body) {
        StringBuilder out = new StringBuilder();
        for (DocTree node : body) {
            if (node instanceof TextTree text) {
                Matcher blank = BLANK_LINE.matcher(text.getBody());
                while (blank.find()) {
                    String before = out + text.getBody().substring(0, blank.start());
                    if (!before.isBlank()) {
                        return collapse(before);
                    }
                }
                out.append(text.getBody());
            }
            else if (node instanceof StartElementTree element
                    && BLOCK_ELEMENTS.contains(element.getName().toString().toLowerCase(Locale.ROOT))) {
                if (!out.toString().isBlank()) {
                    break;
                }
            }
            else {
                out.append(inline(node));
            }
        }
        return collapse(out.toString());
    }

    private static String inline(DocTree node) {
        return switch (node) {
            case ErroneousTree erroneous -> erroneous.getBody();
            case TextTree text -> text.getBody();
            case LiteralTree literal -> literal.getKind() == DocTree.Kind.CODE ? code(literal.getBody().getBody())
                    : literal.getBody().getBody();
            case LinkTree link when !link.getLabel().isEmpty() ->
                link.getLabel().stream().map(Chapters::inline).collect(Collectors.joining());
            case LinkTree link when link.getReference() != null -> link.getKind() == DocTree.Kind.LINK
                    ? code(reference(link.getReference().getSignature())) : reference(link.getReference().getSignature());
            case EntityTree entity -> entity(entity.getName().toString());
            case SummaryTree summary -> summary.getSummary().stream().map(Chapters::inline).collect(Collectors.joining());
            case IndexTree index -> inline(index.getSearchTerm());
            case UnknownInlineTagTree unknown ->
                unknown.getContent().stream().map(Chapters::inline).collect(Collectors.joining());
            default -> "";
        };
    }

    /** A Javadoc reference as a reader would say it: the package left out and a member after a dot. */
    private static String reference(String signature) {
        int hash = signature.indexOf('#');
        String type = hash < 0 ? signature : signature.substring(0, hash);
        String member = hash < 0 ? "" : signature.substring(hash + 1);
        String[] parts = type.split("\\.");
        int first = 0;
        while (first < parts.length - 1 && !parts[first].isEmpty() && Character.isLowerCase(parts[first].charAt(0))) {
            first++;
        }
        String simple = String.join(".", Arrays.copyOfRange(parts, first, parts.length));
        if (type.isEmpty()) {
            return member;
        }
        return member.isEmpty() ? simple : simple + "." + member;
    }

    /** An HTML entity as text, except the ones markdown would read as markup, which stay entities. */
    private static String entity(String name) {
        return switch (name) {
            case "lt", "gt", "amp" -> "&" + name + ";";
            case "quot" -> "\"";
            case "apos" -> "'";
            case "nbsp" -> " ";
            default -> name.startsWith("#x") ? Character.toString(Integer.parseInt(name.substring(2), 16))
                    : name.startsWith("#") ? Character.toString(Integer.parseInt(name.substring(1))) : "&" + name + ";";
        };
    }

    /** The text up to the first full stop that ends a sentence, outside inline code. */
    private static String firstSentence(String text) {
        boolean inCode = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '`') {
                inCode = !inCode;
            }
            else if (!inCode && (c == '.' || c == '!' || c == '?')
                    && (i + 1 == text.length() || Character.isWhitespace(text.charAt(i + 1)))
                    && !text.substring(0, i + 1).matches("(?s).*\\b(e\\.g|i\\.e)\\.$")) {
                return text.substring(0, i + 1);
            }
        }
        return text;
    }

    private static String humanize(String name) {
        return name.replaceAll("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])|(?<=[A-Za-z])(?=[0-9])", " ")
                .toLowerCase(Locale.ROOT);
    }

    // ---------------------------------------------------------------- trees

    private ClassTree topLevel(Unit unit) {
        for (Tree declaration : unit.tree().getTypeDecls()) {
            if (declaration instanceof ClassTree type && type.getSimpleName().contentEquals(unit.simpleName())) {
                return type;
            }
        }
        return null;
    }

    /** The top-level project type {@code fqn} names or is nested in; null when it names none. */
    private String topLevelType(String fqn) {
        String name = fqn;
        while (name != null && !this.typesByFqn.containsKey(name)) {
            int dot = name.lastIndexOf('.');
            name = dot < 0 ? null : name.substring(0, dot);
        }
        return name;
    }

    /** The project or library class a simple or dotted name means in a compilation unit, or null. */
    private String resolve(Unit unit, String name) {
        if (this.projectTypes.contains(name)) {
            return name;
        }
        String head = head(name);
        String tail = name.substring(head.length());
        for (String imported : unit.imports()) {
            if (imported.endsWith("." + head)) {
                return imported + tail;
            }
        }
        String samePackage = unit.pkg().isEmpty() ? name : unit.pkg() + "." + name;
        if (this.projectTypes.contains(samePackage)) {
            return samePackage;
        }
        for (Tree declaration : unit.tree().getTypeDecls()) {
            if (declaration instanceof ClassTree type) {
                String nested = (unit.pkg().isEmpty() ? "" : unit.pkg() + ".") + type.getSimpleName() + "." + name;
                if (this.projectTypes.contains(nested)) {
                    return nested;
                }
            }
        }
        for (String imported : unit.imports()) {
            if (imported.endsWith(".*")) {
                String candidate = imported.substring(0, imported.length() - 1) + name;
                if (this.projectTypes.contains(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static String typeName(Tree tree) {
        return switch (tree) {
            case ParameterizedTypeTree parameterized -> typeName(parameterized.getType());
            case AnnotatedTypeTree annotated -> typeName(annotated.getUnderlyingType());
            case IdentifierTree identifier -> identifier.getName().toString();
            case MemberSelectTree member -> typeName(member.getExpression()) + "." + member.getIdentifier();
            default -> tree.toString();
        };
    }

    private static Set<String> identifiers(Tree tree) {
        Set<String> names = new LinkedHashSet<>();
        new TreeScanner<Void, Void>() {

            @Override
            public Void visitIdentifier(IdentifierTree node, Void unused) {
                names.add(node.getName().toString());
                return null;
            }
        }.scan(tree, null);
        return names;
    }

    private static String annotationName(AnnotationTree annotation) {
        String name = typeName(annotation.getAnnotationType());
        return name.substring(name.lastIndexOf('.') + 1);
    }

    private static boolean annotated(MethodTree method, String name) {
        return method.getModifiers().getAnnotations().stream().anyMatch(a -> annotationName(a).equals(name));
    }

    private static boolean has(Tree tree, Modifier modifier) {
        return switch (tree) {
            case MethodTree method -> method.getModifiers().getFlags().contains(modifier);
            case VariableTree variable -> variable.getModifiers().getFlags().contains(modifier);
            case ClassTree type -> type.getModifiers().getFlags().contains(modifier);
            default -> false;
        };
    }

    private static String kind(ClassTree type) {
        return switch (type.getKind()) {
            case INTERFACE -> "interface";
            case RECORD -> "record";
            case ENUM -> "enum";
            case ANNOTATION_TYPE -> "annotation";
            default -> "class";
        };
    }

    private String source(Unit unit, Tree tree) {
        long start = this.positions.getStartPosition(unit.tree(), tree);
        long end = this.positions.getEndPosition(unit.tree(), tree);
        if (start < 0 || end <= start) {
            return collapse(tree.toString());
        }
        return collapse(unit.text().substring((int) start, (int) end));
    }

    // ---------------------------------------------------------------- text and paths

    private static String chapterPath(Type type) {
        if (!type.pkg().equals(PROJECT) && !type.pkg().startsWith(PROJECT + ".")) {
            throw new IllegalStateException(type.unit().rel() + " is outside " + PROJECT);
        }
        String sub = type.pkg().substring(PROJECT.length()).replaceFirst("^\\.", "").replace('.', '/');
        return CHAPTERS + "/" + (sub.isEmpty() ? "" : sub + "/") + type.name() + ".md";
    }

    private static String link(String fromDirectory, String target) {
        return link(fromDirectory, target, target);
    }

    private static String link(String fromDirectory, String target, String text) {
        return "[" + text + "](" + relative(fromDirectory, target) + ")";
    }

    private static String relative(String fromDirectory, String target) {
        return Path.of(fromDirectory).relativize(Path.of(target)).toString().replace('\\', '/');
    }

    private static String directory(String page) {
        return page.substring(0, page.lastIndexOf('/'));
    }

    private static String rel(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static String code(String text) {
        return text.contains("`") ? "`` " + text + " ``" : "`" + text + "`";
    }

    private static String names(List<String> names) {
        return names.stream().map(n -> "`" + n + "`").collect(Collectors.joining(", "));
    }

    private static String list(List<String> items) {
        if (items.size() <= 1) {
            return String.join("", items);
        }
        return String.join(", ", items.subList(0, items.size() - 1)) + " and " + items.getLast();
    }

    /** The first USERS_SHOWN items and how many more there are, or all of them. */
    private static String shown(List<String> items) {
        if (items.size() <= USERS_SHOWN) {
            return list(items);
        }
        return String.join(", ", items.subList(0, USERS_SHOWN)) + " and " + (items.size() - USERS_SHOWN) + " more";
    }

    /** Names as code, the first sixteen and how many more there are. */
    private static String capped(List<String> items) {
        return items.size() <= 16 ? names(items) : names(items.subList(0, 16)) + " and " + (items.size() - 16) + " more";
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String article(String word) {
        return "AEIOUaeiou".indexOf(word.charAt(0)) >= 0 ? "an" : "a";
    }

    /** Text ending in a full stop, unless it is empty or ends a sentence already. */
    private static String sentence(String text) {
        return text.isEmpty() || text.matches("(?s).*[.!?]$") ? text : text + ".";
    }

    /** Comment text as markdown prose: what markdown would read as markup is escaped, inline code is kept. */
    private static String prose(String text) {
        StringBuilder out = new StringBuilder();
        boolean inCode = false;
        for (char c : text.toCharArray()) {
            if (c == '`') {
                inCode = !inCode;
            }
            else if (!inCode && (c == '\\' || c == '*' || c == '_' || c == '<')) {
                out.append('\\');
            }
            out.append(c);
        }
        return out.toString();
    }

    private static String collapse(String text) {
        return text.replaceAll("\\s+", " ").strip();
    }

    private static String simple(String name) {
        return name.substring(name.lastIndexOf('.') + 1);
    }

    private static String head(String name) {
        int dot = name.indexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private static List<String> modules(Path root) throws IOException {
        List<String> found = new ArrayList<>();
        for (Path parent : List.of(root, root.resolve("backends"))) {
            if (!Files.isDirectory(parent)) {
                continue;
            }
            try (Stream<Path> children = Files.list(parent)) {
                children.filter(d -> Files.isRegularFile(d.resolve("pom.xml")) && Files.isDirectory(d.resolve("src")))
                        .map(d -> rel(root, d)).sorted().forEach(found::add);
            }
        }
        return found;
    }
}
