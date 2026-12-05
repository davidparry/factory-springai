package com.davidparry.factory.a2a;

import java.time.Duration;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

import org.a2aproject.sdk.common.A2AHeaders;
import org.a2aproject.sdk.grpc.utils.JSONRPCUtils;
import org.a2aproject.sdk.grpc.utils.ProtoUtils;
import org.a2aproject.sdk.jsonrpc.common.json.IdJsonMappingException;
import org.a2aproject.sdk.jsonrpc.common.json.InvalidParamsJsonMappingException;
import org.a2aproject.sdk.jsonrpc.common.json.JsonMappingException;
import org.a2aproject.sdk.jsonrpc.common.json.JsonProcessingException;
import org.a2aproject.sdk.jsonrpc.common.json.JsonUtil;
import org.a2aproject.sdk.jsonrpc.common.json.MethodNotFoundJsonMappingException;
import org.a2aproject.sdk.jsonrpc.common.wrappers.A2ARequest;
import org.a2aproject.sdk.jsonrpc.common.wrappers.A2AResponse;
import org.a2aproject.sdk.jsonrpc.common.wrappers.CancelTaskRequest;
import org.a2aproject.sdk.jsonrpc.common.wrappers.GetTaskRequest;
import org.a2aproject.sdk.jsonrpc.common.wrappers.SendMessageRequest;
import org.a2aproject.sdk.server.ServerCallContext;
import org.a2aproject.sdk.server.auth.UnauthenticatedUser;
import org.a2aproject.sdk.server.events.InMemoryQueueManager;
import org.a2aproject.sdk.server.events.MainEventBus;
import org.a2aproject.sdk.server.extensions.A2AExtensions;
import org.a2aproject.sdk.server.requesthandlers.DefaultRequestHandler;
import org.a2aproject.sdk.server.tasks.InMemoryTaskStore;
import org.a2aproject.sdk.spec.A2AError;
import org.a2aproject.sdk.spec.AgentCapabilities;
import org.a2aproject.sdk.spec.AgentCard;
import org.a2aproject.sdk.spec.AgentInterface;
import org.a2aproject.sdk.spec.AgentSkill;
import org.a2aproject.sdk.spec.Artifact;
import org.a2aproject.sdk.spec.HTTPAuthSecurityScheme;
import org.a2aproject.sdk.spec.InternalError;
import org.a2aproject.sdk.spec.InvalidParamsError;
import org.a2aproject.sdk.spec.InvalidRequestError;
import org.a2aproject.sdk.spec.JSONParseError;
import org.a2aproject.sdk.spec.MethodNotFoundError;
import org.a2aproject.sdk.spec.Part;
import org.a2aproject.sdk.spec.SecurityRequirement;
import org.a2aproject.sdk.spec.Task;
import org.a2aproject.sdk.spec.TaskNotCancelableError;
import org.a2aproject.sdk.spec.TaskState;
import org.a2aproject.sdk.spec.TransportProtocol;
import org.a2aproject.sdk.spec.UnsupportedOperationError;
import org.a2aproject.sdk.transport.jsonrpc.context.JSONRPCContextKeys;
import org.a2aproject.sdk.transport.jsonrpc.handler.JSONRPCHandler;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.a2a.server.AgentExecutorAdapter;
import org.springframework.ai.agent.checkpoint.CheckpointStore;
import org.springframework.http.HttpHeaders;

import com.google.gson.JsonSyntaxException;
import com.google.protobuf.MessageOrBuilder;

/**
 * The A2A SDK's server, wired by hand: its classes are CDI beans, which the factory does not run as
 * Spring beans. Tasks and their queues live in this instance's memory, so a restart forgets them; the
 * run each task drove stays on its board. Sending a message, getting a task and cancelling one are
 * served, and a task whose pass is under way takes neither a message nor a cancel until the pass
 * stops. Every other method answers unsupported: there is no streaming and there are no push
 * notifications, and tasks are not listed, since a task's history holds the requirements and answers
 * it was sent, which {@code /api/runs} never returns. Who may call is the run token's concern, so
 * the SDK does not tie tasks to callers.
 */
