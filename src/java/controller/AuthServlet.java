package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import model.Account;
import model.AccountDAO;
import util.Access;

@WebServlet({"/login", "/logout"})
public final class AuthServlet extends HttpServlet {
    private final AccountDAO accounts = new AccountDAO();

    private void goHome(HttpServletRequest request, HttpServletResponse response, Account account)
            throws IOException {
        String next = request.getParameter("next");
        String page = account.isAdmin() ? "/admin" : "/products";
        if (!account.isAdmin() && ("orders".equals(next) || "checkout".equals(next))) page = "/" + next;
        response.sendRedirect(request.getContextPath() + page);
    }

    private void form(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setAttribute("csrfToken", Access.csrf(request.getSession()));
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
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
        else form(request, response);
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
        String email = request.getParameter("email");
        String rawPassword = request.getParameter("password");
        String profile = request.getParameter("localProfile");
        Account account = null;
        try {
            if (profile != null) {
                if (!Access.localAccountsAllowed(request)) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
                if (!"customer".equals(profile) && !"admin".equals(profile)) {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                    return;
                }
                account = accounts.localProfile("admin".equals(profile));
            } else if (email != null && email.length() <= 254 && rawPassword != null
                    && !rawPassword.isEmpty() && rawPassword.length() <= 256) {
                char[] password = rawPassword.toCharArray();
                try {
                    account = accounts.authenticate(email.trim().toLowerCase(Locale.ROOT),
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
            request.changeSessionId();
            session.removeAttribute("csrfToken");
            session.setAttribute("account", account);
        }
        goHome(request, response, account);
    }
}
