package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import model.Account;
import model.AccountDAO;
import model.CartDAO;
import model.Product;
import util.Access;

@WebServlet({"/login", "/logout", "/register"})
public final class AuthServlet extends HttpServlet {
    private static final String EMAIL_ATOM = "[a-z0-9!#$%&'*+/=?^_`{|}~-]+";
    private static final String DOMAIN_LABEL = "[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?";
    private static final Pattern EMAIL = Pattern.compile(EMAIL_ATOM + "(?:\\." + EMAIL_ATOM + ")*@"
            + DOMAIN_LABEL + "(?:\\." + DOMAIN_LABEL + ")+");
    private final AccountDAO accounts = new AccountDAO();

    private void goHome(HttpServletRequest request, HttpServletResponse response, Account account)
            throws IOException {
        String next = request.getParameter("next");
        String page = account.isAdmin() ? "/admin" : "/products";
        if (!account.isAdmin() && customerPage(next)) page = "/" + next;
        response.sendRedirect(request.getContextPath() + page);
    }

    private void form(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setAttribute("csrfToken", Access.csrf(request.getSession()));
        boolean registering = "/register".equals(request.getServletPath());
        request.getRequestDispatcher(registering ? "/WEB-INF/views/register.jsp" : "/WEB-INF/views/login.jsp")
                .forward(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        if ("/logout".equals(request.getServletPath())) {
            response.setHeader("Allow", "POST");
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        Account current = Access.current(request);
        if (current != null) goHome(request, response, current);
        else {
            HttpSession session = request.getSession(false);
            if (session != null && "/login".equals(request.getServletPath())) {
                request.setAttribute("registered", session.getAttribute("registered"));
                session.removeAttribute("registered");
            }
            form(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        request.setCharacterEncoding("UTF-8");
        if (!Access.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        HttpSession session = request.getSession(false);
        if ("/logout".equals(request.getServletPath())) {
            session.invalidate();
            response.sendRedirect(request.getContextPath() + "/products");
            return;
        }
        Account current = Access.current(request);
        if (current != null) {
            goHome(request, response, current);
            return;
        }
        if ("/register".equals(request.getServletPath())) {
            register(request, response);
            return;
        }
        String identifier = request.getParameter("username");
        if (identifier == null) identifier = request.getParameter("email");
        String rawPassword = request.getParameter("password");
        Account account = null;
        try {
            if (identifier != null && identifier.length() <= 254 && rawPassword != null
                    && !rawPassword.isEmpty() && rawPassword.length() <= 256) {
                char[] password = rawPassword.toCharArray();
                try {
                    account = accounts.authenticate(identifier.trim().toLowerCase(Locale.ROOT),
                            password, Access.localAccountsAllowed(request));
                } finally { Arrays.fill(password, '\0'); }
            }
        } catch (SQLException unavailable) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        if (account == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            request.setAttribute("loginError", Boolean.TRUE);
            form(request, response);
            return;
        }
        synchronized (session) {
            Account connected = Access.current(request);
            if (connected != null) { goHome(request, response, connected); return; }
            if (!account.isAdmin()) {
                @SuppressWarnings("unchecked")
                List<Product> guest = (List<Product>) session.getAttribute("cart");
                String key = (String) session.getAttribute("cartMergeKey");
                if (key == null) {
                    key = UUID.randomUUID().toString();
                    session.setAttribute("cartMergeKey", key);
                }
                try {
                    session.setAttribute("cart", new CartDAO().merge(account.getId(), guest == null ? List.of() : guest, key));
                    session.removeAttribute("cartMergeKey");
                } catch (SQLException failure) {
                    response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                    return;
                }
            }
            request.changeSessionId();
            session.removeAttribute("csrfToken");
            session.setAttribute("account", account);
        }
        goHome(request, response, account);
    }

    private void register(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String username = input(request, "username");
        String name = input(request, "displayName");
        String email = input(request, "email").toLowerCase(Locale.ROOT);
        String raw = request.getParameter("password");
        String problem;
        int status = HttpServletResponse.SC_BAD_REQUEST;
        if (!username.matches("[a-z0-9_]{3,32}")) {
            problem = "Tên đăng nhập cần 3–32 ký tự gồm chữ thường, số hoặc dấu gạch dưới.";
        } else if (name.isBlank() || name.length() > 100) {
            problem = "Họ tên cần có từ 1 đến 100 ký tự.";
        } else if (email.length() > 254 || email.indexOf('@') > 64 || !EMAIL.matcher(email).matches()) {
            problem = "Vui lòng nhập địa chỉ email hợp lệ.";
        } else if (raw == null || raw.length() < 8 || raw.length() > 256) {
            problem = "Mật khẩu cần có từ 8 đến 256 ký tự.";
        } else if (!raw.equals(request.getParameter("confirmPassword"))) {
            problem = "Hai lần nhập mật khẩu chưa khớp.";
        } else {
            char[] password = raw.toCharArray();
            try {
                if (accounts.register(username, name, email, password)) {
                    request.getSession().setAttribute("registered", Boolean.TRUE);
                    String next = request.getParameter("next");
                    String suffix = customerPage(next) ? "?next=" + next : "";
                    response.sendRedirect(request.getContextPath() + "/login" + suffix);
                    return;
                }
            } catch (SQLException unavailable) {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                return;
            } finally { Arrays.fill(password, '\0'); }
            status = HttpServletResponse.SC_CONFLICT;
            problem = "Tên đăng nhập hoặc email đã được sử dụng.";
        }
        response.setStatus(status);
        request.setAttribute("registerError", problem);
        form(request, response);
    }

    private static boolean customerPage(String next) {
        return "checkout".equals(next) || "orders".equals(next) || "profile".equals(next);
    }

    private String input(HttpServletRequest request, String key) {
        String value = request.getParameter(key);
        return value == null ? "" : value.strip();
    }
}