final class A2aServer implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(A2aServer.class);

    /** The states of a task whose pass is under way. */
    private static final Set<TaskState> PASSING = EnumSet.of(TaskState.TASK_STATE_SUBMITTED,
            TaskState.TASK_STATE_WORKING);

    private final AgentCard card;

    private final ExecutorService taskThreads = Executors
        .newThreadPerTaskExecutor(Thread.ofVirtual().name("a2a-task-", 0).factory());

    private final ExecutorService eventThreads = Executors
        .newThreadPerTaskExecutor(Thread.ofVirtual().name("a2a-events-", 0).factory());

    private final EventBusLoop loop;

    private final InMemoryTaskStore tasks = new InMemoryTaskStore();

    private final JSONRPCHandler handler;

    /**
     * A message waits up to {@code wait} for the pass it starts to stop. A longer pass leaves the
     * task working, and getting the task later shows where the pass stopped.
     */
    A2aServer(Agent<List<Part<?>>, List<Artifact>> agent, CheckpointStore checkpoints, AgentCard card,
            Duration wait) {
        this.card = card;
        MainEventBus bus = new MainEventBus();
        InMemoryQueueManager queues = new InMemoryQueueManager(this.tasks, bus);
        this.loop = new EventBusLoop(bus, this.tasks, queues);
        DefaultRequestHandler requests = DefaultRequestHandler.builder()
            .agentExecutor(new TaskExecutor(new AgentExecutorAdapter(agent), checkpoints, this.tasks))
            .taskStore(this.tasks)
            .queueManager(queues)
            .mainEventBusProcessor(this.loop)
            .executor(this.taskThreads)
            .eventConsumerExecutor(this.eventThreads)
            .agentCompletionTimeoutSeconds(Math.toIntExact(wait.toSeconds()))
            .authorizationRequired(false)
            .pushNotificationsEnabled(false)
            .build();
        this.handler = new JSONRPCHandler(card, requests, this.taskThreads);
    }

    /**
     * The factory's card: one skill, design from requirements, over JSON-RPC at {@code url}. A
     * {@code secured} card asks for the run token as a bearer token.
     */
    static AgentCard card(String version, String url, boolean secured) {
        AgentCard.Builder card = AgentCard.builder()
            .name("factory")
            .description("Judges whether requirements are ready to design, asks for what they are missing, "
                    + "then drafts the components, the risks, a task plan and its traceability.")
            .version(version)
            .capabilities(AgentCapabilities.builder().streaming(false).pushNotifications(false)
                .extendedAgentCard(false).build())
            .defaultInputModes(List.of("text/plain", "application/json"))
            .defaultOutputModes(List.of("application/json", "text/plain"))
            .skills(List.of(AgentSkill.builder()
                .id("design")
                .name("Design from requirements")
                .description("Send the requirements as text, with acceptance criteria such as AC-1. A data part may "
                        + "name the owner, the riskTier (low, medium or high) and the memory contexts. The task "
                        + "asks for answers when the requirements are not ready, waits while a person decides on "
                        + "a request, and completes with an artifact for each design output.")
                .tags(List.of("requirements", "design", "planning"))
                .examples(List.of("Charge the card in the customer's currency. AC-1: a EUR card is charged in EUR."))
                .build()))
            .supportedInterfaces(List.of(new AgentInterface(TransportProtocol.JSONRPC.asString(), url)));
        if (secured) {
            card.securitySchemes(Map.of("runToken", HTTPAuthSecurityScheme.builder().scheme("bearer")
                .description("The deployment's factory.runs.token").build()))
                .securityRequirements(List.of(SecurityRequirement.builder().scheme("runToken", List.of()).build()));
        }
        return card.build();
    }

    /** The card as JSON, with {@code url} as the address of its JSON-RPC interface. */
    String card(String url) throws JsonProcessingException {
        return JsonUtil.toJson(AgentCard.builder(this.card)
            .supportedInterfaces(List.of(new AgentInterface(TransportProtocol.JSONRPC.asString(), url)))
            .build());
    }

    /** The JSON-RPC response to {@code body}, an error response included. */
    String handle(String body, HttpHeaders headers) {
        ServerCallContext context = context(headers);
        try {
            A2ARequest<?> request = JSONRPCUtils.parseRequestBody(body, "");
            context.getState().put(JSONRPCContextKeys.METHOD_NAME_KEY, request.getMethod());
            return switch (request) {
                case SendMessageRequest send when passing(send.getParams().message().taskId()) ->
                        error(send.getId(), new UnsupportedOperationError(null,
                                "A pass of the task's run is under way; send the message once the task asks for input",
                                null));
                case SendMessageRequest send -> result(this.handler.onMessageSend(send, context),
                        ProtoUtils.ToProto::taskOrMessage);
                case GetTaskRequest get -> result(this.handler.onGetTask(get, context), ProtoUtils.ToProto::task);
                case CancelTaskRequest cancel when passing(cancel.getParams().id()) ->
                        error(cancel.getId(), new TaskNotCancelableError(
                                "A pass of the task's run is under way; cancel the task once it asks for input"));
                case CancelTaskRequest cancel -> result(this.handler.onCancelTask(cancel, context),
                        ProtoUtils.ToProto::task);
                default -> error(request.getId(), new UnsupportedOperationError());
            };
        }
        catch (InvalidParamsJsonMappingException ex) {
            return error(ex.getId(), new InvalidParamsError(null, ex.getMessage(), null));
        }
        catch (MethodNotFoundJsonMappingException ex) {
            return error(ex.getId(), new MethodNotFoundError(null, ex.getMessage(), null));
        }
        catch (IdJsonMappingException ex) {
            return error(ex.getId(), new InvalidRequestError(null, ex.getMessage(), null));
        }
        catch (JsonMappingException ex) {
            return error(null, new InvalidRequestError(null, ex.getMessage(), null));
        }
        catch (JsonSyntaxException | JsonProcessingException ex) {
            return error(null, new JSONParseError(ex.getMessage()));
        }
        catch (RuntimeException ex) {
            log.warn("An A2A request failed", ex);
            return error(null, new InternalError("Internal error"));
        }
    }

    /** Stops the event bus and the task threads. A pass still running is interrupted. */
    @Override
    public void close() {
        this.loop.close();
        this.taskThreads.shutdownNow();
        this.eventThreads.shutdownNow();
    }

    /**
     * Whether a pass of {@code task}'s run is under way. The SDK fails a task whose executor refuses
     * a message or a cancel, so both are refused here, before the SDK sees them.
     */
    private boolean passing(@Nullable String task) {
        Task stored = task == null ? null : this.tasks.get(task);
        return stored != null && PASSING.contains(stored.status().state());
    }

    private static <T> String result(A2AResponse<T> response, Function<T, ? extends MessageOrBuilder> proto) {
        if (response.getError() != null) {
            return error(response.getId(), response.getError());
        }
        return JSONRPCUtils.toJsonRPCResultResponse(response.getId(), proto.apply(response.getResult()));
    }

    private static String error(Object id, A2AError error) {
        return JSONRPCUtils.toJsonRPCErrorResponse(id, error);
    }

    /** The call's context. The headers go to the SDK without the run token. */
    private static ServerCallContext context(HttpHeaders headers) {
        Map<String, String> named = new HashMap<>();
        headers.forEach((name, values) -> {
            if (!HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)) {
                named.put(name, String.join(",", values));
            }
        });
        Map<String, Object> state = new HashMap<>();
        state.put(JSONRPCContextKeys.HEADERS_KEY, named);
        state.put(JSONRPCContextKeys.TENANT_KEY, "");
        state.put(ServerCallContext.TRANSPORT_KEY, TransportProtocol.JSONRPC);
        return new ServerCallContext(UnauthenticatedUser.INSTANCE, state,
                A2AExtensions.getRequestedExtensions(headers.getOrEmpty(A2AHeaders.A2A_EXTENSIONS)),
                headers.getFirst(A2AHeaders.A2A_VERSION));
    }
}
