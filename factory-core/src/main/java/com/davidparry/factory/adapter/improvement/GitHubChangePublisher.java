package com.davidparry.factory.adapter.improvement;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.core.io.DefaultResourceLoader;
import org.yaml.snakeyaml.Yaml;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.PublishResult;
import com.davidparry.factory.domain.run.SecretSource;

/**
 * Opens a pull request on GitHub for an allowlisted edit. It never merges. A disabled publisher, a
 * missing token, a path outside the allowlist, or a file over the size cap returns a note and the
 * judgment stays stored. The local branch is a separate step; this publisher only talks to GitHub.
 */
public final class GitHubChangePublisher implements ImprovementWorker.ChangePublisher {

    /** The largest file a judgment may write, in characters. The shipped application.yml is over 20,000. */
    static final int MAX_FILE_CHARS = 50_000;

    private static final String CODE = "factory-core/src/main/java/";

    private static final String FACTORY = CODE + "com/davidparry/factory/";

    public static final String PACK_ROOT = "factory-core/src/main/resources/";

    private static final Pattern PACK = Pattern.compile(PACK_ROOT + "agents/[A-Za-z0-9._-]+/"
            + "(?:system\\.md|skills/[A-Za-z0-9._-]+\\.md)");

    private static final Pattern CONFIG = Pattern.compile("factory-app/src/main/resources/application"
            + "(?:-[A-Za-z0-9._-]+)?\\.yml");

    private static final Pattern SAFE_PATH = Pattern.compile("[A-Za-z0-9_/-][A-Za-z0-9_./-]*");

    private static final Pattern PACKAGE = Pattern.compile("(?m)^\\h*package\\h+([\\w.]+)\\h*;");

    private static final Pattern JAVA_TYPE = Pattern.compile("(?m)^\\h*(?:(?:public|final|abstract|sealed)\\h+)*"
            + "(?:class|interface|record|enum)\\h+[\\w$]+[^\\r\\n]*\\{\\h*");

    private static final ClasspathAgentPackLoader PACKS = new ClasspathAgentPackLoader(new DefaultResourceLoader());

    /**
     * The code that checks the factory's work, besides every {@code *Guard} class: screening,
     * governance, the kill switch, the human gate, budgets and routing, the pass interceptors,
     * readiness, secrets, configuration, assurance, and this package. A folder ends in a slash.
     */
    static final List<String> VERIFIERS = List.of(
            FACTORY + "adapter/improvement/",
            FACTORY + "adapter/graph/DeliverySteps.java",
            FACTORY + "adapter/graph/EmptyReplyAdvisor.java",
            FACTORY + "adapter/graph/GraphImprovementWorkflow.java",
            FACTORY + "adapter/graph/ImprovementPrompts.java",
            FACTORY + "adapter/graph/ImprovementReplay.java",
            FACTORY + "adapter/graph/PassInterceptors.java",
            FACTORY + "adapter/graph/ScreenHook.java",
            FACTORY + "adapter/graph/FactoryRoute.java",
            FACTORY + "adapter/graph/DeliveryRoute.java",
            FACTORY + "adapter/agent/AutomaticToolCallback.java",
            FACTORY + "adapter/agent/ClasspathAgentPackLoader.java",
            FACTORY + "adapter/agent/ReadinessCanary.java",
            FACTORY + "adapter/agent/SpecMcpTools.java",
            FACTORY + "adapter/agent/SpecSessions.java",
            FACTORY + "adapter/readiness/",
            FACTORY + "adapter/secrets/",
            FACTORY + "adapter/llm/",
            FACTORY + "adapter/assurance/",
            FACTORY + "config/",
            FACTORY + "domain/delivery/DeliveryBuild.java",
            FACTORY + "domain/delivery/DeliveryChecks.java",
            FACTORY + "domain/memory/RequirementIds.java",
            FACTORY + "domain/readiness/CriteriaConflicts.java",
            FACTORY + "domain/readiness/GoldenCase.java",
            FACTORY + "domain/readiness/SpecDocument.java",
            FACTORY + "domain/run/",
            FACTORY + "domain/model/",
            FACTORY + "domain/assurance/");

    /** Keys an {@code application*.yml} edit may not change. A prefix covers every key under it. */
    static final List<String> PROTECTED_KEYS = List.of(
            "factory.admin",
            "factory.runs",
            "factory.screen",
            "factory.governance",
            "factory.canary",
            "factory.improvement",
            "factory.models.allowed",
            "factory.models.token-budgets",
            "factory.models.cost-budgets",
            "factory.models.agent-cost-budgets",
            "factory.tests",
            "factory.sandbox",
            "factory.assurance",
            "factory.applications",
            "factory.a2a",
            "factory.intake",
            "factory.spec",
            "management",
            "spring.ai");

