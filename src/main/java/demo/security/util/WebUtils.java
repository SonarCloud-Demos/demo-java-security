package demo.security.util;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class WebUtils {

    public void addCookie(HttpServletResponse response, String name, String value) {
        Cookie c = new Cookie(name, value);
        response.addCookie(c);
    }

    public static void getSessionId(HttpServletRequest request){
        // Only look up an existing server-side session; never create one here.
        // Raw session identifiers must never be transmitted to external hosts,
        // so the session (if any) is not read or forwarded anywhere.
        request.getSession(false);
    }
}
