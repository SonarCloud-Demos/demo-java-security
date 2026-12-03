package demo.security.servlet;

import demo.security.util.Utils;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

@WebServlet("/files")
public class FileServlet extends HttpServlet {

    private static final String BASE_DIR_PARAM = "baseDir";
    private static final String DEFAULT_BASE_DIR = "/var/app/uploads";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (request.getUserPrincipal() == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String data = request.getParameter("data");
        if (data == null || data.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        Path base = getBaseDirectory();
        Path target;
        try {
            target = base.resolve(data).normalize();
        } catch (InvalidPathException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        if (!target.startsWith(base) || target.equals(base)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        try {
            Utils.deleteFile(target.toString());
        } catch (IOException e) {
            log("File deletion failed", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private Path getBaseDirectory() {
        String configured = getServletConfig() == null ? null : getInitParameter(BASE_DIR_PARAM);
        String baseDir = (configured == null || configured.trim().isEmpty()) ? DEFAULT_BASE_DIR : configured;
        return Paths.get(baseDir).toAbsolutePath().normalize();
    }
}
