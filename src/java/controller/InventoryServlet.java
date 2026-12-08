package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import model.Account;
import model.InventoryDAO;
import model.Product;
import util.Access;
import util.Web;

@WebServlet({"/admin", "/admin/products"})
public final class InventoryServlet extends HttpServlet {
    private final InventoryDAO inventory = new InventoryDAO();

    private boolean permitted(HttpServletRequest req, HttpServletResponse res) throws IOException {
        Account account = Access.current(req);
        if (account != null && account.isAdmin()) return true;
        res.sendError(403);
        return false;
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        if (!permitted(req, res)) return;
        res.setHeader("Cache-Control", "no-store");
        try {
            if ("new".equals(req.getParameter("action"))) {
                showEdit(req, res, 0, 200);
            } else if (req.getParameter("id") == null) {
                String q = optional(req,"q",255);
                String state = optional(req,"state",10);
                String stock = optional(req,"stock",10);
                String sort = optional(req,"sort",10);
                if (!List.of("", "active", "inactive").contains(state) || !List.of("", "low", "empty").contains(stock) || !List.of("", "stock").contains(sort))
                    throw new IllegalArgumentException();
                int page = req.getParameter("page") == null ? 1 : integer(req, "page", 1);
                if (page > 1000000) throw new IllegalArgumentException();
                List<InventoryDAO.Entry> rows = inventory.list(q,state,stock,sort,page);
                req.setAttribute("inventory", rows.subList(0, Math.min(20, rows.size())));
                req.setAttribute("inventoryPage", page);
                req.setAttribute("inventoryMore", rows.size() > 20);
                req.getRequestDispatcher("/WEB-INF/views/inventory.jsp").forward(req, res);
            } else {
                showEdit(req, res, integer(req, "id", 1), 200);
            }
        } catch (IllegalArgumentException error) { res.sendError(400); }
        catch (SQLException error) { res.sendError(503); }
    }

    private void showEdit(HttpServletRequest req, HttpServletResponse res, int id, int status)
            throws SQLException, IOException, ServletException {
        InventoryDAO.Entry entry = id > 0 ? inventory.find(id) : new InventoryDAO.Entry(
                new Product(0, "", "", "", 0, "", "", 0), true, 0);
        if (id == 0) entry.product().setStock(0);
        if (entry == null) { res.sendError(404); return; }
        Set<String> files = getServletContext().getResourcePaths("/images/");
        List<String> assets = (files == null ? Set.<String>of() : files).stream().map(path -> path.substring(1))
                .filter(path -> path.equals(Web.image(path)) && !path.endsWith(".svg")).sorted().toList();
        req.setAttribute("entry", entry);
        req.setAttribute("assets", assets);
        res.setStatus(status);
        req.getRequestDispatcher("/WEB-INF/views/inventory-edit.jsp").forward(req, res);
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        if (!permitted(req, res)) return;
        if (!Access.validCsrf(req)) { res.sendError(403); return; }
        res.setHeader("Cache-Control", "no-store");
        try {
            int id = integer(req, "id", 0);
            try {
                String name = field(req, "name", 255);
                String brand = field(req,"brand",50), category = field(req,"category",50);
                if (name.isBlank() || brand.isBlank() || category.isBlank())
                    throw new IllegalArgumentException("Nhập tên, thương hiệu và danh mục sản phẩm.");
                String specs = field(req, "specs", 6000);
                if (specs.isBlank()) throw new IllegalArgumentException("Nhập ít nhất một thông số kỹ thuật.");
                Set<String> labels = new HashSet<>();
                for (String line : specs.lines().toList()) {
                    String[] parts = line.split(":", 2);
                    if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank() || !labels.add(parts[0].trim()))
                        throw new IllegalArgumentException("Mỗi dòng thông số cần một tên riêng và giá trị, ngăn bằng dấu hai chấm.");
                }
                String gallery = field(req, "gallery", 4000);
                if (gallery.isBlank()) throw new IllegalArgumentException("Chọn ít nhất một ảnh sản phẩm.");
                Set<String> seen = new HashSet<>();
                for (String path : gallery.lines().toList()) {
                    if (!path.equals(Web.image(path)) || path.endsWith(".svg") || !seen.add(path)
                            || !(path.startsWith("media?name=") ? MediaServlet.exists(path.substring(11))
                                : getServletContext().getResource("/" + path) != null))
                        throw new IllegalArgumentException("Chọn các ảnh khác nhau trong thư viện.");
                }
                String description = field(req,"description",4000);
                if (description.isBlank()) throw new IllegalArgumentException("Nhập mô tả sản phẩm.");
                int originalStock = id == 0 ? 0 : integer(req,"originalStock",0);
                int discountPercent;
                if (req.getParameter("discountPercent") == null) {
                    InventoryDAO.Entry existing = id == 0 ? null : inventory.find(id);
                    if (id != 0 && existing == null) { res.sendError(404); return; }
                    discountPercent = existing == null ? 0 : existing.product().getDiscountPercent();
                } else discountPercent = integer(req,"discountPercent",0);
                if (discountPercent > 100) throw new IllegalArgumentException("Khuyến mãi phải từ 0 đến 100%.");
                int stock = integer(req,"stock",0);
                String reason = optional(req,"reason",255);
                if (stock != originalStock && reason.isBlank()) throw new IllegalArgumentException("Nhập lý do thay đổi tồn kho.");
                InventoryDAO.Edit edit = new InventoryDAO.Edit(id, integer(req,"version",0), originalStock,
                        name, brand, category, integer(req,"price",1), stock, "1".equals(req.getParameter("active")),
                        description, specs, gallery, reason, discountPercent);
                int saved = inventory.save(edit, Access.current(req).getId());
                if (saved == 0) {
                    req.setAttribute("problem", "Sản phẩm hoặc tồn kho vừa thay đổi. Nội dung bạn nhập được giữ lại. Tồn kho đã cập nhật mới nhất, hãy đối chiếu trước khi lưu lại.");
                    req.setAttribute("keepInput", true);
                    req.setAttribute("stockConflict", true);
                    showEdit(req, res, id, 409);
                    return;
                }
                id = saved;
            } catch (IllegalArgumentException error) {
                req.setAttribute("problem", error.getMessage());
                req.setAttribute("keepInput", true);
                showEdit(req, res, id, 400);
                return;
            }
            res.sendRedirect(req.getContextPath() + "/admin/products?id=" + id + "&saved=1&back=" + Web.query(Web.managerBack(req.getParameter("back"))));
        } catch (IllegalArgumentException error) { res.sendError(400); }
        catch (SQLException error) { res.sendError(503); }
    }

    private int integer(HttpServletRequest req, String name, int min) {
        try {
            int value = Integer.parseInt(req.getParameter(name));
            if (value >= min) return value;
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException("Kiểm tra giá bán và số lượng tồn kho.");
    }

    private String field(HttpServletRequest req, String name, int maxLength) {
        String value = req.getParameter(name);
        if (value == null || value.length() > maxLength) throw new IllegalArgumentException("Nội dung thiếu hoặc quá dài.");
        return value.trim().replace("\r\n", "\n");
    }

    private String optional(HttpServletRequest req, String name, int maxLength) {
        return req.getParameter(name) == null ? "" : field(req,name,maxLength);
    }
}
