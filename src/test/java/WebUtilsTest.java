import demo.security.util.WebUtils;
import org.junit.jupiter.api.Test;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class WebUtilsTest {

    @Test
    public void getSessionId_withExistingSession() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(false)).thenReturn(session);

        assertDoesNotThrow(() -> WebUtils.getSessionId(request));

        verify(request).getSession(false);
        verify(request, never()).getSession();
        verify(request, never()).getSession(true);
        verify(session, never()).getId();
    }

    @Test
    public void getSessionId_withoutSession_doesNotCreateOne() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(null);

        assertDoesNotThrow(() -> WebUtils.getSessionId(request));

        verify(request).getSession(false);
        verify(request, never()).getSession();
        verify(request, never()).getSession(true);
    }

    @Test
    public void getSessionId_propagatesRequestException() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenThrow(new IllegalStateException());

        assertThrows(IllegalStateException.class, () -> WebUtils.getSessionId(request));
    }
}