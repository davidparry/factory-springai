package com.davidparry.factory.adapter.human;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import com.davidparry.factory.domain.run.HumanNotice;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * A mailbox or distribution list: a text and HTML message with the facts and a button, marked
 * {@code Auto-Submitted: auto-generated}, with no images or tracking. {@code smtp} sends through
 * Boot's {@code spring.mail.*} relay; {@code graph} calls Microsoft Graph's {@code sendMail} as the
 * {@code from} mailbox with the inbox's Entra app. Addresses live only in configuration.
 */
final class EmailInbox implements Inbox {

    static final String GRAPH = "https://graph.microsoft.com/v1.0";

    static final String GRAPH_SCOPE = "https://graph.microsoft.com/.default";

    private final String name;

    private final String from;

    private final List<String> to;

    private final Set<String> events;

    private final JavaMailSender smtp;

    private final URI graph;

    private final HttpSend http;

    private final EntraTokens tokens;

    private EmailInbox(String name, String from, List<String> to, Set<String> events, JavaMailSender smtp, URI graph,
            HttpSend http, EntraTokens tokens) {
        this.name = Objects.requireNonNull(name, "name");
        this.from = Objects.requireNonNull(from, "from");
        this.to = List.copyOf(to);
        this.events = Set.copyOf(events);
        this.smtp = smtp;
        this.graph = graph;
        this.http = http;
        this.tokens = tokens;
    }

    static EmailInbox smtp(String name, String from, List<String> to, Set<String> events, JavaMailSender sender) {
        return new EmailInbox(name, from, to, events, Objects.requireNonNull(sender, "sender"), null, null, null);
    }

    static EmailInbox graph(String name, String from, List<String> to, Set<String> events, String graphUrl,
            HttpSend http, EntraTokens tokens) {
        URI send = URI.create(graphUrl.replaceAll("/+$", "") + "/users/" + URLEncoder.encode(from,
                StandardCharsets.UTF_8) + "/sendMail");
        return new EmailInbox(name, from, to, events, null, send, Objects.requireNonNull(http, "http"),
                Objects.requireNonNull(tokens, "tokens"));
    }

    @Override
    public String name() {
        return this.name;
    }

    @Override
    public String type() {
        return "email";
    }

    @Override
    public boolean hears(String event) {
        return this.events.contains(event);
    }

    @Override
    public Attempt send(HumanNotice notice, String delivery) {
        NoticeFacts facts = NoticeFacts.of(notice);
        return this.smtp != null ? smtp(facts) : graph(facts);
    }

    private Attempt smtp(NoticeFacts facts) {
        try {
            MimeMessage message = this.smtp.createMimeMessage();
            MimeMessageHelper mail = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            mail.setFrom(this.from);
            mail.setTo(this.to.toArray(String[]::new));
            mail.setSubject(facts.headline());
            mail.setText(text(facts), html(facts));
            message.setHeader("Auto-Submitted", "auto-generated");
            this.smtp.send(message);
            return new Attempt.Sent();
        }
        catch (MessagingException | MailParseException | MailPreparationException ex) {
            return new Attempt.Permanent("smtp-message");
        }
        catch (MailAuthenticationException ex) {
            return new Attempt.Permanent("smtp-auth");
        }
        catch (MailException ex) {
            return smtpFailure(ex);
        }
    }

    /** The relay's reply code decides: a 5xx is permanent; a 4xx, or no code, is worth another attempt. */
    static Attempt smtpFailure(Throwable failure) {
        Set<Throwable> causes = new LinkedHashSet<>();
        collect(failure, causes);
        for (Throwable cause : causes) {
            int code = code(cause);
            if (code >= 500) {
                return new Attempt.Permanent("smtp-" + code);
            }
            if (code >= 400) {
                return new Attempt.Retry("smtp-" + code, null);
            }
        }
        return new Attempt.Retry("smtp", null);
    }

    private static void collect(Throwable failure, Set<Throwable> causes) {
        if (failure == null || !causes.add(failure)) {
            return;
        }
        if (failure instanceof MailSendException send) {
            send.getFailedMessages().values().forEach(cause -> collect(cause, causes));
        }
        if (failure instanceof MessagingException messaging) {
            collect(messaging.getNextException(), causes);
        }
        collect(failure.getCause(), causes);
    }

    /** The reply code lives on the mail provider's own exceptions, which are on the runtime classpath only. */
    private static int code(Throwable cause) {
        try {
            return cause.getClass().getMethod("getReturnCode").invoke(cause) instanceof Integer code ? code : 0;
        }
        catch (ReflectiveOperationException | RuntimeException ex) {
            return 0;
        }
    }

    private Attempt graph(NoticeFacts facts) {
        Optional<String> token = this.tokens.token(GRAPH_SCOPE);
        if (token.isEmpty()) {
            return new Attempt.Retry("entra-token", null);
        }
        JsonNodeFactory nodes = JsonNodeFactory.instance;
        ObjectNode request = nodes.objectNode();
        ObjectNode message = request.putObject("message");
        message.put("subject", facts.headline());
        message.putObject("body").put("contentType", "HTML").put("content", html(facts));
        ArrayNode recipients = message.putArray("toRecipients");
        this.to.forEach(address -> recipients.addObject().putObject("emailAddress").put("address", address));
        request.put("saveToSentItems", false);
        return this.http.post(this.graph, "application/json", JsonSchemas.JSON.writeValueAsString(request),
                Map.of("Authorization", "Bearer " + token.get()));
    }

    static String text(NoticeFacts facts) {
        StringBuilder text = new StringBuilder(facts.headline()).append("\n\n");
        facts.facts().forEach(fact -> text.append(fact.label()).append(": ").append(fact.value()).append('\n'));
        if (!facts.link().isEmpty()) {
            text.append('\n').append(NoticeFacts.BUTTON).append(": ").append(facts.link()).append('\n');
        }
        return text.append('\n').append(facts.footer()).append('\n').toString();
    }

    static String html(NoticeFacts facts) {
        StringBuilder html = new StringBuilder("<!doctype html><html><body style=\"font-family:sans-serif\">");
        html.append("<h2>").append(MarkdownPage.escape(facts.headline())).append("</h2><table>");
        facts.facts().forEach(fact -> html.append("<tr><th align=\"left\">").append(MarkdownPage.escape(fact.label()))
                .append("</th><td>").append(MarkdownPage.escape(fact.value())).append("</td></tr>"));
        html.append("</table>");
        if (!facts.link().isEmpty()) {
            html.append("<p><a href=\"").append(MarkdownPage.escape(facts.link())).append("\" style=\"display:")
                    .append("inline-block;padding:10px 16px;background:#1f6feb;color:#ffffff;text-decoration:none;")
                    .append("border-radius:6px\">").append(NoticeFacts.BUTTON).append("</a></p>");
        }
        return html.append("<p style=\"color:#666666\">").append(MarkdownPage.escape(facts.footer()))
                .append("</p></body></html>").toString();
    }
}
