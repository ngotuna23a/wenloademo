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
                req.setAttribute("ledger", dashboard.movements(product, page));
                req.setAttribute("productFilter", product);
            } else req.setAttribute("overview", dashboard.overview());
            req.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(req, res);
        } catch (IllegalArgumentException invalid) { res.sendError(400); }
        catch (SQLException failure) { res.sendError(503); }
    }
}
