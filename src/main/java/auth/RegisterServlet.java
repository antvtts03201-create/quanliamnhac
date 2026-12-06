package auth;

import java.io.IOException;

import Dao.UserDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import Model.User;
import org.mindrot.jbcrypt.BCrypt;
import java.util.regex.Pattern;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	UserDAO dao = new UserDAO();
	private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{2,20}");
	private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
	private static final Pattern FULLNAME = Pattern.compile("[\\p{L}\\p{M} .'-]{1,100}");

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {

		req.getRequestDispatcher("/user/register.jsp")
		   .forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {

		req.setCharacterEncoding("UTF-8");

		String username = trim(req.getParameter("username"));
		String password = req.getParameter("password");
		String fullname = trim(req.getParameter("fullname"));
		String email = trim(req.getParameter("email"));

		if (username == null || !USERNAME.matcher(username).matches()) {
			reject(req, resp, "Tên đăng nhập phải dài 2–20 ký tự, chỉ gồm chữ không dấu, số và dấu gạch dưới.", username, fullname, email);
			return;
		}
		if (password == null || password.length() < 8 || password.length() > 255
				|| !password.matches(".*[A-Z].*")
				|| !password.matches(".*[a-z].*")
				|| !password.matches(".*[0-9].*")) {
			reject(req, resp, "Mật khẩu phải dài 8–255 ký tự và có chữ hoa, chữ thường cùng chữ số.", username, fullname, email);
			return;
		}
		if (fullname == null || !FULLNAME.matcher(fullname).matches()) {
			reject(req, resp, "Họ tên không được để trống, tối đa 100 ký tự và chỉ dùng ký tự tên thông thường.", username, fullname, email);
			return;
		}
		if (email == null || email.length() > 100 || !EMAIL.matcher(email).matches()) {
			reject(req, resp, "Email không hợp lệ (tối đa 100 ký tự).", username, fullname, email);
			return;
		}

		if (dao.exists(username)) {
			reject(req, resp, "Tên đăng nhập đã tồn tại!", username, fullname, email);
			return;
		}
		if (dao.findByEmail(email) != null) {
			reject(req, resp, "Email đã được sử dụng!", username, fullname, email);
			return;
		}

		User user = new User();
		
		String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());

		user.setUsername(username);
		user.setPassword(hashedPassword); 
		user.setFullname(fullname);
		user.setEmail(email);
		user.setRole("USER");

		try {
			dao.create(user);
		} catch (RuntimeException e) {
			// Chuyển lỗi unique do hai yêu cầu đồng thời thành thông báo hợp lệ thay vì HTTP 500.
			if (dao.exists(username)) {
				reject(req, resp, "Tên đăng nhập đã tồn tại!", username, fullname, email);
				return;
			}
			if (dao.findByEmail(email) != null) {
				reject(req, resp, "Email đã được sử dụng!", username, fullname, email);
				return;
			}
			throw e;
		}

		req.getSession(true).setAttribute("registerSuccess", "Đăng ký thành công! Hãy đăng nhập.");
		resp.sendRedirect(req.getContextPath() + "/login");
	}

	private static String trim(String value) {
		if (value == null) return null;
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private void reject(HttpServletRequest req, HttpServletResponse resp, String message,
			String username, String fullname, String email) throws ServletException, IOException {
		req.setAttribute("message", message);
		req.setAttribute("formUsername", username);
		req.setAttribute("formFullname", fullname);
		req.setAttribute("formEmail", email);
		req.getRequestDispatcher("/user/register.jsp").forward(req, resp);
	}
}
