package demo.security.util;

/**
 * Immutable value describing a server-validated session.
 *
 * Instances are only ever produced by {@link SessionStore#validate(String)}
 * after the presented session id has been checked against the server-side
 * session store (unknown/expired/revoked ids never produce an instance).
 * Code must never construct this object from untrusted client input.
 */
public record SessionHeader(String username, String sessionId) {
    /** Compatibility accessor for existing callers; same as {@link #username()}. */
    public String getUsername() { return this.username; }
    /** Compatibility accessor for existing callers; same as {@link #sessionId()}. */
    public String getSessionId() { return this.sessionId; }
}