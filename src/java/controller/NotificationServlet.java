package controller;

import java.io.IOException;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.Account;
import model.NotificationDAO;
import util.Access;

@WebServlet({"/notifications", "/admin/notifications"})
public final class NotificationServlet extends HttpServlet {
    private final NotificationDAO notifications = new NotificationDAO();

    @Override protected void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setContentType("application/json;charset=UTF-8");
        Account user = Access.current(request);
        if (user == null || user.isAdmin() != request.getServletPath().startsWith("/admin/")) {
            error(response, user == null ? 401 : 403, "Vui lòng đăng nhập tài khoản phù hợp."); return;
        }
        super.service(request, response);
    }

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Account user = Access.current(request);
            long before = request.getParameter("before") == null ? 0 : Long.parseLong(request.getParameter("before"));
            if (before < 0) throw new IllegalArgumentException();
            NotificationDAO.Feed feed = user.isAdmin() ? notifications.managerFeed(user.getId(), before) : notifications.feed(user.getId(), before);
            StringBuilder json = new StringBuilder("{\"unread\":" + feed.unread() + ",\"items\":[");
            boolean comma = false;
            for (NotificationDAO.Item item : feed.items()) {
                if (comma) json.append(',');
                comma = true;
                json.append("{\"id\":").append(item.id()).append(",\"orderId\":").append(item.orderId())
                        .append(",\"title\":").append(quote(item.title())).append(",\"body\":").append(quote(item.body()))
                        .append(",\"time\":").append(quote(item.time())).append(",\"unread\":").append(item.unread()).append('}');
            }
            response.getWriter().write(json.append("]}").toString());
        } catch (IllegalArgumentException invalid) { error(response, 400, "Mốc thông báo không hợp lệ."); }
        catch (SQLException failure) { error(response, 503, "Chưa tải được thông báo. Vui lòng thử lại."); }
    }

    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!Access.validCsrf(request)) { error(response, 403, "Phiên đã thay đổi. Vui lòng tải lại trang."); return; }
        try {
            String action = request.getParameter("action");
            if (!"read".equals(action) && !"readAll".equals(action)) throw new IllegalArgumentException();
            long id = Long.parseLong(request.getParameter("id"));
            if (id <= 0) throw new IllegalArgumentException();
            Account user = Access.current(request);
            if (user.isAdmin()) notifications.managerRead(user.getId(), id, "readAll".equals(action));
            else notifications.read(user.getId(), id, "readAll".equals(action));
            response.getWriter().write("{\"ok\":true}");
        } catch (IllegalArgumentException invalid) { error(response, 400, "Thông báo không hợp lệ."); }
        catch (SQLException failure) { error(response, 503, "Chưa lưu được trạng thái đã đọc."); }
    }

    private void error(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status); response.getWriter().write("{\"error\":" + quote(message) + "}");
    }
    private String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (char ch : value.toCharArray()) {
            switch (ch) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default: if (ch < 32) out.append(String.format("\\u%04x", (int)ch)); else out.append(ch);
            }
        }
        return out.append('"').toString();
    }
}
