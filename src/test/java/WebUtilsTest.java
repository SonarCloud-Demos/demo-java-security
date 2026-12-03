import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class WebUtilsTest {

    /** Socket factory that never touches the network. */
    private static final class FakeSocketFactory extends SocketFactory {
        private final Socket socket;
        private final IOException failure;
        private String requestedHost;
        private int requestedPort;

        FakeSocketFactory(Socket socket, IOException failure) {
            this.socket = socket;
            this.failure = failure;
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            requestedHost = host;
            requestedPort = port;
            if (failure != null) {
                throw failure;
            }
            return socket;
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            throw new UnsupportedOperationException();
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            throw new UnsupportedOperationException();
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            throw new UnsupportedOperationException();
        }
    }

    /** Unconnected socket that records writes and close calls in memory. */
    private static final class FakeSocket extends Socket {
        private final ByteArrayOutputStream output = new ByteArrayOutputStream();
        private boolean closed;

        @Override
        public OutputStream getOutputStream() {
            return output;
        }

        @Override
        public synchronized void close() throws IOException {
            closed = true;
            super.close();
        }
    }

    @Test
    public void getSessionId_withValidRequest() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("validSessionId");
        IOException connectFailure = new IOException("connection refused");
        FakeSocketFactory socketFactory = new FakeSocketFactory(null, connectFailure);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> WebUtils.getSessionId(request, socketFactory));
        assertSame(connectFailure, thrown.getCause());
    }

    @Test
    public void getSessionId_withValidRequest_writesSessionIdAndClosesSocket() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("validSessionId");
        FakeSocket socket = new FakeSocket();
        FakeSocketFactory socketFactory = new FakeSocketFactory(socket, null);

        WebUtils.getSessionId(request, socketFactory);

        assertEquals("10.40.1.1", socketFactory.requestedHost);
        assertEquals(6667, socketFactory.requestedPort);
        assertArrayEquals("validSessionId".getBytes(StandardCharsets.UTF_8), socket.output.toByteArray());
        assertTrue(socket.closed);
    }

    @Test
    public void getSessionId_withNullSessionId() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn(null);

        WebUtils.getSessionId(request);
        Mockito.verify(request).getRequestedSessionId();
    }

    @Test
    public void getSessionId_withIOException() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenThrow(new RuntimeException());

        assertThrows(RuntimeException.class, () -> WebUtils.getSessionId(request));
    }
}