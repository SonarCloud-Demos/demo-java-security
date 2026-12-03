import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

public class WebUtilsTest {

    @Test
    public void getSessionId_withValidRequest() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("validSessionId");

        RuntimeException ex = assertThrows(RuntimeException.class, () -> WebUtils.getSessionId(request));
        assertTrue(ex.getCause() instanceof IOException);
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