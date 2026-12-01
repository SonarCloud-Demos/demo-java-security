package demo.security.util;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side session store.
 *
 * Session identifiers handed out by {@link #create(String)} are unguessable
 * (256 bits of {@link SecureRandom} output) and are only ever used as an
 * opaque lookup key into this store. The identity (username) associated
 * with a request is always resolved server-side via {@link #validate(String)}
 * -- callers must never trust a client-supplied username.
 *
 * Sessions expire after a period of inactivity (idle timeout) or after an
 * absolute lifetime has elapsed, whichever comes first. Sessions can also be
 * explicitly revoked (logout) or rotated (e.g. on privilege change).
 *
 * This class is thread-safe.
 */
public final class SessionStore {

    /** Idle timeout: a session not used for this long is considered expired. */
    static final long DEFAULT_IDLE_TIMEOUT_MILLIS = 30L * 60L * 1000L; // 30 minutes

    /** Absolute timeout: a session older than this is considered expired no matter what. */
    static final long DEFAULT_ABSOLUTE_TIMEOUT_MILLIS = 8L * 60L * 60L * 1000L; // 8 hours

    private static final SessionStore DEFAULT_INSTANCE = new SessionStore();

    private final Map<String, SessionRecord> sessions = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();
    private final Clock clock;
    private final long idleTimeoutMillis;
    private final long absoluteTimeoutMillis;

    public SessionStore() {
        this(Clock.systemUTC(), DEFAULT_IDLE_TIMEOUT_MILLIS, DEFAULT_ABSOLUTE_TIMEOUT_MILLIS);
    }

    /**
     * Package/test-visible constructor allowing an injectable clock and custom
     * timeouts so tests can simulate expiry without sleeping.
     */
    SessionStore(Clock clock, long idleTimeoutMillis, long absoluteTimeoutMillis) {
        this.clock = clock;
        this.idleTimeoutMillis = idleTimeoutMillis;
        this.absoluteTimeoutMillis = absoluteTimeoutMillis;
    }

    /** Returns the process-wide default instance used by servlets. */
    public static SessionStore getDefault() {
        return DEFAULT_INSTANCE;
    }

    /**
     * Creates a new server-side session for the given username and returns the
     * opaque session id that must be presented by the client to authenticate
     * subsequent requests.
     *
     * @throws IllegalArgumentException if username is null or blank
     */
    public String create(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("username must not be null or empty");
        }
        purgeExpired();
        String sessionId = generateSessionId();
        long now = clock.millis();
        sessions.put(sessionId, new SessionRecord(username, now, now));
        return sessionId;
    }

    /**
     * Validates a client-supplied session id.
     *
     * @return a {@link SessionHeader} describing the authenticated identity, or
     *         {@code null} if the session id is null/blank, unknown, revoked or
     *         expired. On success, the session's idle-expiry window slides
     *         forward (last access time is updated).
     */
    public SessionHeader validate(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            return null;
        }
        SessionRecord entry = sessions.get(sessionId);
        if (entry == null) {
            return null;
        }
        long now = clock.millis();
        if (entry.revoked || isExpired(entry, now)) {
            sessions.remove(sessionId);
            return null;
        }
        entry.lastAccess = now;
        return new SessionHeader(entry.username, sessionId);
    }

    /** Revokes (invalidates) a session id. Safe to call with an unknown/null id. */
    public void revoke(String sessionId) {
        if (sessionId == null) {
            return;
        }
        SessionRecord entry = sessions.get(sessionId);
        if (entry != null) {
            entry.revoked = true;
            sessions.remove(sessionId);
        }
    }

    /**
     * Rotates a session: the old session id is revoked and a brand new,
     * unguessable session id is issued for the same username. The new
     * session's creation time (and therefore its absolute expiry window)
     * starts fresh from now.
     *
     * @return the new session id, or {@code null} if the old session id was
     *         not a valid, live session.
     */
    public String rotate(String oldSessionId) {
        SessionHeader existing = validate(oldSessionId);
        if (existing == null) {
            return null;
        }
        revoke(oldSessionId);
        return create(existing.getUsername());
    }

    private boolean isExpired(SessionRecord session, long now) {
        if (now - session.lastAccess > idleTimeoutMillis) {
            return true;
        }
        return now - session.createdAt > absoluteTimeoutMillis;
    }

    private void purgeExpired() {
        long now = clock.millis();
        sessions.entrySet().removeIf(e -> e.getValue().revoked || isExpired(e.getValue(), now));
    }

    private String generateSessionId() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Package-visible for tests: current number of (not-yet-purged) entries. */
    int size() {
        return sessions.size();
    }

    private static final class SessionRecord {
        final String username;
        final long createdAt;
        volatile long lastAccess;
        volatile boolean revoked;

        SessionRecord(String username, long createdAt, long lastAccess) {
            this.username = username;
            this.createdAt = createdAt;
            this.lastAccess = lastAccess;
            this.revoked = false;
        }
    }
}
