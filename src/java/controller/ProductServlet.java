package controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.Product;
import model.ProductDAO;
import model.Order;
import util.Web;

@WebServlet("/products")
public class ProductServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(ProductServlet.class.getName());
    private ProductDAO productDAO;

    @Override
    public void init() { productDAO = new ProductDAO(); }

    @Override
    public void destroy() {
        if (productDAO != null) productDAO.shutdown();
    }

    @SuppressWarnings("unchecked")
    private List<Product> cart(HttpSession session) {
        List<Product> cart = (List<Product>) session.getAttribute("cart");
        if (cart == null) {
            cart = new ArrayList<>();
            session.setAttribute("cart", cart);
        }
        return cart;
    }

    private String token(HttpSession session) {
        String token = (String) session.getAttribute("csrfToken");
        if (token == null) {
            token = UUID.randomUUID().toString();
            session.setAttribute("csrfToken", token);
        }
        return token;
    }

    private int positiveInt(String value) {
        int number = Integer.parseInt(value);
        if (number <= 0) throw new IllegalArgumentException("Invalid positive integer");
        return number;
    }

    private int quantity(String value) {
        int quantity = positiveInt(value);
        if (quantity > Product.MAX_QUANTITY) throw new IllegalArgumentException("Quantity too large");
        return quantity;
    }

    private Product find(List<Product> cart, int id) {
        for (Product item : cart) if (item.getId() == id) return item;
        throw new IllegalArgumentException("Product not in cart");
    }

    private void unavailable(HttpServletResponse response, SQLException failure) throws IOException {
        // Do not log credentials, query strings, JDBC URLs or SQL exception messages.
        String state = failure.getSQLState();
        LOG.warning("Product database operation failed [SQLState="
                + (state != null && state.matches("[A-Z0-9]{5}") ? state : "unknown")
                + ", code=" + failure.getErrorCode() + "]");
        response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Dữ liệu tạm thời không khả dụng. Giỏ hàng được giữ lại; vui lòng thử lại sau.");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        HttpSession session = request.getSession();
        synchronized (session) {
            String supplied = request.getParameter("csrfToken");
            if (supplied == null || !MessageDigest.isEqual(token(session).getBytes(StandardCharsets.UTF_8),
                    supplied.getBytes(StandardCharsets.UTF_8))) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Phiên thao tác không hợp lệ. Vui lòng tải lại trang.");
                return;
            }
            List<Product> cart = cart(session);
            String action = request.getParameter("action");
            try {
                if (action == null || "add".equals(action)) {
                    int id = positiveInt(request.getParameter("id"));
                    int amount = quantity(request.getParameter("quantity"));
                    Product product = productDAO.getProductById(id);
                    if (product == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND, "Không tìm thấy sản phẩm.");
                        return;
                    }
                    Product existing = null;
                    for (Product item : cart) if (item.getId() == id) existing = item;
                    if (existing == null) cart.add(new Product(product, amount));
                    else existing.setQuantity(Math.addExact(existing.getQuantity(), amount));
                    session.removeAttribute("orderDraft");
                    session.setAttribute("addedProductId", id);
                    String returnTo = request.getParameter("return_to");
                    response.sendRedirect("products?id=" + id + "&added=true"
                            + (isCatalogUrl(returnTo) ? "&return_to=" + Web.query(returnTo) : ""));
                } else if ("update".equals(action)) {
                    Product item = find(cart, positiveInt(request.getParameter("id")));
                    item.setQuantity(quantity(request.getParameter("quantity")));
                    session.removeAttribute("orderDraft");
                    if ("application/json".equals(request.getHeader("Accept"))) {
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"quantity\":" + item.getQuantity() + "}");
                    } else {
                        response.sendRedirect("products?action=cart");
                    }
                } else if ("remove".equals(action)) {
                    cart.remove(find(cart, positiveInt(request.getParameter("id"))));
                    session.removeAttribute("orderDraft");
                    response.sendRedirect("products?action=cart");
                } else if ("checkout".equals(action)) {
                    String[] selected = request.getParameterValues("selected_items");
                    if (selected == null || selected.length == 0) throw new IllegalArgumentException("No selected items");
                    List<Order.Line> checkout = new ArrayList<>();
                    Set<Integer> ids = new HashSet<>();
                    for (String value : selected) {
                        int id = positiveInt(value);
                        if (ids.add(id)) {
                            find(cart, id);
                            int count = quantity(request.getParameter("quantity_" + id));
                            Product item = productDAO.getProductById(id);
                            if (item == null || item.getStock() < count) {
                                session.removeAttribute("orderDraft");
                                String notice = item == null ? "Một sản phẩm đã ngừng bán. Vui lòng bỏ chọn sản phẩm đó."
                                        : item.getName() + " hiện còn " + item.getStock() + " sản phẩm. Vui lòng điều chỉnh số lượng hoặc bỏ chọn.";
                                session.setAttribute("cartError", notice);
                                response.sendRedirect("products?action=cart");
                                return;
                            }
                            checkout.add(new Order.Line(id, item.getName(), item.getPrice(), count));
                        }
                    }
                    Order.Draft current = (Order.Draft) session.getAttribute("orderDraft");
                    if (current == null || !current.lines().equals(checkout)) {
                        session.setAttribute("orderDraft", new Order.Draft(checkout));
                    }
                    response.sendRedirect("checkout");
                } else {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Thao tác không hợp lệ.");
                }
            } catch (IllegalArgumentException | ArithmeticException failure) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "ID hoặc số lượng không hợp lệ (1–" + Product.MAX_QUANTITY + ").");
            } catch (SQLException failure) {
                unavailable(response, failure);
            }
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        if (action != null && !"cart".equals(action)) {
            response.setHeader("Allow", "GET, POST");
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "Thao tác thay đổi dữ liệu yêu cầu POST.");
            return;
        }
        HttpSession session = request.getSession();
        synchronized (session) {
            List<Product> snapshot = new ArrayList<>();
            for (Product item : cart(session)) snapshot.add(new Product(item, item.getQuantity()));
            request.setAttribute("cart", snapshot);
            request.setAttribute("cartCount", snapshot.stream().mapToLong(Product::getQuantity).sum());
            request.setAttribute("csrfToken", token(session));
            if ("cart".equals(action)) {
                request.setAttribute("cartError", session.getAttribute("cartError"));
                session.removeAttribute("cartError");
            }
            request.setAttribute("catalogReturn", session.getAttribute("catalogReturn") == null
                    ? "products" : session.getAttribute("catalogReturn"));
        }
        response.setHeader("Cache-Control", "no-store");
        String returnTo = request.getParameter("return_to");
        if (isCatalogUrl(returnTo)) request.setAttribute("catalogReturn", returnTo);
        if ("cart".equals(action)) {
            request.getRequestDispatcher("/cart.jsp").forward(request, response);
            return;
        }
        try {
            String id = request.getParameter("id");
            if (id != null && !id.isEmpty()) {
                Product product = productDAO.getProductById(positiveInt(id));
                if (product == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Không tìm thấy sản phẩm.");
                    return;
                }
                request.setAttribute("product", product);
                synchronized (session) {
                    if (Integer.valueOf(product.getId()).equals(session.getAttribute("addedProductId"))) {
                        request.setAttribute("addedProductId", product.getId());
                        session.removeAttribute("addedProductId");
                    }
                }
                request.getRequestDispatcher("/product_detail.jsp").forward(request, response);
            } else {
                String brand = filter(request.getParameter("brand_filter"));
                String category = filter(request.getParameter("category_filter"));
                String search = filter(request.getParameter("search_keyword"));
                String sort = request.getParameter("sort_order");
                if (sort != null && !sort.isEmpty() && !"asc".equals(sort) && !"desc".equals(sort)) {
                    throw new IllegalArgumentException("Invalid sort");
                }
                request.setAttribute("productList", productDAO.getProducts(brand, category, search, sort));
                request.setAttribute("currentBrandFilter", brand);
                request.setAttribute("currentCategoryFilter", category);
                request.setAttribute("currentSearchKeyword", search);
                request.setAttribute("currentSortOrder", sort);
                String returnUrl = "products?brand_filter=" + Web.query(brand)
                        + "&category_filter=" + Web.query(category)
                        + "&search_keyword=" + Web.query(search)
                        + "&sort_order=" + Web.query(sort);
                synchronized (session) {
                    session.setAttribute("catalogReturn", returnUrl);
                }
                request.setAttribute("catalogReturn", returnUrl);
                if (brand == null && category == null && search == null && (sort == null || sort.isEmpty())) {
                    request.setAttribute("topSelling", productDAO.getTopSellingProducts(4));
                }
                request.getRequestDispatcher("/product_list.jsp").forward(request, response);
            }
        } catch (IllegalArgumentException failure) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Tham số tìm kiếm hoặc ID không hợp lệ.");
        } catch (SQLException failure) {
            unavailable(response, failure);
        }
    }

    private String filter(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        if (value.length() > 255) throw new IllegalArgumentException("Filter too long");
        return value.trim();
    }

    private boolean isCatalogUrl(String value) {
        return value != null && value.length() <= 2048 && value.startsWith("products?")
                && value.indexOf('\r') < 0 && value.indexOf('\n') < 0;
    }
}
