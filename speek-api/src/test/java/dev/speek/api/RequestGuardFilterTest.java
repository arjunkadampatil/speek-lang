package dev.speek.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestGuardFilterTest {

    private static final SandboxProperties PROPS =
            new SandboxProperties(2000, 1000, 1000, 1000, 10, 100, 64, 1, 1, 2);

    private final MutableClock clock = new MutableClock();
    private final RequestGuardFilter filter = new RequestGuardFilter(PROPS, clock);

    private MockHttpServletResponse send(String ip, byte[] body) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/run");
        request.setRemoteAddr(ip);
        if (body != null) {
            request.setContent(body);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void limitsRequestsPerClientPerMinute() throws Exception {
        assertEquals(200, send("1.1.1.1", new byte[1]).getStatus());
        assertEquals(200, send("1.1.1.1", new byte[1]).getStatus());
        MockHttpServletResponse blocked = send("1.1.1.1", new byte[1]);
        assertEquals(429, blocked.getStatus());
        assertEquals("60", blocked.getHeader("Retry-After"));
        assertEquals(200, send("2.2.2.2", new byte[1]).getStatus());
        clock.advance(60_000);
        assertEquals(200, send("1.1.1.1", new byte[1]).getStatus());
    }

    @Test
    void rejectsLargeOrUnsizedBodies() throws Exception {
        assertEquals(413, send("3.3.3.3", new byte[65]).getStatus());
        assertEquals(411, send("3.3.3.3", null).getStatus());
    }

    @Test
    void usesTheFirstForwardedAddress() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");
        assertEquals("10.0.0.1", RequestGuardFilter.clientKey(request));
        request.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.2");
        assertEquals("203.0.113.9", RequestGuardFilter.clientKey(request));
    }

    @Test
    void ignoresOtherRoutes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertTrue(chain.getRequest() != null);
    }

    @Test
    void forgetsIdleClientsWhenTheTableIsFull() throws Exception {
        for (int i = 0; i < 10_002; i++) {
            send("10.1." + (i / 256) + "." + (i % 256), new byte[1]);
        }
        clock.advance(60_000);
        assertEquals(200, send("192.0.2.1", new byte[1]).getStatus());
    }

    private static final class MutableClock extends Clock {
        private long millis = 1_000_000;

        void advance(long delta) {
            millis += delta;
        }

        @Override
        public long millis() {
            return millis;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(millis);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
