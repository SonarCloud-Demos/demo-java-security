import demo.security.servlet.HomeServlet;
import org.junit.jupiter.api.Test;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HomeServletTest {

    private static final class ResponseState {
        final StringWriter body = new StringWriter();
        boolean failWriter;
        Integer errorCode;
        String contentType;
    }

    private static HttpServletRequest request(String name) {
        Map<String, String> params = new HashMap<>();
        params.put("name", name);
        return (HttpServletRequest) Proxy.newProxyInstance(
                HomeServletTest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getParameter".equals(method.getName())) {
                        return params.get((String) args[0]);
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static HttpServletResponse response(ResponseState state) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HomeServletTest.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getWriter":
                            if (state.failWriter) {
                                throw new IOException("writer unavailable");
                            }
                            return new PrintWriter(state.body);
                        case "setContentType":
                            state.contentType = (String) args[0];
                            return null;
                        case "sendError":
                            state.errorCode = (Integer) args[0];
                            return null;
                        default:
                            return defaultValue(method.getReturnType());
                    }
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == long.class) {
            return 0L;
        }
        return 0;
    }

    private static class TestableHomeServlet extends HomeServlet {
        void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
            doGet(req, resp);
        }

        void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
            doPost(req, resp);
        }
    }

    @Test
    void doGet_encodesUserInput() throws Exception {
        ResponseState state = new ResponseState();
        new TestableHomeServlet().get(request(" <script>alert(1)</script> "), response(state));

        String output = state.body.toString();
        assertEquals("text/html", state.contentType);
        assertTrue(output.startsWith("<h2>Hello "));
        assertTrue(output.contains("&lt;script&gt;"));
        assertFalse(output.contains("<script>"));
    }

    @Test
    void doGet_sendsServerErrorWhenWriterFails() throws Exception {
        ResponseState state = new ResponseState();
        state.failWriter = true;
        new TestableHomeServlet().get(request("bob"), response(state));

        assertEquals(Integer.valueOf(HttpServletResponse.SC_INTERNAL_SERVER_ERROR), state.errorCode);
    }

    @Test
    void doPost_delegatesToDoGet() throws Exception {
        ResponseState state = new ResponseState();
        new TestableHomeServlet().post(request("alice"), response(state));

        assertEquals("<h2>Hello alice</h2>", state.body.toString());
    }
}