    /** Stored when {@code factory.improvement.git.enabled} is false. */
    static final String GIT_OFF = "No pull request can be completed on the remote because git publishing is off.";

    /** Stored when the token secret does not resolve. */
    static final String TOKEN_MISSING =
            "No pull request can be completed on the remote because the GitHub token is missing.";

    /**
     * The note a run should show for a remote that was never configured. Older rows stored the
     * short form; this returns the warning those rows should carry.
     */
    static String remoteWarning(String note) {
        if ("git publishing is off".equals(note)) {
            return GIT_OFF;
        }
        if ("the GitHub token is missing".equals(note)) {
            return TOKEN_MISSING;
        }
        return note;
    }

    private final boolean enabled;

    private final String repository;

    private final String base;

    private final String tokenSecret;

    private final SecretSource secrets;

    private final GitHubClient client;

    private final JsonMapper json;

    public GitHubChangePublisher(boolean enabled, String repository, String base, String tokenSecret,
            SecretSource secrets, GitHubClient client, JsonMapper json) {
        this.enabled = enabled;
        this.repository = Objects.requireNonNull(repository, "repository");
        this.base = Objects.requireNonNull(base, "base");
        this.tokenSecret = Objects.requireNonNull(tokenSecret, "tokenSecret");
        this.secrets = Objects.requireNonNull(secrets, "secrets");
        this.client = Objects.requireNonNull(client, "client");
        this.json = Objects.requireNonNull(json, "json");
    }

    @Override
    public PublishResult open(String work, Judgment judgment) {
        if (!this.enabled) {
            return PublishResult.skipped(GIT_OFF);
        }
        if (judgment.edits().isEmpty()) {
            return PublishResult.skipped("the judgment has no file to publish");
        }
        if (!allowed(judgment)) {
            return PublishResult.skipped("a path is outside the allowlist");
        }
        String token;
        try {
            token = this.secrets.resolve(this.tokenSecret);
        }
        catch (RuntimeException ex) {
            return PublishResult.skipped(TOKEN_MISSING);
        }
        if (!configurationHolds(judgment, path -> remoteConfig(path, token))) {
            return PublishResult.skipped("a path is outside the allowlist");
        }
        String branch = branch(work, judgment.agent());
        String owner = this.repository.substring(0, this.repository.indexOf('/'));
        JsonNode baseRef = read("/repos/" + this.repository + "/git/ref/heads/" + this.base, token);
        String sha = baseRef.path("object").path("sha").asString();
        if (sha.isBlank()) {
            return PublishResult.skipped("the base branch could not be read");
        }
        Map<String, String> packShas = new HashMap<>();
        if (judgment.changeKind() == ChangeKind.PACK) {
            for (FileEdit edit : judgment.edits()) {
                JsonNode file = read(contents(edit) + "?ref=" + sha, token);
                String fileSha = file.path("sha").asString();
                if (!"file".equals(file.path("type").asString()) || fileSha.isBlank()) {
                    return PublishResult.skipped("the pack file is missing from the base branch");
                }
                packShas.put(edit.path(), fileSha);
            }
        }
        JsonNode existing = read("/repos/" + this.repository + "/pulls?head=" + owner + ":" + branch + "&state=open",
                token);
        if (existing.isArray() && !existing.isEmpty()) {
            String existingUrl = existing.get(0).path("html_url").asString();
            return existingUrl.isBlank() ? PublishResult.skipped("GitHub did not return a pull request url")
                    : PublishResult.opened(existingUrl);
        }
        ObjectNode ref = this.json.createObjectNode();
        ref.put("ref", "refs/heads/" + branch);
        ref.put("sha", sha);
        this.client.request("POST", "/repos/" + this.repository + "/git/refs", ref.toString(), token);
        for (FileEdit edit : judgment.edits()) {
            putFile(branch, edit, token, packShas.get(edit.path()));
        }
        ObjectNode pull = this.json.createObjectNode();
        pull.put("title", "Improve " + judgment.agent() + " after " + work);
        pull.put("head", branch);
        pull.put("base", this.base);
        pull.put("body", judgment.suggestion());
        JsonNode opened = this.json.readTree(
                this.client.request("POST", "/repos/" + this.repository + "/pulls", pull.toString(), token));
        String url = opened.path("html_url").asString();
        return url.isBlank() ? PublishResult.skipped("GitHub did not return a pull request url")
                : PublishResult.opened(url);
    }

