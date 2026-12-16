package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * A link issued for a request, in the {@code human-requests} slice. Each holder gets a link of its
 * own, so a decision records whose link it came through. The links of a request's newest issue are
 * its current ones; issuing again makes every older link stop working.
 *
 * @param request the request's id
 * @param hash the SHA-256 of the link's token, in lowercase hex
 * @param holder who the link was issued to: {@link #inbox} for a link sent to an inbox,
 *        {@link #person} for one the admin page showed a person; empty on a link from before links
 *        had holders
 * @param issue which issue of the request's links it belongs to: 1 when the request opened, one
 *        more each time the links are issued again; 0 on a link from before issues were counted,
 *        which only the newest of counts
 */
public record HumanLink(String request, String hash, long issuedAtMillis, String holder, int issue) {

    public HumanLink {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(hash, "hash");
        holder = holder == null ? "" : holder;
        if (issuedAtMillis < 0) {
            throw new IllegalArgumentException("A link needs an issue time");
        }
        if (issue < 0) {
            throw new IllegalArgumentException("A link's issue cannot be negative");
        }
    }

    /** The holder of a link sent to the inbox {@code name}. */
    public static String inbox(String name) {
        return "inbox:" + name;
    }

    /** The holder of the link issued to the inbox {@code name}: that inbox, or nobody for the empty name. */
    static String issuedTo(String name) {
        return name.isEmpty() ? "" : inbox(name);
    }

    /** The holder of a link the admin page showed {@code name}, and who an answer they post there is by. */
    public static String person(String name) {
        return "person:" + name;
    }

    /** The inbox this link was sent to; empty when it went to a person, or to nobody. */
    public String inboxName() {
        return this.holder.startsWith("inbox:") ? this.holder.substring("inbox:".length()) : "";
    }
}
