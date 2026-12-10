<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.ChatDAO,java.util.List,util.Web"%>
<% List<ChatDAO.Conversation> conversations=(List<ChatDAO.Conversation>)request.getAttribute("chatInbox");
   int chatPage=(Integer)request.getAttribute("chatPage"); %>
<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Tin nhắn khách hàng · TUNA SHOP</title><link rel="stylesheet" href="<%=request.getContextPath()%>/styles/shop.css"><link rel="stylesheet" href="<%=request.getContextPath()%>/styles/support.css?v=bot-refinement-1">
<script src="<%=request.getContextPath()%>/scripts/support.js?v=bot-refinement-1" defer></script></head><body>
<%@include file="header.jspf"%><main class="page-shell management-page"><%@include file="admin-nav.jspf"%>
<div class="management-title"><h1>Tin nhắn khách hàng</h1><p class="muted">Chọn hội thoại để đọc và phản hồi khách hàng.</p></div>
<%@include file="bot-insights.jspf"%>
<div class="support-workspace">
<form class="inbox-filters" data-inbox-filters method="get"><label>Tìm khách hàng<input name="q" type="search" maxlength="100" value="<%=Web.html(request.getParameter("q"))%>" placeholder="Tên khách hàng"></label><label class="inbox-unread"><input name="unread" type="checkbox" value="1" <%="1".equals(request.getParameter("unread")) ? "checked" : ""%>> Chưa đọc</label><button class="button" type="submit">Tìm</button><a class="button" data-inbox-reset href="<%=request.getContextPath()%>/admin/chat">Xóa bộ lọc</a></form>
<section class="support-inbox" aria-label="Danh sách hội thoại" data-support-inbox data-page="<%=chatPage%>"><p class="support-live" data-inbox-status role="status">Tự động cập nhật tin nhắn</p><div data-support-contacts>
<% for (ChatDAO.Conversation conversation : conversations) { %>
<button type="button" class="support-contact" data-support-contact="<%=conversation.id()%>"><span><strong><%=Web.html(conversation.name())%></strong><% if(conversation.unread()>0) { %><b class="support-count"><%=conversation.unread()%> chưa đọc</b><% } %></span><p><%=Web.html(conversation.preview())%></p><small><%=Web.html(conversation.time())%></small></button>
<% } if(conversations.isEmpty()) { %><p class="support-empty"><%=request.getParameter("q") != null && !request.getParameter("q").isBlank() ? "Không tìm thấy hội thoại phù hợp." : "1".equals(request.getParameter("unread")) ? "Bạn đã đọc hết tin nhắn." : "Chưa có tin nhắn khách hàng."%></p><% } %>
</div><nav class="support-pages" aria-label="Trang hội thoại"><% if(chatPage>1) { %><a class="button" href="?page=<%=chatPage-1%>">Trước</a><% } %><span>Trang <%=chatPage%></span><a class="button" data-inbox-next href="?page=<%=chatPage+1%>" <%=Boolean.TRUE.equals(request.getAttribute("chatMore")) ? "" : "hidden"%>>Tiếp</a></nav></section>
<section class="support-panel support-admin" data-support data-endpoint="<%=request.getContextPath()%>/admin/chat?format=json" data-role="ADMIN" data-csrf="<%=Web.html(util.Access.csrf(session))%>" aria-label="Chi tiết hội thoại">
<header class="support-heading"><strong data-support-title>Chọn một hội thoại</strong></header>
<button type="button" class="support-older" data-support-older hidden>Tải tin nhắn trước</button>
<div class="support-messages" data-support-messages role="log" aria-label="Tin nhắn" aria-live="polite"></div>
<p class="support-status" data-support-status role="status"></p>
<form class="support-compose" hidden><label class="sr-only" for="support-reply">Nội dung phản hồi</label><textarea id="support-reply" name="body" rows="2" maxlength="2000" required placeholder="Nhập phản hồi cho khách…"></textarea><button class="button button-accent" type="submit">Gửi</button></form>
</section></div></main><%@include file="footer.jspf"%></body></html>