    private void putFile(String branch, FileEdit edit, String token, String baseBlob) {
        String path = contents(edit);
        String current = baseBlob == null ? read(path + "?ref=" + branch, token).path("sha").asString() : baseBlob;
        ObjectNode body = this.json.createObjectNode();
        body.put("message", "Improve " + edit.path());
        body.put("content", Base64.getEncoder().encodeToString(edit.content().getBytes(StandardCharsets.UTF_8)));
        body.put("branch", branch);
        if (!current.isBlank()) {
            body.put("sha", current);
        }
        this.client.request("PUT", path, body.toString(), token);
    }

    private String contents(FileEdit edit) {
        return "/repos/" + this.repository + "/contents/" + edit.path();
    }

    private JsonNode read(String path, String token) {
        String body = this.client.request("GET", path, null, token);
        if (body == null || body.isBlank()) {
            return this.json.createObjectNode();
        }
        return this.json.readTree(body);
    }

    /**
     * A code or configuration path the factory itself may change. Workflow files, secrets, a pack's
     * {@code agent.md}, which holds the rules that ask a person, and the code that checks the
     * factory's work are refused, so the loop that improves the factory cannot loosen what judges it.
     */
    public static boolean allowed(Judgment judgment) {
        String agent = judgment.agent();
        ChangeKind kind = judgment.changeKind();
        return allowed(judgment.edits()) && allowed(agent, kind, judgment.edits(),
                kind == ChangeKind.PACK ? installedPackPaths(agent) : Set.of());
    }

    static Set<String> installedPackPaths(String agent) {
        if (agent.isBlank() || new AgentId(agent).improvement()) {
            return Set.of();
        }
        return PACKS.packSources(new AgentId(agent)).keySet().stream().map(path -> PACK_ROOT + path)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Checks kind and exact pack ownership as well as the shared repository sandbox. */
    public static boolean allowed(String agent, ChangeKind kind, List<FileEdit> edits, Set<String> packPaths) {
        if (agent.isBlank() || new AgentId(agent).improvement() || !allowed(edits)) {
            return false;
        }
        return edits.stream().allMatch(edit -> switch (kind) {
            case PACK -> packPaths.contains(edit.path()) && packPath(edit.path());
            case CODE -> factoryCode(edit);
            case CONFIGURATION -> CONFIG.matcher(edit.path()).matches()
                    && configurationKeeps(diskConfig(edit.path()), edit.content());
            case INSTRUCTION, NONE -> false;
        });
    }

    /** Structural check also used for previews; publication must check the judgment above. */
    public static boolean allowed(List<FileEdit> edits) {
        Set<String> paths = new HashSet<>();
        for (FileEdit edit : edits) {
            String path = edit.path();
            if (!SAFE_PATH.matcher(path).matches() || path.contains("..") || path.startsWith("/")
                    || path.contains("//") || path.contains("/./") || !paths.add(path.toLowerCase(Locale.ROOT))) {
                return false;
            }
            if (edit.content().length() > MAX_FILE_CHARS) {
                return false;
            }
            if (!factoryCode(edit) && !CONFIG.matcher(path).matches() && !packInstructions(edit)) {
                return false;
            }
        }
        return !edits.isEmpty();
    }

    static boolean packPath(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        return PACK.matcher(path).matches() && !reviewerPack(path) && !lower.endsWith("/agent.md");
    }

    /** Packs that judge the factory's work. The improvement loop may not rewrite them. */
    public static boolean reviewerPack(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        int agents = lower.indexOf("/agents/");
        if (agents < 0) {
            return false;
        }
        String rest = lower.substring(agents + "/agents/".length());
        int slash = rest.indexOf('/');
        String id = slash < 0 ? rest : rest.substring(0, slash);
        return id.equals("readiness") || id.startsWith("architecture.") || id.equals("tests.red-review")
                || id.equals("development.validate") || id.startsWith("improvement.") || id.equals("quality.judge")
                || id.equals("security.review");
    }

    /**
     * Whether {@code after} leaves every protected key as {@code before} had it. A file that cannot
     * be read or parsed is refused.
     */
    static boolean configurationKeeps(String before, String after) {
        Object left = loadYaml(before);
        Object right = loadYaml(after);
        if (left == FAILED || right == FAILED) {
            return false;
        }
        for (String key : PROTECTED_KEYS) {
            if (!same(at(left, key), at(right, key))) {
                return false;
            }
        }
        return true;
    }

    static boolean configurationHolds(Judgment judgment, java.util.function.Function<String, String> current) {
        if (judgment.changeKind() != ChangeKind.CONFIGURATION) {
            return true;
        }
        for (FileEdit edit : judgment.edits()) {
            if (!CONFIG.matcher(edit.path()).matches()
                    || !configurationKeeps(current.apply(edit.path()), edit.content())) {
                return false;
            }
        }
        return true;
    }

    /** A configuration edit that leaves the protected keys as the file on disk has them. */
    static boolean configurationEdit(FileEdit edit) {
        return !CONFIG.matcher(edit.path()).matches()
                || configurationKeeps(diskConfig(edit.path()), edit.content());
    }

    static String diskConfig(String path) {
        Path start = Path.of("").toAbsolutePath();
        while (start != null) {
            Path file = start.resolve(path);
            if (Files.isRegularFile(file)) {
                try {
                    return Files.readString(file);
                }
                catch (IOException ex) {
                    return "";
                }
            }
            start = start.getParent();
        }
        return "";
    }

    private String remoteConfig(String path, String token) {
        try {
            JsonNode file = read("/repos/" + this.repository + "/contents/" + path + "?ref=" + this.base, token);
            String encoded = file.path("content").asString().replace("\n", "");
            if (encoded.isBlank()) {
                return diskConfig(path);
            }
            return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        }
        catch (RuntimeException ex) {
            return "";
        }
    }

    private static final Object FAILED = new Object();

    private static final Object MISSING = new Object();

    private static Object loadYaml(String text) {
        if (text == null || text.isBlank()) {
            return FAILED;
        }
        try {
            Object loaded = new Yaml().load(text);
            return loaded == null ? Map.of() : loaded;
        }
        catch (RuntimeException ex) {
            return FAILED;
        }
    }

    private static Object at(Object node, String dotted) {
        Object current = node;
        for (String part : dotted.split("\\.")) {
            if (!(current instanceof Map<?, ?> map)) {
                return MISSING;
            }
            current = value(map, part);
            if (current == MISSING) {
                return MISSING;
            }
        }
        return current;
    }

    private static Object value(Map<?, ?> map, String key) {
        String wanted = normalize(key);
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (normalize(String.valueOf(entry.getKey())).equals(wanted)) {
                return entry.getValue() == null ? MISSING : entry.getValue();
            }
        }
        return MISSING;
    }

