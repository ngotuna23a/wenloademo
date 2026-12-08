package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.Account;
import model.OrderDAO;
import model.ReturnDAO;
import util.Access;

@WebServlet({"/returns", "/admin/returns"})
public final class ReturnServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(ReturnServlet.class.getName());
    private final ReturnDAO returns = new ReturnDAO();
    private final OrderDAO orders = new OrderDAO();

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        Account account = Access.current(request);
        if (account == null || account.isAdmin() != "/admin/returns".equals(request.getServletPath())) {
            response.sendError(403);
            return;
        }
        super.service(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Allow", "POST");
        response.sendError(405);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!Access.validCsrf(request)) { response.sendError(403); return; }
        long id;
        try {
            id = Long.parseLong(request.getParameter("id"));
            if (id <= 0) throw new IllegalArgumentException();
        } catch (IllegalArgumentException invalid) { response.sendError(400); return; }
        Account account = Access.current(request);
        String target = request.getContextPath() + (account.isAdmin() ? "/admin/orders?id=" : "/orders?id=") + id;
        if (account.isAdmin()) target += "&back=" + util.Web.query(util.Web.managerBack(request.getParameter("back")));
        try {
            if (orders.read(account.isAdmin() ? null : account.getId(), id).isEmpty()) {
                response.sendError(404);
                return;
            }
            try {
                String action = request.getParameter("action");
                String message;
                if (!account.isAdmin() && "request".equals(action)) {
                    returns.request(id, account.getId(), request.getParameter("reason"));
                    message = "Đã ghi nhận yêu cầu trả hàng của đơn TS-" + id + ".";
                } else if (account.isAdmin() && ("approve".equals(action) || "reject".equals(action))) {
                    ReturnDAO.Status decision = "approve".equals(action) ? ReturnDAO.Status.APPROVED : ReturnDAO.Status.REJECTED;
                    returns.decide(id, account.getId(), decision, request.getParameter("response"));
                    message = decision.label + " cho đơn TS-" + id + ".";
                } else if (account.isAdmin() && "receive".equals(action)) {
                    java.util.Map<Integer,Integer> quantities = new java.util.LinkedHashMap<>();
                    for (String name : request.getParameterMap().keySet()) {
                        if (name.startsWith("restock_")) {
                            if (request.getParameterValues(name).length != 1) throw new IllegalArgumentException("Số lượng bị trùng.");
                            quantities.put(Integer.parseInt(name.substring(8)), Integer.parseInt(request.getParameter(name)));
                        }
                    }
                    new model.ReturnReceivingDAO().receive(id, account.getId(), quantities, request.getParameter("note"));
                    message = "Đã ghi nhận hàng trả và số lượng nhập kho cho đơn TS-" + id + ".";
                } else { response.sendError(400); return; }
                synchronized (request.getSession()) {
                    request.getSession().setAttribute("orderFlashId", id);
                    request.getSession().setAttribute("orderFlash", message);
                }
            } catch (IllegalArgumentException | OrderDAO.Conflict invalid) {
                HttpSession session = request.getSession();
                synchronized (session) {
                    session.setAttribute("returnFlashId", id);
                    session.setAttribute("returnError", invalid.getMessage());
                    String input = account.isAdmin() ? request.getParameter("response") : request.getParameter("reason");
                    session.setAttribute("returnReason", input == null ? "" : input.substring(0, Math.min(1000, input.length())));
                }
            }
            response.sendRedirect(target);
        } catch (SQLException failure) {
            LOG.warning("Return database operation failed, vendor code " + failure.getErrorCode());
            response.sendError(503, "Chưa xử lý được yêu cầu trả hàng. Vui lòng thử lại.");
        }
    }
}
