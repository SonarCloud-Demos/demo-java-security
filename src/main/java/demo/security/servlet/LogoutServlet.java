package demo.security.servlet;

import demo.security.util.SessionStore;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Revokes (invalidates) the session identified by the Session-Auth header,
 * so that captured/forged tokens can no longer be used once a user logs out.
 */
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String sessionId = request.getHeader("Session-Auth");
        SessionStore.getDefault().revoke(sessionId);
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
