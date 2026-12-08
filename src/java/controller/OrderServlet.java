package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
    private final CartDAO carts = new CartDAO();
    private final ProfileDAO profiles = new ProfileDAO();
    private final PaymentSettings payments = new PaymentSettings();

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
            req.setAttribute("dateMin", Order.MIN_FILTER_DATE);
            req.setAttribute("dateMax", Order.today());
            Long id;
            try { id = orderId(req.getParameter("id")); }
            catch (IllegalArgumentException invalid) {
                if (!user.isAdmin()) throw invalid;
                req.setAttribute("orders", java.util.List.of());
                req.setAttribute("orderError", "Nhập mã đơn dạng TS-125 hoặc 125.");
                req.setAttribute("work", "");
                res.setStatus(400);
                req.getRequestDispatcher("/WEB-INF/views/orders.jsp").forward(req, res);
                return;
            }
            Integer customer = user.isAdmin() ? null : user.getId();
            String pendingReturn = req.getParameter("return_pending");
            if (pendingReturn != null && (!user.isAdmin() || !"1".equals(pendingReturn)))
                throw new IllegalArgumentException();
            boolean returnPending = pendingReturn != null;
            String work = req.getParameter("work") == null ? "" : req.getParameter("work");
            if (!work.isEmpty()) {
                if (!user.isAdmin()) throw new IllegalArgumentException();
                OrderDAO.workCondition(work);
            }
            req.setAttribute("work", work);
            req.setAttribute("returnPending", returnPending);
            List<Order> list;
            if (id == null) {
                String state = req.getParameter("status");
                Order.Filter filter = new Order.Filter(state == null || state.isBlank() ? null : Order.Status.valueOf(state),
                        date(req.getParameter("from")), date(req.getParameter("to")), user.isAdmin() ? req.getParameter("phone") : "");
                String number = req.getParameter("page");
                Order.Page page = orders.page(customer, filter, number == null ? 1 : Integer.parseInt(number), returnPending, work);
                req.setAttribute("page", page);
                list = page.rows();
            } else list = orders.read(customer, id);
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
            if (id == null && !user.isAdmin()) req.setAttribute("orderPreviews", orders.previews(list));
            if (id == null) req.setAttribute("returnRequests", new ReturnDAO().findForOrders(list, customer));
            if (id != null) {
                req.setAttribute("order", list.get(0));
                req.setAttribute("orderImages", orders.images(list.get(0).items().stream().map(Order.Line::id).toList()));
                req.setAttribute("events", orders.timeline(id, customer));
                req.setAttribute("bankSettings", payments.read());
                req.setAttribute("refundConfirmation", orders.refund(id));
                req.setAttribute("returnRequest", new ReturnDAO().find(id, customer));
                if (user.isAdmin()) req.setAttribute("returnReceipt", new ReturnReceivingDAO().find(id));
                req.setAttribute("returnEligible", !user.isAdmin() && new ReturnDAO().eligible(id, user.getId()));
                HttpSession session = req.getSession();
                synchronized (session) {
                    if (id.equals(session.getAttribute("returnFlashId"))) {
                        req.setAttribute("returnError", session.getAttribute("returnError"));
                        req.setAttribute("returnReason", session.getAttribute("returnReason"));
                        session.removeAttribute("returnFlashId");
                        session.removeAttribute("returnError");
                        session.removeAttribute("returnReason");
                    }
                    if (id.equals(session.getAttribute("orderFlashId"))) {
                        req.setAttribute("orderNotice", session.getAttribute("orderFlash"));
                        session.removeAttribute("orderFlash");
                        session.removeAttribute("orderFlashId");
                    }
                }
            }
            req.getRequestDispatcher("/WEB-INF/views/orders.jsp").forward(req, res);
        } catch (IllegalArgumentException | DateTimeParseException invalid) {
            res.sendError(400, "Mã đơn, bộ lọc hoặc số trang không hợp lệ.");
        } catch (SQLException failure) {
            unavailable(res, failure);
        }
    }
    private LocalDate date(String value) { return value == null || value.isBlank() ? null : LocalDate.parse(value); }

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
                    if (id == null) throw new IllegalArgumentException();
                    if ("payment".equals(req.getParameter("action"))) {
                        orders.confirmBankPayment(id, Access.current(req).getId());
                        flash(req.getSession(), id, "Đã xác nhận nhận chuyển khoản cho đơn TS-" + id + ".");
                    } else if ("refund".equals(req.getParameter("action"))) {
                        orders.confirmRefund(id, Access.current(req).getId(), req.getParameter("note"));
                        flash(req.getSession(), id, "Đã xác nhận hoàn tiền cho đơn TS-" + id + ".");
                    } else {
                        if (req.getParameter("status") == null) throw new IllegalArgumentException();
                        orders.transition(id, Order.Status.valueOf(req.getParameter("status")), Access.current(req).getId(), true, req.getParameter("note"));
                        flash(req.getSession(), id, "Đã cập nhật trạng thái đơn TS-" + id + ".");
                    }
                    res.sendRedirect(req.getContextPath() + "/admin/orders?id=" + id + "&back=" + util.Web.query(util.Web.managerBack(req.getParameter("back"))));
                    break;
                case "/orders":
                    customerAction(req, res);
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

    private void flash(HttpSession session, long id, String message) {
        synchronized (session) {
            session.setAttribute("orderFlashId", id);
            session.setAttribute("orderFlash", message);
        }
    }

    private void customerAction(HttpServletRequest req, HttpServletResponse res)
            throws SQLException, OrderDAO.Conflict, IOException {
        int customer = Access.current(req).getId();
        Long id = orderId(req.getParameter("id"));
        if (id == null) throw new IllegalArgumentException();
        List<Order> result = orders.read(customer, id);
        if (result.isEmpty()) { res.sendError(404); return; }
        HttpSession session = req.getSession();
        if ("receive".equals(req.getParameter("action"))) {
            orders.transition(id, Order.Status.COMPLETED, customer, false, "Khách hàng xác nhận đã nhận hàng.");
            flash(session, id, "Đã xác nhận nhận hàng cho đơn TS-" + id + ".");
            res.sendRedirect(req.getContextPath() + "/orders?id=" + id);
        } else if ("cancel".equals(req.getParameter("action"))) {
            orders.transition(id, Order.Status.CANCELLED, customer, false, req.getParameter("note"));
            flash(session, id, "Đã hủy đơn TS-" + id + ".");
            res.sendRedirect(req.getContextPath() + "/orders?id=" + id);
        } else if ("reorder".equals(req.getParameter("action"))) {
            synchronized (session) {
                List<Product> expected = carts.load(customer);
                List<Product> updated = new ArrayList<>();
                for (Product p : expected) updated.add(new Product(p, p.getQuantity()));
                int added = 0, requested = 0;
                for (Order.Line line : result.get(0).items()) {
                    requested += line.quantity();
                    Product current = orders.getProductById(line.id());
                    if (current == null || current.getStock() <= 0) continue;
                    Product existing = updated.stream().filter(p -> p.getId() == line.id()).findFirst().orElse(null);
                    int quantity = existing == null ? 0 : existing.getQuantity();
                    int extra = Math.min(line.quantity(), Math.min(Product.MAX_QUANTITY, current.getStock()) - quantity);
                    if (extra <= 0) continue;
                    if (existing != null) updated.remove(existing);
                    updated.add(new Product(current, quantity + extra));
                    added += extra;
                }
                if (added == 0) throw new OrderDAO.Conflict("Không thể thêm sản phẩm từ đơn này. Sản phẩm đã hết hàng, ngừng bán hoặc đã đủ số lượng trong giỏ.");
                if (!carts.replace(customer, expected, updated)) throw new OrderDAO.Conflict("Giỏ hàng vừa thay đổi. Vui lòng thử mua lại.");
                session.setAttribute("cart", updated);
                session.removeAttribute("orderDraft");
                String message = "Đã thêm " + added + "/" + requested + " sản phẩm từ đơn TS-" + id + " vào giỏ theo giá hiện tại.";
                if (added < requested) message += " Một số sản phẩm không còn đủ số lượng.";
                session.setAttribute("reorderNotice", message);
            }
            res.sendRedirect(req.getContextPath() + "/products?action=cart");
        } else throw new IllegalArgumentException();
    }

    private void showCheckout(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Order.Draft draft = (Order.Draft) req.getSession().getAttribute("orderDraft");
        if (draft == null) {
            res.sendRedirect(req.getContextPath() + "/products?action=cart");
            return;
        }
        req.setAttribute("draft", draft);
        req.setAttribute("estimatedFrom", Order.today().plusDays(3));
        req.setAttribute("estimatedTo", Order.today().plusDays(5));
        req.setAttribute("paymentHours", OrderDAO.paymentHours());
        try {
            req.setAttribute("orderImages", orders.images(draft.lines().stream().map(Order.Line::id).toList()));
            req.setAttribute("deliveryProfile", profiles.find(Access.current(req).getId()));
            req.setAttribute("bankSettings", payments.read());
        } catch (SQLException failure) {
            unavailable(res, failure);
            return;
        }
        req.getRequestDispatcher("/WEB-INF/views/checkout.jsp").forward(req, res);
    }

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
                Order.PaymentMethod paymentMethod;
                try {
                    delivery = new Order.Delivery(req.getParameter("recipient"), req.getParameter("phone"), req.getParameter("address"));
                    String method = req.getParameter("paymentMethod");
                    try {
                        paymentMethod = method == null ? Order.PaymentMethod.COD : Order.PaymentMethod.valueOf(method);
                    } catch (IllegalArgumentException invalidMethod) {
                        throw new IllegalArgumentException("Chọn phương thức thanh toán hợp lệ.");
                    }
                    if (paymentMethod == Order.PaymentMethod.BANK_TRANSFER && !payments.read().configured())
                        throw new IllegalArgumentException("Thông tin nhận chuyển khoản đang được cập nhật. Vui lòng chọn thanh toán khi nhận hàng.");
                } catch (IllegalArgumentException invalid) {
                    req.setAttribute("orderError", invalid.getMessage());
                    res.setStatus(400);
                    showCheckout(req, res);
                    return;
                }
                id = orders.place(customer, draft, delivery, paymentMethod);
            }
            session.setAttribute("cart", carts.load(customer));
            if (draft != null && draft.key().equals(key)) session.removeAttribute("orderDraft");
            flash(session, id, "Đặt hàng thành công. Mã đơn của bạn là TS-" + id + ".");
            res.sendRedirect(req.getContextPath() + "/orders?id=" + id);
        }
    }

    private void unavailable(HttpServletResponse res, SQLException failure) throws IOException {
        LOG.warning("Order database operation failed, vendor code " + failure.getErrorCode());
        res.sendError(503, "Chưa thể xử lý đơn hàng. Vui lòng thử lại.");
    }
}
