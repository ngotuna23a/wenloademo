<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.InventoryDAO,model.Product,java.util.List,java.util.Map,util.Web,util.Access"%>
<% InventoryDAO.Entry entry = (InventoryDAO.Entry)request.getAttribute("entry");
   Product item = entry.product();
   boolean creating = item.getId() == 0;
   String root = request.getContextPath();
   String stockBack = Web.stockBack(request.getParameter("back"));
   boolean stockConflict = Boolean.TRUE.equals(request.getAttribute("stockConflict"));
   boolean keep = Boolean.TRUE.equals(request.getAttribute("keepInput"));
   StringBuilder specText = new StringBuilder();
   for (Map.Entry<String,String> spec : item.getSpecifications().entrySet()) {
       if (specText.length() > 0) specText.append('\n');
       specText.append(spec.getKey()).append(": ").append(spec.getValue());
   }
   String specs = specText.toString();
   String gallery = keep ? request.getParameter("gallery") : String.join("\n",item.getGallery()); %>
<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title><%=creating ? "Thêm" : "Sửa"%> sản phẩm · TUNA SHOP</title><link rel="stylesheet" href="<%=root%>/styles/shop.css"><link rel="stylesheet" href="<%=root%>/styles/inventory.css"><script defer src="<%=root%>/scripts/inventory.js"></script></head><body>
<%@include file="header.jspf"%>
<main class="page-shell inventory">
    <%@include file="admin-nav.jspf"%>
    <div class="inventory-heading"><h1><%=creating ? "Thêm sản phẩm" : "Chỉnh sửa sản phẩm"%></h1><a class="button button-secondary" href="<%=root%><%=stockBack == null ? "/admin/products?" + Web.html(Web.managerBack(request.getParameter("back"))) : "/admin/stock?" + Web.html(stockBack)%>"><%=stockBack == null ? "Về danh sách" : "Quay lại lịch sử tồn kho"%></a></div>
    <% if (request.getAttribute("problem") != null) { %><p class="edit-error" role="alert"><%=Web.html((String)request.getAttribute("problem"))%></p>
    <% } else if ("1".equals(request.getParameter("saved"))) { %><p class="notice notice-success" role="status">Đã lưu thay đổi.</p><% } %>
    <form class="edit-form" action="<%=root%>/admin/products" method="post"><input type="hidden" name="back" value="<%=Web.html(Web.managerBack(request.getParameter("back")))%>">
        <input type="hidden" name="csrfToken" value="<%=Access.csrf(session)%>"><input type="hidden" name="id" value="<%=item.getId()%>">
        <input type="hidden" name="version" value="<%=Web.html(keep && !stockConflict ? request.getParameter("version") : String.valueOf(entry.version()))%>"><input type="hidden" name="originalStock" value="<%=Web.html(keep && !stockConflict ? request.getParameter("originalStock") : String.valueOf(item.getStock()))%>">
        <% for (Map.Entry<String,String> original : controller.InventoryServlet.values(entry).entrySet()) { %>
        <input type="hidden" name="original_<%=original.getKey()%>" value="<%=Web.html(keep && !stockConflict && request.getParameter("original_"+original.getKey()) != null ? request.getParameter("original_"+original.getKey()) : original.getValue())%>">
        <% } Map<String,String> conflicts=(Map<String,String>)request.getAttribute("editConflicts");
           if(conflicts!=null && !conflicts.isEmpty()) { %>
        <section class="edit-conflicts"><h2>Đối chiếu thay đổi</h2><p>Chọn giá trị sẽ lưu cho từng trường được sửa ở cả hai tab.</p>
        <% Map<String,String> labels=(Map<String,String>)request.getAttribute("editLabels");
           for(Map.Entry<String,String> conflict:conflicts.entrySet()) { String key=conflict.getKey(); %>
        <input type="hidden" name="conflict_<%=key%>" value="<%=Web.html(conflict.getValue())%>">
        <label><%=labels.get(key)%><select name="resolve_<%=key%>" required><option value="">Chọn giá trị sẽ lưu</option><option value="mine">Dùng nội dung tôi đang nhập</option><option value="current">Giữ nội dung hiện tại</option></select></label>
        <p>Hiện tại</p><pre><%=Web.html(conflict.getValue())%></pre><p>Bạn đang nhập</p><pre><%=Web.html(request.getParameter(key))%></pre>
        <% } %></section><% } %>
        <section class="edit-sales"><h2>Thông tin bán hàng</h2>
            <label>Tên sản phẩm<input name="name" required maxlength="255" value="<%=Web.html(keep ? request.getParameter("name") : item.getName())%>"></label>
            <div class="edit-pair"><label>Thương hiệu<input name="brand" required maxlength="50" value="<%=Web.html(keep ? request.getParameter("brand") : item.getBrand())%>"></label>
            <label>Danh mục<input name="category" required maxlength="50" value="<%=Web.html(keep ? request.getParameter("category") : item.getCategory())%>"></label></div>
            <div class="edit-pair"><label>Giá gốc (₫)<input type="number" name="price" min="1" max="2147483647" required value="<%=Web.html(keep ? request.getParameter("price") : String.valueOf(item.getOriginalPrice()))%>"></label>
            <label>Tồn kho<input type="number" name="stock" min="0" max="2147483647" required value="<%=Web.html(keep && !stockConflict ? request.getParameter("stock") : String.valueOf(item.getStock()))%>"></label></div>
            <label>Lý do điều chỉnh tồn kho<input name="reason" maxlength="255" placeholder="Ví dụ: Nhập hàng đầu kỳ" value="<%=Web.html(keep ? request.getParameter("reason") : "")%>"></label>
            <label>Giảm giá (%)<input type="number" name="discountPercent" min="0" max="100" required value="<%=Web.html(keep && request.getParameter("discountPercent") != null ? request.getParameter("discountPercent") : String.valueOf(item.getDiscountPercent()))%>"><small>Nhập 0 để tắt khuyến mãi.</small></label>
            <label class="active-check"><input type="checkbox" name="active" value="1" <%=(keep ? "1".equals(request.getParameter("active")) : entry.active()) ? "checked" : ""%>> Đang bán trên cửa hàng</label>
            <div class="price-preview"><span>Giá sau giảm</span><output data-price-preview aria-live="polite"></output></div>
        </section>
        <section class="edit-content"><h2>Nội dung sản phẩm</h2>
            <label>Mô tả<textarea name="description" maxlength="4000" rows="8"><%=Web.html(keep ? request.getParameter("description") : item.getDescription())%></textarea></label>
            <label data-specs-fallback>Thông số kỹ thuật<textarea name="specs" rows="10" maxlength="6000"><%=Web.html(keep ? request.getParameter("specs") : specs)%></textarea><small>Mỗi dòng gồm tên thông số, dấu hai chấm và giá trị.</small></label>
            <div data-specs-editor hidden><h3>Thông số kỹ thuật</h3><div data-specs-rows></div><button class="button button-secondary" type="button" data-add-spec>Thêm thông số</button></div>
            <% if (!item.getSourceUrl().isBlank()) { %><a class="text-link" href="<%=Web.html(item.getSourceUrl())%>" target="_blank" rel="noopener noreferrer">Đối chiếu nguồn hãng</a><% } %>
        </section>
        <section class="edit-gallery"><h2>Ảnh sản phẩm</h2><p>Ảnh đầu tiên là ảnh bìa trên danh sách.</p>
            <label id="gallery-paths">Đường dẫn ảnh, mỗi dòng một ảnh<textarea name="gallery" rows="4" maxlength="4000"><%=Web.html(gallery)%></textarea></label>
            <div id="gallery-editor" data-root="<%=root%>" hidden><ol class="image-order"></ol>
                <label>Tải ảnh từ thiết bị <small>JPG, PNG hoặc WebP tĩnh. Tối đa 5 MB mỗi ảnh.</small><input id="upload-image" type="file" accept="image/jpeg,image/png,image/webp"></label>
                <p id="upload-status" role="status"></p>
                <div class="edit-pair"><label>Thư viện ảnh<select id="asset-choice"><% for (String path : (List<String>)request.getAttribute("assets")) { %><option value="<%=Web.html(path)%>"><%=Web.html(path.substring(7))%></option><% } %></select></label>
                <button class="button button-dark" type="button" id="add-asset">Thêm ảnh</button></div>
            </div>
        </section>
        <div class="edit-actions"><a class="button button-secondary" href="<%=root%><%=stockBack == null ? "/admin/products?" + Web.html(Web.managerBack(request.getParameter("back"))) : "/admin/stock?" + Web.html(stockBack)%>">Hủy chỉnh sửa</a><button class="button button-accent" type="submit"><%=creating ? "Tạo sản phẩm" : "Lưu thay đổi"%></button></div>
    </form>
</main><%@include file="footer.jspf"%></body></html>
