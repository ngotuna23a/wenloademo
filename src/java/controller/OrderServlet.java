package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import model.*;
import util.Access;

@WebServlet({"/checkout", "/orders", "/admin/orders"})
public final class OrderServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(OrderServlet.class.getName());
    private final OrderDAO orders = new OrderDAO();

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-store");
        Account user = Access.current(req);
        if (user == null || user.isAdmin() != "/admin/orders".equals(req.getServletPath())) {
            res.sendError(403);
            return;
        }
        super.service(req, res);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if ("/checkout".equals(req.getServletPath())) {
            showCheckout(req, res);
            return;
        }
        try {
            Account user = Access.current(req);
            Long id = orderId(req.getParameter("id"));
            List<Order> list = orders.read(user.isAdmin() ? null : user.getId(), id);
            if (id != null && list.isEmpty()) {
                if (user.isAdmin()) {
                    res.setStatus(404);
                    req.setAttribute("orderError", "Không tìm thấy đơn TS-" + id + ". Vui lòng kiểm tra lại mã đơn.");
                    req.setAttribute("orders", list);
                    req.getRequestDispatcher("/WEB-INF/views/orders.jsp").forward(req, res);
                } else res.sendError(404);
                return;
            }
            req.setAttribute("orders", list);
            if (id != null) req.setAttribute("order", list.get(0));
            req.getRequestDispatcher("/WEB-INF/views/orders.jsp").forward(req, res);
        } catch (IllegalArgumentException invalid) {
            res.sendError(400, "Mã đơn không hợp lệ.");
        } catch (SQLException failure) {
            unavailable(res, failure);
        }
    }

    private Long orderId(String value) {
        if (value == null || value.isBlank()) return null;
        String number = value.strip().toUpperCase(Locale.ROOT);
        if (number.startsWith("TS-")) number = number.substring(3);
        long id = Long.parseLong(number);
        if (id <= 0) throw new IllegalArgumentException();
        return id;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        if (!Access.validCsrf(req)) { res.sendError(403); return; }
        try {
            switch (req.getServletPath()) {
                case "/checkout":
                    confirm(req, res);
                    break;
                case "/admin/orders":
                    Long id = orderId(req.getParameter("id"));
                    if (id == null || req.getParameter("status") == null) throw new IllegalArgumentException();
                    orders.transition(id, Order.Status.valueOf(req.getParameter("status")));
                    res.sendRedirect(req.getContextPath() + "/admin/orders?id=" + id);
                    break;
                default:
                    res.setHeader("Allow", "GET");
                    res.sendError(405);
            }
        } catch (OrderDAO.Conflict conflict) {
            if ("/checkout".equals(req.getServletPath())) {
                req.setAttribute("orderError", conflict.getMessage());
                res.setStatus(409);
                showCheckout(req, res);
            } else {
                req.setAttribute("orderError", conflict.getMessage());
                res.setStatus(409);
                doGet(req, res);
            }
        } catch (IllegalArgumentException invalid) {
            res.sendError(400, "Thao tác không hợp lệ.");
        } catch (SQLException failure) {
            unavailable(res, failure);
        }
    }

    private void showCheckout(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Order.Draft draft = (Order.Draft) req.getSession().getAttribute("orderDraft");
        if (draft == null) {
            res.sendRedirect(req.getContextPath() + "/products?action=cart");
            return;
        }
        req.setAttribute("draft", draft);
        req.getRequestDispatcher("/WEB-INF/views/checkout.jsp").forward(req, res);
    }

    @SuppressWarnings("unchecked")
    private void confirm(HttpServletRequest req, HttpServletResponse res)
            throws IOException, ServletException, SQLException, OrderDAO.Conflict {
        HttpSession session = req.getSession();
        int customer = Access.current(req).getId();
        String key = req.getParameter("requestKey");
        if (key == null || key.length() != 36) throw new IllegalArgumentException();
        synchronized (session) {
            Order.Draft draft = (Order.Draft) session.getAttribute("orderDraft");
            long id;
            if (draft == null || !draft.key().equals(key)) {
                Long existing = orders.findByKey(customer, key);
                if (existing == null) {
                    res.sendError(409, "Giỏ hàng đã thay đổi. Vui lòng kiểm tra lại trước khi đặt hàng.");
                    return;
                }
                id = existing;
            } else {
                Order.Delivery delivery;
                try {
                    delivery = new Order.Delivery(req.getParameter("recipient"), req.getParameter("phone"), req.getParameter("address"));
                } catch (IllegalArgumentException invalid) {
                    req.setAttribute("orderError", invalid.getMessage());
                    res.setStatus(400);
                    showCheckout(req, res);
                    return;
                }
                id = orders.place(customer, draft, delivery);
                Set<Integer> selected = draft.lines().stream().map(Order.Line::id).collect(Collectors.toSet());
                List<Product> cart = (List<Product>) session.getAttribute("cart");
                if (cart != null) cart.removeIf(p -> selected.contains(p.getId()));
                session.removeAttribute("orderDraft");
            }
            res.sendRedirect(req.getContextPath() + "/orders?id=" + id);
        }
    }

    private void unavailable(HttpServletResponse res, SQLException failure) throws IOException {
        LOG.warning("Order database operation failed, vendor code " + failure.getErrorCode());
        res.sendError(503, "Chưa thể xử lý đơn hàng. Vui lòng thử lại.");
    }
}
