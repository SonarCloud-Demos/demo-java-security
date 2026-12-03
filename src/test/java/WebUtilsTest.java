import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import javax.servlet.http.HttpServletRequest;
import javax.net.SocketFactory;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

public class WebUtilsTest {

    private static SocketFactory capturingFactory(ByteArrayOutputStream written) {
        return new SocketFactory() {
            private Socket newSocket() {
                return new Socket() {
                    @Override
                    public OutputStream getOutputStream() {
                        return written;
                    }
                };
            }

            @Override
            public Socket createSocket(String host, int port) {
                return newSocket();
            }

            @Override
            public Socket createSocket(String host, int port, InetAddress localHost, int localPort) {
                return newSocket();
            }

            @Override
            public Socket createSocket(InetAddress host, int port) {
                return newSocket();
            }

            @Override
            public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) {
                return newSocket();
            }
        };
    }

    @Test
    public void getSessionId_withValidRequest() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("validSessionId");
        ByteArrayOutputStream written = new ByteArrayOutputStream();

        WebUtils.getSessionId(request, capturingFactory(written));

        assertEquals("validSessionId", new String(written.toByteArray(), StandardCharsets.UTF_8));
    }

    @Test
    public void getSessionId_withNullSessionId() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn(null);

        // WebUtils.getSessionId(request);
    }

    @Test
    public void getSessionId_withIOException() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenThrow(new RuntimeException());

        assertThrows(RuntimeException.class, () -> WebUtils.getSessionId(request));
    }
}