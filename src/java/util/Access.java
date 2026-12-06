package util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import model.Account;
import model.Product;

public final class Access {
    private Access() { }

    public static boolean localAccountsAllowed(HttpServletRequest request) {
        String address = request.getRemoteAddr();
        return Boolean.parseBoolean(System.getenv("SHOP_LOCAL_ACCOUNTS"))
                && ("127.0.0.1".equals(address) || "::1".equals(address) || "0:0:0:0:0:0:0:1".equals(address));
    }

    public static Account current(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Account account = session == null ? null : (Account) session.getAttribute("account");
        return account != null && account.isLocalOnly() && !localAccountsAllowed(request) ? null : account;
    }

    public static String csrf(HttpSession session) {
        synchronized (session) {
            String token = (String) session.getAttribute("csrfToken");
            if (token == null) {
                token = UUID.randomUUID().toString();
                session.setAttribute("csrfToken", token);
            }
            return token;
        }
    }

    public static long cartCount(HttpSession session) {
        synchronized (session) {
            Object cart = session.getAttribute("cart");
            long count = 0;
            if (cart instanceof List<?>) {
                for (Object item : (List<?>) cart) {
                    if (item instanceof Product) count += ((Product) item).getQuantity();
                }
            }
            return count;
        }
    }

    public static boolean validCsrf(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String supplied = request.getParameter("csrfToken");
        return session != null && supplied != null && MessageDigest.isEqual(
                csrf(session).getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
    }
}
