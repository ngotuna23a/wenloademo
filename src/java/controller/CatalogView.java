package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import model.ProductDAO;
import util.Web;

final class CatalogView {
    private CatalogView() {}

    static void render(ProductDAO dao, HttpServletRequest req, HttpServletResponse res)
            throws IOException, SQLException, ServletException {
        String brand = text(req,"brand_filter"), category = text(req,"category_filter");
        String search = text(req,"search_keyword"), sort = text(req,"sort_order");
        if (sort != null && !List.of("featured","asc","desc","newest").contains(sort)) throw new IllegalArgumentException();
        Integer min = number(req,"min_price",0), max = number(req,"max_price",0);
        if (min != null && max != null && min > max) throw new IllegalArgumentException();
        String stock = text(req,"in_stock");
        if (stock != null && !stock.equals("1")) throw new IllegalArgumentException();
        Integer requestedPage = number(req,"page",1);
        ProductDAO.CatalogPage result = dao.catalogPage(
                new ProductDAO.CatalogFilter(brand,category,search,sort,min,max,stock!=null),
                requestedPage == null ? 1 : requestedPage);
        req.setAttribute("catalogPage",result);
        req.setAttribute("productList",result.rows());
        req.setAttribute("currentBrandFilter",brand);
        req.setAttribute("currentCategoryFilter",category);
        req.setAttribute("currentSearchKeyword",search);
        req.setAttribute("currentSortOrder",sort);
        req.setAttribute("minPrice",min);
        req.setAttribute("maxPrice",max);
        req.setAttribute("inStock",stock != null);
        String filters = "products?brand_filter=" + Web.query(brand) + "&category_filter=" + Web.query(category)
                + "&search_keyword=" + Web.query(search) + "&sort_order=" + Web.query(sort)
                + (min == null ? "" : "&min_price=" + min) + (max == null ? "" : "&max_price=" + max)
                + (stock == null ? "" : "&in_stock=1");
        String url = filters + (result.page() == 1 ? "" : "&page=" + result.page());
        HttpSession session = req.getSession();
        synchronized (session) { session.setAttribute("catalogReturn", url); }
        req.setAttribute("filterUrl",filters);
        req.setAttribute("catalogReturn",url);
        req.setAttribute("heroProducts", dao.getFeaturedSpeakers());
        if (brand == null && category == null && search == null && sort == null && min == null && max == null
                && stock == null && result.page() == 1) req.setAttribute("topSelling", dao.getTopSellingProducts(4));
        req.getRequestDispatcher("/product_list.jsp").forward(req,res);
    }
    private static String text(HttpServletRequest req, String key) {
        String value = req.getParameter(key);
        if (value == null || value.isBlank()) return null;
        if (value.length() > 255) throw new IllegalArgumentException();
        return value.trim();
    }
    private static Integer number(HttpServletRequest req, String key, int minimum) {
        String value = text(req,key);
        if (value == null) return null;
        int result = Integer.parseInt(value);
        if (result < minimum) throw new IllegalArgumentException();
        return result;
    }
}
