package com.davidparry.factory.adapter.human;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.mail.javamail.JavaMailSender;

import com.davidparry.factory.domain.run.SecretSource;

/**
 * Builds the inboxes {@code factory.hitl.inboxes} names, checked at startup: a known type and
 * events, every URL on https, a Slack URL on {@code hooks.slack.com}, every named secret resolving,
 * and a complete {@code entra} block wherever one is given. A loopback address may use http, for a
 * test double or a laptop. A refusal names the inbox and the setting, never a secret's value.
 */
public final class Inboxes {

    static final Set<String> TYPES = Set.of("slack", "teams", "email", "webhook", "status-topic", "memory");

    static final Set<String> EVENTS = Set.of("opened", "decided");

    private static final Set<String> LOOPBACK = Set.of("localhost", "127.0.0.1", "[::1]", "::1");

    private Inboxes() {
    }

    /**
     * The inboxes in {@code settings}, by name.
     *
     * @param mail Boot's mail sender, or {@code null} when {@code spring.mail.host} is not set
     */
    public static Map<String, Inbox> build(Map<String, InboxSettings> settings, SecretSource secrets,
            JavaMailSender mail, HttpClient client, Clock clock, MemoryInbox.Deliveries memory) {
        HttpSend http = new HttpSend(client, clock);
        Map<String, Inbox> inboxes = new LinkedHashMap<>();
        settings.forEach((name, inbox) -> inboxes.put(name, inbox(name, inbox, secrets, mail, http, clock, memory)));
        return inboxes;
    }

    /** {@code url} checked: https, or http on a loopback address. */
    public static URI secure(String where, String url) {
        URI uri;
        try {
            uri = URI.create(url.strip());
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException(where + " is not a URL");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        boolean loopback = uri.getHost() != null && LOOPBACK.contains(uri.getHost().toLowerCase(Locale.ROOT));
        if (uri.getHost() == null || !("https".equals(scheme) || "http".equals(scheme) && loopback)) {
            throw new IllegalStateException(where + " must be an https URL");
        }
        return uri;
    }

    private static Inbox inbox(String name, InboxSettings settings, SecretSource secrets, JavaMailSender mail,
            HttpSend http, Clock clock, MemoryInbox.Deliveries memory) {
        String where = "factory.hitl.inboxes." + name;
        String type = settings.type() == null ? "" : settings.type().strip().toLowerCase(Locale.ROOT);
        if (!TYPES.contains(type)) {
            throw new IllegalStateException(where + ".type is " + (type.isEmpty() ? "required" : "'"
                    + settings.type() + "'") + "; use one of " + TYPES.stream().sorted().toList());
        }
        Set<String> events = events(where, type, settings.events());
        return switch (type) {
            case "slack" -> {
                URI url = secure(where + ".url-secret", secret(where, "url-secret", settings.urlSecret(), secrets));
                if (!"hooks.slack.com".equalsIgnoreCase(url.getHost()) && !loopback(url)) {
                    throw new IllegalStateException(where + ".url-secret must name a hooks.slack.com URL");
                }
                yield new SlackInbox(name, url, events, http);
            }
            case "teams" -> new TeamsInbox(name, secure(where + ".url-secret", secret(where, "url-secret",
                    settings.urlSecret(), secrets)), events, http, entra(where, settings.entra(), secrets, http, clock,
                            false));
            case "email" -> email(name, where, settings, events, secrets, mail, http, clock);
            case "webhook" -> new WebhookInbox(name, secure(where + ".url-secret", secret(where, "url-secret",
                    settings.urlSecret(), secrets)), secret(where, "signing-secret", settings.signingSecret(), secrets),
                    events, http, clock);
            case "status-topic" -> new StatusTopicInbox(name);
            default -> new MemoryInbox(name, events, memory);
        };
    }

    private static Inbox email(String name, String where, InboxSettings settings, Set<String> events,
            SecretSource secrets, JavaMailSender mail, HttpSend http, Clock clock) {
        if (settings.from() == null || settings.from().isBlank()) {
            throw new IllegalStateException(where + ".from is required");
        }
        if (settings.to().isEmpty() || settings.to().stream().anyMatch(address -> address == null
                || address.isBlank())) {
            throw new IllegalStateException(where + ".to lists at least one address");
        }
        String transport = settings.transport() == null ? "smtp"
                : settings.transport().strip().toLowerCase(Locale.ROOT);
        if ("smtp".equals(transport)) {
            if (mail == null) {
                throw new IllegalStateException(where + " sends by smtp, so set spring.mail.host");
            }
            return EmailInbox.smtp(name, settings.from().strip(), settings.to(), events, mail);
        }
        if (!"graph".equals(transport)) {
            throw new IllegalStateException(where + ".transport is '" + settings.transport() + "'; use smtp or graph");
        }
        String graph = settings.graphUrl() == null ? EmailInbox.GRAPH : settings.graphUrl();
        secure(where + ".graph-url", graph);
        return EmailInbox.graph(name, settings.from().strip(), settings.to(), events, graph, http,
                entra(where, settings.entra(), secrets, http, clock, true));
    }

    private static EntraTokens entra(String where, InboxSettings.Entra entra, SecretSource secrets, HttpSend http,
            Clock clock, boolean required) {
        if (entra == null) {
            if (required) {
                throw new IllegalStateException(where + " sends through Microsoft Graph, so it needs an entra block");
            }
            return null;
        }
        if (blank(entra.tenantId()) || blank(entra.clientId()) || blank(entra.clientSecret())) {
            throw new IllegalStateException(where + ".entra needs tenant-id, client-id and client-secret");
        }
        String authority = entra.authority() == null ? EntraTokens.AUTHORITY : entra.authority();
        secure(where + ".entra.authority", authority);
        return new EntraTokens(authority, entra.tenantId().strip(), entra.clientId().strip(),
                secret(where, "entra.client-secret", entra.clientSecret(), secrets), http, clock);
    }

    private static Set<String> events(String where, String type, List<String> events) {
        if (events.isEmpty()) {
            return Inbox.DEFAULT_EVENTS;
        }
        Set<String> heard = new LinkedHashSet<>();
        for (String event : events) {
            String name = event == null ? "" : event.strip().toLowerCase(Locale.ROOT);
            if (!EVENTS.contains(name)) {
                throw new IllegalStateException(where + ".events has '" + event + "'; use opened or decided");
            }
            heard.add(name);
        }
        if ("status-topic".equals(type) && heard.contains("decided")) {
            throw new IllegalStateException(where + " is the status topic, which hears only opened");
        }
        return heard;
    }

    private static String secret(String where, String key, String name, SecretSource secrets) {
        if (blank(name)) {
            throw new IllegalStateException(where + "." + key + " names the secret it needs");
        }
        try {
            return secrets.resolve(name.strip());
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException(where + "." + key + " names secret " + name.strip()
                    + ", which does not resolve", ex);
        }
    }

    private static boolean loopback(URI url) {
        return url.getHost() != null && LOOPBACK.contains(url.getHost().toLowerCase(Locale.ROOT));
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    /** A JDK client for the inboxes, which follows no redirects. */
    public static HttpClient client() {
        return HttpSend.client();
    }
}
