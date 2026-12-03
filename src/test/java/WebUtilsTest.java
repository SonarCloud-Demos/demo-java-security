import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import javax.servlet.http.HttpServletRequest;
import javax.net.SocketFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class WebUtilsTest {

    @Test
    public void getSessionId_withValidRequest() throws IOException {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("validSessionId");

        final ByteArrayOutputStream written = new ByteArrayOutputStream();
        Socket fakeSocket = new Socket() {
            @Override
            public OutputStream getOutputStream() {
                return written;
            }

            @Override
            public synchronized void close() {
                // nothing to close: no real connection is opened
            }
        };
        final String[] requestedHost = new String[1];
        final int[] requestedPort = new int[1];
        // Hand-written factory: mocking the JDK class javax.net.SocketFactory requires
        // reflective access that JDK 17 module encapsulation forbids.
        SocketFactory socketFactory = new SocketFactory() {
            @Override
            public Socket createSocket(String host, int port) {
                requestedHost[0] = host;
                requestedPort[0] = port;
                return fakeSocket;
            }

            @Override
            public Socket createSocket(String host, int port, InetAddress localHost, int localPort) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Socket createSocket(InetAddress host, int port) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) {
                throw new UnsupportedOperationException();
            }
        };

        WebUtils.getSessionId(request, socketFactory);

        verify(request).getRequestedSessionId();
        assertEquals("10.40.1.1", requestedHost[0]);
        assertEquals(6667, requestedPort[0]);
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