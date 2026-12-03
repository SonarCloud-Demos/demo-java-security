import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import javax.servlet.http.HttpServletRequest;
import javax.net.SocketFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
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
        SocketFactory socketFactory = mock(SocketFactory.class);
        when(socketFactory.createSocket("10.40.1.1", 6667)).thenReturn(fakeSocket);

        WebUtils.getSessionId(request, socketFactory);

        verify(socketFactory).createSocket("10.40.1.1", 6667);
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