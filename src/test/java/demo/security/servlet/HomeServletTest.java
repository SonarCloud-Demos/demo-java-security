package demo.security.servlet;

import org.junit.Test;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regression tests for the reflected-XSS fix in HomeServlet: user supplied
 * "name" values must be HTML-encoded before being written into the
 * response body, for both GET and POST (which delegates to GET).
 */
public class HomeServletTest {

    private StringWriter stringWriter;
    private PrintWriter printWriter;
    private HttpServletResponse response;
    private HttpServletRequest request;
    private HomeServlet servlet;

    private void setUp(String name) throws IOException {
        servlet = new HomeServlet();
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        stringWriter = new StringWriter();
        printWriter = new PrintWriter(stringWriter);
        when(request.getParameter("name")).thenReturn(name);
        when(response.getWriter()).thenReturn(printWriter);
    }

    @Test
    public void doGet_encodesMaliciousName() throws ServletException, IOException {
        String malicious = "<script>alert(document.cookie)</script>\"'&";
        setUp(malicious);

        servlet.doGet(request, response);
        printWriter.flush();
        String body = stringWriter.toString();

        assertFalse("response must not contain raw <script> tag", body.contains("<script>"));
        assertFalse("response must not contain a raw double quote", body.contains("\""));
        assertFalse("response must not contain a raw apostrophe", body.contains("'"));
        assertTrue("response must contain HTML-encoded payload",
                body.contains("&lt;script&gt;alert(document.cookie)&lt;/script&gt;&quot;&#x27;&amp;"));

        verify(response).setContentType("text/html;charset=UTF-8");
        verify(response).setCharacterEncoding("UTF-8");
    }

    @Test
    public void doGet_rendersBenignNameUnchanged() throws ServletException, IOException {
        setUp("Alice");

        servlet.doGet(request, response);
        printWriter.flush();
        String body = stringWriter.toString();

        assertEquals("<h2>Hello Alice</h2>", body);
    }

    @Test
    public void doPost_delegatesToDoGetAndEncodesMaliciousName() throws ServletException, IOException {
        String malicious = "<img src=x onerror=alert(1)>";
        setUp(malicious);

        servlet.doPost(request, response);
        printWriter.flush();
        String body = stringWriter.toString();

        assertFalse("response must not contain raw <img tag", body.contains("<img"));
        assertTrue(body.contains("&lt;img src=x onerror=alert(1)&gt;"));
    }

    @Test
    public void doPost_rendersBenignNameUnchanged() throws ServletException, IOException {
        setUp("Bob");

        servlet.doPost(request, response);
        printWriter.flush();
        String body = stringWriter.toString();

        assertEquals("<h2>Hello Bob</h2>", body);
    }
}
