package controller;

import java.io.IOException;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import model.Account;
import model.DashboardDAO;
import util.Access;

@WebServlet({"/admin/dashboard", "/admin/stock"})
public final class DashboardServlet extends HttpServlet {
    private final DashboardDAO dashboard = new DashboardDAO();
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Account account = Access.current(req);
        if (account == null || !account.isAdmin()) { res.sendError(403); return; }
        res.setHeader("Cache-Control", "no-store");
        try {
            if (req.getServletPath().endsWith("/stock")) {
                Integer product = req.getParameter("product") == null || req.getParameter("product").isBlank()
                        ? null : Integer.valueOf(req.getParameter("product"));
                int page = req.getParameter("page") == null ? 1 : Integer.parseInt(req.getParameter("page"));
                if (page < 1 || (product != null && product < 1)) throw new IllegalArgumentException();
                String search = req.getParameter("q") == null ? "" : req.getParameter("q").strip();
                if(search.length()>255) throw new IllegalArgumentException();
                java.time.LocalDate from = req.getParameter("from") == null || req.getParameter("from").isBlank() ? null : java.time.LocalDate.parse(req.getParameter("from"));
                java.time.LocalDate to = req.getParameter("to") == null || req.getParameter("to").isBlank() ? null : java.time.LocalDate.parse(req.getParameter("to"));
                new model.Order.Filter(null,from,to,"");
                req.setAttribute("ledger", dashboard.movements(product, page, search, from, to));
                req.setAttribute("productFilter", product);
            } else {
                if ("1".equals(req.getParameter("summary"))) {
                    long[] counts = dashboard.workSummary();
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"pending\":"+counts[0]+",\"new\":"+counts[1]+",\"returns\":"+counts[2]+",\"refunds\":"+counts[3]+",\"receiving\":"+counts[4]+"}");
                    return;
                }
                req.setAttribute("overview", dashboard.overview());
            }
            req.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(req, res);
        } catch (IllegalArgumentException | java.time.format.DateTimeParseException invalid) { res.sendError(400); }
        catch (SQLException failure) { res.sendError(503); }
    }
}
