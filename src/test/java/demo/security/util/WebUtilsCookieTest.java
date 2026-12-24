package demo.security.util;

import org.junit.Test;
import org.mockito.ArgumentCaptor;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletResponse;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Regression test: cookies issued through WebUtils.addCookie must be
 * HttpOnly and Secure so that reflected/stored XSS cannot be leveraged to
 * steal the cookie value via document.cookie, and the cookie is never sent
 * in cleartext over HTTP.
 */
public class WebUtilsCookieTest {

    @Test
    public void addCookie_setsHttpOnlyAndSecureFlags() {
        WebUtils webUtils = new WebUtils();
        HttpServletResponse response = mock(HttpServletResponse.class);

        webUtils.addCookie(response, "session", "abc123");

        ArgumentCaptor<Cookie> captor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(captor.capture());

        Cookie cookie = captor.getValue();
        assertEquals("session", cookie.getName());
        assertEquals("abc123", cookie.getValue());
        assertTrue("cookie must be HttpOnly to prevent script access", cookie.isHttpOnly());
        assertTrue("cookie must be Secure to require HTTPS", cookie.getSecure());
    }
}