    private static String normalize(String key) {
        return key.toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static boolean same(Object left, Object right) {
        return Objects.equals(freeze(left), freeze(right));
    }

    private static Object freeze(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> frozen = new LinkedHashMap<>();
            map.forEach((key, nested) -> frozen.put(normalize(String.valueOf(key)), freeze(nested)));
            return frozen;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(GitHubChangePublisher::freeze).toList();
        }
        return value;
    }

    /** A pack instructs the agent; it is not a destination for a replay's Java implementation. */
    private static boolean packInstructions(FileEdit edit) {
        return packPath(edit.path()) && !PACKAGE.matcher(edit.content()).find() && !JAVA_TYPE.matcher(edit.content()).find();
    }

    private static boolean factoryCode(FileEdit edit) {
        String path = edit.path();
        if (!path.startsWith(FACTORY) || !path.endsWith(".java") || verifier(path)) {
            return false;
        }
        String directory = path.substring(CODE.length(), path.lastIndexOf('/')).replace('/', '.');
        var declaration = PACKAGE.matcher(edit.content());
        return declaration.find() && directory.equals(declaration.group(1)) && !declaration.find();
    }

    /** A guard, or one of the {@link #VERIFIERS}, in any case for the same reason. */
    static boolean verifier(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.endsWith("guard.java")) {
            return true;
        }
        for (String verifier : VERIFIERS) {
            String named = verifier.toLowerCase(Locale.ROOT);
            if (named.endsWith("/") ? lower.startsWith(named) : lower.equals(named)) {
                return true;
            }
        }
        return false;
    }

    static String branch(String work, String agent) {
        String raw = "improve/" + sanitize(work) + "/" + sanitize(agent);
        return raw.length() <= 80 ? raw : raw.substring(0, 80);
    }

    private static String sanitize(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            out.append(Character.isLetterOrDigit(c) ? c : '-');
        }
        return out.toString();
    }

    /** One GitHub API call. {@code body} is null for a GET. */
    public interface GitHubClient {

        String request(String method, String path, String body, String token);
    }
}
