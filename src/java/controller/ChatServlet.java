package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import model.Account;
import model.ChatDAO;
import model.BotDAO;
import model.ShopBot;
import util.Access;

@WebServlet({"/support", "/admin/chat"})
public final class ChatServlet extends HttpServlet {
    private final ChatDAO chats = new ChatDAO();
    private final BotDAO bot = new BotDAO();
    private final util.ChatRateLimit rateLimit = new util.ChatRateLimit();

    private boolean admin(HttpServletRequest req) { return "/admin/chat".equals(req.getServletPath()); }
    private String guest(HttpSession session) {
        synchronized (session) {
            String key = (String) session.getAttribute("supportGuest");
            if (key == null) { key = UUID.randomUUID().toString(); session.setAttribute("supportGuest", key); }
            return key;
        }
    }
    private long number(String raw, long fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        long value = Long.parseLong(raw);
        if (value < 1) throw new IllegalArgumentException();
        return value;
    }
    private Long conversation(HttpServletRequest req, Account user) throws SQLException {
        if (admin(req)) return number(req.getParameter("conversation"), 0);
        return chats.owned(user == null ? null : user.getId(), guest(req.getSession()));
    }
    @Override protected void service(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");
        Account user = Access.current(req);
        if (admin(req) ? user == null || !user.isAdmin() : user != null && user.isAdmin()) { error(res, 403, "Bạn chưa có quyền truy cập hội thoại này."); return; }
        try { super.service(req, res); }
        catch (IllegalArgumentException invalid) { error(res, 400, "Nội dung hoặc mã hội thoại không hợp lệ."); }
        catch (RuntimeException failure) { throw failure; }
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            String search = req.getParameter("q") == null ? "" : req.getParameter("q").strip();
            String unread = req.getParameter("unread");
            if(search.length()>100 || unread != null && !unread.equals("1")) throw new IllegalArgumentException();
            if (admin(req) && ("1".equals(req.getParameter("inbox")) || "1".equals(req.getParameter("summary")))) {
                res.setContentType("application/json;charset=UTF-8");
                StringBuilder json = new StringBuilder("{\"unread\":" + chats.inboxUnread());
                if ("1".equals(req.getParameter("inbox"))) {
                    long page = number(req.getParameter("page"), 1);
                    if (page > 1000000) throw new IllegalArgumentException();
                    List<ChatDAO.Conversation> inbox = chats.inbox((int)page, search, unread != null);
                    json.append(",\"more\":").append(inbox.size() > 20).append(",\"items\":[");
                    for (int i = 0; i < Math.min(20, inbox.size()); i++) {
                        ChatDAO.Conversation item = inbox.get(i);
                        if (i > 0) json.append(',');
                        json.append("{\"id\":").append(item.id()).append(",\"name\":").append(quote(item.name()))
                                .append(",\"preview\":").append(quote(item.preview() == null ? "" : item.preview()))
                                .append(",\"time\":").append(quote(item.time())).append(",\"unread\":").append(item.unread()).append('}');
                    }
                    json.append(']');
                }
                res.getWriter().write(json.append('}').toString());
                return;
            }
            if (admin(req) && !"json".equals(req.getParameter("format"))) {
                long requestedPage = number(req.getParameter("page"), 1);
                if (requestedPage > 1000000) throw new IllegalArgumentException();
                int page = (int) requestedPage;
                List<ChatDAO.Conversation> inbox = chats.inbox(page, search, unread != null);
                req.setAttribute("chatMore", inbox.size() > 20);
                req.setAttribute("chatInbox", inbox.subList(0, Math.min(20, inbox.size())));
                req.setAttribute("chatPage", page);
                if ("1".equals(req.getParameter("insights"))) req.setAttribute("botInsights", new model.BotInsights().report());
                req.getRequestDispatcher("/WEB-INF/views/support-inbox.jsp").forward(req, res);
                return;
            }
            Long id = conversation(req, Access.current(req));
            if ("1".equals(req.getParameter("summary"))) {
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"unread\":" + (id == null ? 0 : chats.unread(id, admin(req))) + "}");
                return;
            }
            ChatDAO.History history = id == null ? new ChatDAO.History(0, List.of(), 0, false)
                    : chats.history(id, admin(req), number(req.getParameter("before"), 0));
            if (history == null) { error(res, 404, "Không tìm thấy hội thoại."); return; }
            res.setContentType("application/json;charset=UTF-8");
            StringBuilder json = new StringBuilder("{\"conversation\":" + history.conversation() + ",\"unread\":" + history.unread() + ",\"more\":" + history.more());
            if (ShopBot.enabled()) json.append(",\"botEnabled\":").append(id == null || bot.automatic(id));
            json.append(",\"messages\":[");
            boolean comma = false;
            for (ChatDAO.Message message : history.messages()) {
                if (comma) json.append(',');
                comma = true;
                json.append("{\"id\":").append(message.id()).append(",\"role\":").append(quote(message.role()))
                        .append(",\"body\":").append(quote(message.body())).append(",\"time\":").append(quote(message.time())).append('}');
            }
            json.append("],\"products\":[");
            boolean productComma=false;
            for(model.Product product:bot.cards(history.messages())) {
                if(productComma) json.append(','); productComma=true;
                json.append("{\"id\":").append(product.getId()).append(",\"name\":").append(quote(product.getName()))
                    .append(",\"image\":").append(quote(req.getContextPath()+"/"+util.Web.image(product.getImageUrl())))
                    .append(",\"price\":").append(product.getPrice()).append(",\"stock\":")
                    .append(quote(product.getStock()==0 ? "Hết hàng" : product.getStock()<10 ? "Sắp hết hàng" : "Còn hàng")).append('}');
            }
            res.getWriter().write(json.append("]}").toString());
        } catch (SQLException failure) { error(res, 503, "Chưa tải được tin nhắn. Vui lòng thử lại."); }
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (!Access.validCsrf(req)) { error(res, 403, "Phiên đã thay đổi. Vui lòng tải lại trang."); return; }
        if (!admin(req) && ("send".equals(req.getParameter("action")) || "mode".equals(req.getParameter("action")))
                && !rateLimit.allow(req.getSession().getId(), req.getRemoteAddr())) {
            res.setHeader("Retry-After", "60");
            error(res, 429, "Bạn đã gửi nhiều tin trong thời gian ngắn. Vui lòng chờ tối đa một phút rồi thử lại; nội dung vẫn được giữ."); return;
        }
        try {
            Account user = Access.current(req);
            Long id = conversation(req, user);
            if ("read".equals(req.getParameter("action"))) {
                if (id != null) chats.read(id, admin(req), number(req.getParameter("through"), 0));
            } else if ("send".equals(req.getParameter("action"))) {
                String body = req.getParameter("body");
                String key = req.getParameter("requestKey");
                if (body == null || body.isBlank() || body.length() > 2000 || key == null
                        || !key.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) throw new IllegalArgumentException();
                HttpSession session = req.getSession();
                synchronized (session) {
                    Long last = (Long) session.getAttribute("supportLastSend");
                    if (last != null && System.currentTimeMillis() - last < 500) { error(res, 429, "Bạn gửi quá nhanh. Vui lòng thử lại sau một giây."); return; }
                    id = chats.send(id, user == null ? null : user.getId(), guest(session), admin(req), key, body.strip());
                    session.setAttribute("supportLastSend", System.currentTimeMillis());
                }
                // Slow network call stays outside the session lock and JDBC transaction.
                if (!admin(req) && ShopBot.enabled()) {
                    try { bot.respond(id,key); }
                    catch (SQLException failure) { getServletContext().log("Shop bot database unavailable"); }
                }
            } else if ("mode".equals(req.getParameter("action")) && !admin(req) && ShopBot.enabled()) {
                String mode=req.getParameter("mode");
                if (!"human".equals(mode) && !"auto".equals(mode)) throw new IllegalArgumentException();
                HttpSession session=req.getSession();
                synchronized (session) {
                    Long last=(Long)session.getAttribute("supportLastSend");
                    if (last!=null && System.currentTimeMillis()-last<500) { error(res,429,"Vui lòng thử lại sau một giây."); return; }
                    if (id==null) id=chats.send(null,user==null ? null : user.getId(),guest(session),false,UUID.randomUUID().toString(),"Yêu cầu gặp nhân viên.");
                    bot.mode(id,"auto".equals(mode));
                    session.setAttribute("supportLastSend",System.currentTimeMillis());
                }
            } else throw new IllegalArgumentException();
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"ok\":true}");
        } catch (SQLException failure) { error(res, 503, "Chưa gửi được tin nhắn. Nội dung được giữ để bạn thử lại."); }
    }
    private void error(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status); res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"error\":" + quote(message) + "}");
    }
    private String quote(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (char ch : text.toCharArray()) {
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
