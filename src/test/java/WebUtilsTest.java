import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;

import javax.net.SocketFactory;
import javax.servlet.http.HttpServletRequest;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class WebUtilsTest {

    /** Socket that records written bytes in memory instead of using the network. */
    private static final class RecordingSocket extends Socket {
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

    /** SocketFactory that never opens a real connection. */
    private static final class FakeSocketFactory extends SocketFactory {
        private final RecordingSocket socket = new RecordingSocket();
        private final boolean fail;
        private String host;
        private int port;

        FakeSocketFactory(boolean fail) {
            this.fail = fail;
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            this.host = host;
            this.port = port;
            if (fail) {
                throw new IOException("connection refused");
            }
            return socket;
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            return createSocket(host, port);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return createSocket(host.getHostAddress(), port);
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            return createSocket(address.getHostAddress(), port);
        }
    }

    @Test
    public void getSessionId_withValidRequest() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("validSessionId");
        FakeSocketFactory factory = new FakeSocketFactory(false);

        WebUtils.getSessionId(request, factory);

        assertEquals("10.40.1.1", factory.host);
        assertEquals(6667, factory.port);
        assertArrayEquals("validSessionId".getBytes(StandardCharsets.UTF_8), factory.socket.out.toByteArray());
        assertTrue(factory.socket.closed);
    }

    @Test
    public void getSessionId_whenConnectionFails() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("validSessionId");
        FakeSocketFactory factory = new FakeSocketFactory(true);

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> WebUtils.getSessionId(request, factory));
        assertInstanceOf(IOException.class, thrown.getCause());
    }

    @Test
    public void getSessionId_withNullSessionId() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn(null);

        // WebUtils.getSessionId(request);
    }

    @Test
    public void getSessionId_withIOException() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenThrow(new RuntimeException());

        assertThrows(RuntimeException.class, () -> WebUtils.getSessionId(request));
    }
}