package demo.security.servlet;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;

import demo.security.util.WebUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HomeServletTest {

    @Test
    void writeResponse_escapesScriptPayload() throws IOException {
        HomeServlet servlet = new HomeServlet();
        HttpServletResponse response = mock(HttpServletResponse.class);
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        when(response.getWriter()).thenReturn(printWriter);

        servlet.writeResponse(response, "<script>alert('x')</script>");

        String body = stringWriter.toString();
        assertEquals("<h2>Hello &lt;script&gt;alert(&#x27;x&#x27;)&lt;/script&gt;</h2>", body);
        assertFalse(body.contains("<script"));
    }

    @Test
    void writeResponse_leavesNormalNameUnchanged() throws IOException {
        HomeServlet servlet = new HomeServlet();
        HttpServletResponse response = mock(HttpServletResponse.class);
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        when(response.getWriter()).thenReturn(printWriter);

        servlet.writeResponse(response, "Alice");

        String body = stringWriter.toString();
        assertEquals("<h2>Hello Alice</h2>", body);
    }

    @Test
    void doGet_withNullNameParameter_doesNotThrow() throws Exception {
        HomeServlet servlet = new HomeServlet();
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        when(request.getParameter("name")).thenReturn(null);
        when(response.getWriter()).thenReturn(printWriter);

        servlet.doGet(request, response);

        assertEquals("<h2>Hello </h2>", stringWriter.toString());
        verify(response).setContentType("text/html;charset=UTF-8");
    }

    @Test
    void addCookie_setsHttpOnlyAndSecure() {
        WebUtils webUtils = new WebUtils();
        HttpServletResponse response = mock(HttpServletResponse.class);
        ArgumentCaptor<Cookie> captor = ArgumentCaptor.forClass(Cookie.class);

        webUtils.addCookie(response, "session", "abc123");

        verify(response).addCookie(captor.capture());
        Cookie cookie = captor.getValue();
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.getSecure());
    }
}
