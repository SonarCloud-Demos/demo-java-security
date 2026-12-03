import demo.security.servlet.FileServlet;
import org.junit.jupiter.api.Test;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class FileServletTest {

    private static final class ResponseState {
        Integer status;
    }

    private static HttpServletRequest request(String data) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                FileServletTest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getParameter".equals(method.getName()) && "data".equals(args[0])) {
                        return data;
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static HttpServletResponse response(ResponseState state) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                FileServletTest.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("setStatus".equals(method.getName())) {
                        state.status = (Integer) args[0];
                        return null;
                    }
                    return defaultValue(method.getReturnType());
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

    private static class TestableFileServlet extends FileServlet {
        void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
            doPost(req, resp);
        }
    }

    @Test
    void doPost_deletesExistingFile() throws Exception {
        File file = Files.createTempFile("file-servlet", ".tmp").toFile();
        ResponseState state = new ResponseState();

        new TestableFileServlet().post(request(file.getAbsolutePath()), response(state));

        assertFalse(file.exists());
        assertNull(state.status);
    }

    @Test
    void doPost_setsServerErrorWhenDeleteFails() throws Exception {
        File missing = new File(System.getProperty("java.io.tmpdir"),
                "file-servlet-missing-" + System.nanoTime() + ".tmp");
        ResponseState state = new ResponseState();

        new TestableFileServlet().post(request(missing.getAbsolutePath()), response(state));

        assertEquals(Integer.valueOf(HttpServletResponse.SC_INTERNAL_SERVER_ERROR), state.status);
    }
}
