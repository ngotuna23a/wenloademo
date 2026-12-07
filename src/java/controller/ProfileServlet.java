package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import model.Account;
import model.AccountDAO;
import model.Order;
import model.ProfileDAO;
import model.ProfileDAO.Profile;
import util.Access;

@WebServlet("/profile")
public final class ProfileServlet extends HttpServlet {
    private final ProfileDAO profiles = new ProfileDAO();
    private final AccountDAO accounts = new AccountDAO();

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Account account = Access.current(req);
        if (account == null || account.isAdmin()) { res.sendError(403); return; }
        try { show(req, res, account); }
        catch (SQLException unavailable) { res.sendError(503); }
    }

    private void show(HttpServletRequest req, HttpServletResponse res, Account account)
            throws SQLException, IOException, ServletException {
        if (req.getAttribute("profile") == null) req.setAttribute("profile", profiles.find(account.getId()));
        if (req.getAttribute("profile") == null) { res.sendError(404); return; }
        HttpSession session = req.getSession();
        req.setAttribute("savedProfile", session.getAttribute("savedProfile"));
        session.removeAttribute("savedProfile");
        req.getRequestDispatcher("/WEB-INF/views/profile.jsp").forward(req, res);
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        Account account = Access.current(req);
        if (account == null || account.isAdmin() || !Access.validCsrf(req)) { res.sendError(403); return; }
        HttpSession session = req.getSession();
        try {
            try {
                String action = req.getParameter("action");
                if ("profile".equals(action)) {
                    Profile profile = new Profile(field(req,"displayName"),field(req,"recipient"),field(req,"phone"),field(req,"address"));
                    req.setAttribute("profile", profile);
                    if (profile.displayName().isEmpty() || profile.displayName().length() > 100)
                        throw new IllegalArgumentException("Họ tên cần từ 1 đến 100 ký tự.");
                    if (!profile.recipient().isEmpty() || !profile.phone().isEmpty() || !profile.address().isEmpty()) {
                        Order.Delivery delivery = new Order.Delivery(profile.recipient(), profile.phone(), profile.address());
                        profile = new Profile(profile.displayName(), delivery.recipient(), delivery.phone(), delivery.address());
                    }
                    profiles.save(account.getId(), profile);
                    session.setAttribute("account", new Account(account.getId(), profile.displayName(), false, account.isLocalOnly()));
                    session.setAttribute("savedProfile", "Đã lưu hồ sơ.");
                } else if ("password".equals(action)) {
                    changePassword(req, account);
                    req.changeSessionId();
                    session.removeAttribute("csrfToken");
                    session.setAttribute("savedProfile", "Đã đổi mật khẩu.");
                } else { res.sendError(400); return; }
            } catch (IllegalArgumentException invalid) {
                req.setAttribute("profileError", invalid.getMessage());
                res.setStatus(400);
                show(req, res, account);
                return;
            }
            res.sendRedirect(req.getContextPath() + "/profile");
        } catch (SQLException unavailable) { res.sendError(503); }
    }

    private void changePassword(HttpServletRequest req, Account account) throws SQLException {
        String current = req.getParameter("currentPassword");
        String next = req.getParameter("newPassword");
        if (current == null || current.isEmpty() || current.length() > 256)
            throw new IllegalArgumentException("Nhập mật khẩu hiện tại.");
        if (next == null || next.length() < 8 || next.length() > 256 || !next.equals(req.getParameter("confirmPassword")))
            throw new IllegalArgumentException("Mật khẩu mới cần 8–256 ký tự và hai lần nhập phải trùng khớp.");
        if (next.equals(current)) throw new IllegalArgumentException("Chọn mật khẩu mới khác mật khẩu hiện tại.");
        char[] previous = current.toCharArray(), replacement = next.toCharArray();
        try {
            if (!accounts.changePassword(account.getId(), previous, replacement))
                throw new IllegalArgumentException("Mật khẩu hiện tại chưa đúng.");
        } finally {
            Arrays.fill(previous,'\0');
            Arrays.fill(replacement,'\0');
        }
    }

    private String field(HttpServletRequest req, String key) {
        String value = req.getParameter(key);
        return value == null ? "" : value.strip();
    }
}
