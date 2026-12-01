import demo.security.util.SessionHeader;
import demo.security.util.SessionStore;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class SessionStoreTest {

    /** Mutable clock so tests can simulate the passage of time without sleeping. */
    private static final class MutableClock extends Clock {
        private Instant instant;
        MutableClock(Instant instant) { this.instant = instant; }
        void advance(long millis) { this.instant = this.instant.plusMillis(millis); }
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
    }

    private SessionStore newStore(Clock clock, long idleMillis, long absoluteMillis) {
        try {
            Constructor<SessionStore> ctor = SessionStore.class.getDeclaredConstructor(Clock.class, long.class, long.class);
            ctor.setAccessible(true);
            return ctor.newInstance(clock, idleMillis, absoluteMillis);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void createThenValidate_returnsSameUsername() {
        SessionStore store = new SessionStore();
        String sessionId = store.create("alice");
        assertNotNull(sessionId);

        SessionHeader header = store.validate(sessionId);
        assertNotNull(header);
        assertEquals("alice", header.getUsername());
        assertEquals(sessionId, header.getSessionId());
    }

    @Test
    public void create_rejectsNullOrEmptyUsername() {
        SessionStore store = new SessionStore();
        try {
            store.create(null);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            store.create("   ");
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    @Test
    public void validate_rejectsUnknownOrNullOrBlankTokens() {
        SessionStore store = new SessionStore();
        assertNull(store.validate(null));
        assertNull(store.validate(""));
        assertNull(store.validate("   "));
        assertNull(store.validate("totally-made-up-token"));
    }

    @Test
    public void twoSessionsGetDifferentUnguessableIds() {
        SessionStore store = new SessionStore();
        String a = store.create("alice");
        String b = store.create("alice");
        assertNotEquals(a, b);
        assertTrue(a.length() >= 32);
    }

    @Test
    public void revoke_makesTokenInvalidImmediately() {
        SessionStore store = new SessionStore();
        String sessionId = store.create("bob");
        assertNotNull(store.validate(sessionId));

        store.revoke(sessionId);

        assertNull(store.validate(sessionId));
    }

    @Test
    public void revoke_isSafeForUnknownOrNullTokens() {
        SessionStore store = new SessionStore();
        store.revoke(null);
        store.revoke("does-not-exist");
        // no exception thrown => success
    }

    @Test
    public void rotate_invalidatesOldTokenAndIssuesWorkingNewOne() {
        SessionStore store = new SessionStore();
        String oldId = store.create("carol");

        String newId = store.rotate(oldId);

        assertNotNull(newId);
        assertNotEquals(oldId, newId);
        assertNull(store.validate(oldId));

        SessionHeader header = store.validate(newId);
        assertNotNull(header);
        assertEquals("carol", header.getUsername());
    }

    @Test
    public void rotate_ofUnknownTokenReturnsNull() {
        SessionStore store = new SessionStore();
        assertNull(store.rotate("never-existed"));
    }

    @Test
    public void validate_rejectsAfterIdleTimeout() {
        MutableClock clock = new MutableClock(Instant.parse("2024-01-01T00:00:00Z"));
        long idleMillis = 1000L;
        long absoluteMillis = 1_000_000L;
        SessionStore store = newStore(clock, idleMillis, absoluteMillis);

        String sessionId = store.create("dave");
        assertNotNull(store.validate(sessionId));

        clock.advance(idleMillis + 1);

        assertNull(store.validate(sessionId));
    }

    @Test
    public void validate_rejectsAfterAbsoluteTimeoutEvenIfActive() {
        MutableClock clock = new MutableClock(Instant.parse("2024-01-01T00:00:00Z"));
        long idleMillis = 10_000L;
        long absoluteMillis = 5_000L;
        SessionStore store = newStore(clock, idleMillis, absoluteMillis);

        String sessionId = store.create("erin");

        // Keep "using" the session (well within idle window) but let absolute
        // lifetime elapse.
        for (int i = 0; i < 6; i++) {
            clock.advance(1000L);
            if (i < 4) {
                // still within absolute window; keeps succeeding
                assertNotNull(store.validate(sessionId));
            }
        }

        assertNull(store.validate(sessionId));
    }

    @Test
    public void validate_slidesIdleExpiryForwardOnAccess() {
        MutableClock clock = new MutableClock(Instant.parse("2024-01-01T00:00:00Z"));
        long idleMillis = 1000L;
        long absoluteMillis = 1_000_000L;
        SessionStore store = newStore(clock, idleMillis, absoluteMillis);

        String sessionId = store.create("frank");

        // Access repeatedly, each time before the idle window expires.
        for (int i = 0; i < 5; i++) {
            clock.advance(idleMillis / 2);
            assertNotNull(store.validate(sessionId));
        }
    }
}
