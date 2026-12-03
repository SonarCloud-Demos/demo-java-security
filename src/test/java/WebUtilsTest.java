import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class WebUtilsTest {

    @Test
    public void getSessionId_withValidRequest() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpSession session = Mockito.mock(HttpSession.class);
        when(request.getSession(false)).thenReturn(session);

        assertDoesNotThrow(() -> WebUtils.getSessionId(request));

        verify(request).getSession(false);
        verify(request, never()).getSession();
        verify(request, never()).getRequestedSessionId();
    }

    @Test
    public void getSessionId_withNoSession() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(null);

        assertDoesNotThrow(() -> WebUtils.getSessionId(request));

        verify(request).getSession(false);
        verify(request, never()).getSession();
        verify(request, never()).getSession(true);
        verify(request, never()).getRequestedSessionId();
    }
}