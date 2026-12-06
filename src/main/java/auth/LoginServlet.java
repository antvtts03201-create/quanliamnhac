package auth;

import java.io.IOException;

import Dao.UserDAO;
import Model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    UserDAO dao = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req,
            HttpServletResponse resp)
            throws ServletException, IOException {

		HttpSession session = req.getSession(false);
		if (session != null) {
			Object successMessage = session.getAttribute("registerSuccess");
			if (successMessage != null) {
				req.setAttribute("message", successMessage);
				session.removeAttribute("registerSuccess");
			}
		}

        req.getRequestDispatcher("/user/login.jsp")
           .forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req,
            HttpServletResponse resp)
            throws ServletException, IOException {

        String username = req.getParameter("username");
        username = username == null ? null : username.trim();

        String password =
                req.getParameter("password");

        User user = (username == null || username.isEmpty())
                ? null : dao.findByUsername(username);

        boolean passwordMatches = false;
        if (user != null && password != null && user.getPassword() != null) {
            try {
                passwordMatches = BCrypt.checkpw(password, user.getPassword());
            } catch (IllegalArgumentException ignored) {
                // Tài khoản cũ có mật khẩu chưa được băm sẽ bị từ chối an toàn.
            }
        }

        if (passwordMatches) {

            HttpSession session = req.getSession();
            session.setAttribute("user", user);

            resp.sendRedirect(req.getContextPath() + "/home");

        } else {
            req.setAttribute("message", "Sai tài khoản hoặc mật khẩu!");
            req.getRequestDispatcher("/user/login.jsp").forward(req, resp);
        }
    }
    
    public class OnlineCounter {

        public static int onlineUsers = 0;
    }
}
