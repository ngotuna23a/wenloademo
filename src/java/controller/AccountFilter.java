package controller;

import java.io.IOException;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;
import model.Account;
import util.Access;

@WebFilter(urlPatterns = {"/admin", "/admin/*", "/orders", "/orders/*", "/checkout", "/checkout/*", "/profile"})
public final class AccountFilter implements Filter {
    @Override public void init(FilterConfig config) { }
    @Override public void destroy() { }

    @Override
    public void doFilter(ServletRequest input, ServletResponse output, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) input;
        HttpServletResponse response = (HttpServletResponse) output;
        response.setHeader("Cache-Control", "no-store");
        String path = request.getServletPath();
        boolean adminPage = path.equals("/admin") || path.startsWith("/admin/");
        Account account = Access.current(request);
        if (account == null) {
            String next = adminPage ? "admin" : path.startsWith("/checkout") ? "checkout" : path.equals("/profile") ? "profile" : "orders";
            response.sendRedirect(request.getContextPath() + "/login?next=" + next);
        } else if (account.isAdmin() != adminPage) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } else {
            chain.doFilter(input, output);
        }
    }
}
