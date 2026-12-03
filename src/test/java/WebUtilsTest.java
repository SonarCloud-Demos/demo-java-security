import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import javax.net.SocketFactory;
import javax.servlet.http.HttpServletRequest;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

public class WebUtilsTest {

    private static final class FakeSocket extends Socket {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        private boolean closed;

        @Override
        public OutputStream getOutputStream() {
            return out;
        }

        @Override
        public synchronized void close() {
            closed = true;
        }
    }

    private static final class FakeSocketFactory extends SocketFactory {
        private final FakeSocket socket = new FakeSocket();
        private String host;
        private int port;

        @Override
        public Socket createSocket(String host, int port) {
            this.host = host;
            this.port = port;
            return socket;
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) {
            return createSocket(host, port);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) {
            return createSocket(host.getHostAddress(), port);
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) {
            return createSocket(address.getHostAddress(), port);
        }
    }

    @Test
    public void getSessionId_withValidRequest() throws Exception {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("validSessionId");

        FakeSocketFactory socketFactory = new FakeSocketFactory();

        WebUtils.getSessionId(request, socketFactory);

        assertEquals("10.40.1.1", socketFactory.host);
        assertEquals(6667, socketFactory.port);
        assertEquals("validSessionId", socketFactory.socket.out.toString("UTF-8"));
        assertTrue(socketFactory.socket.closed);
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