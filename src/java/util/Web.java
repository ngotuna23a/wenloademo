package util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Output encoding for JSP HTML text/quoted attributes and query values. */
public final class Web {
    private static final java.util.regex.Pattern MEDIA_NAME = java.util.regex.Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)");
    private Web() { }

    public static String html(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static String query(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    /** Only list filters can travel through edit forms and return links. */
    public static String managerBack(String value) {
        if (value == null || value.length() > 3000) return "";
        StringBuilder result = new StringBuilder();
        try {
            for (String pair : value.split("&")) {
                String[] parts = pair.split("=", 2);
                if (!java.util.Set.of("q", "state", "stock", "sort", "page", "status", "from", "to", "phone", "return_pending", "work", "ledger", "product").contains(parts[0])) continue;
                if (result.length() > 0) result.append('&');
                result.append(parts[0]).append('=').append(query(java.net.URLDecoder.decode(parts.length == 2 ? parts[1] : "", StandardCharsets.UTF_8)));
            }
        } catch (IllegalArgumentException invalid) { return ""; }
        return result.toString();
    }

    public static String stockBack(String back) {
        String safe = managerBack(back);
        for (String pair : safe.split("&")) {
            if (pair.startsWith("ledger=")) return managerBack(java.net.URLDecoder.decode(pair.substring(7), StandardCharsets.UTF_8));
        }
        return null;
    }

    public static String image(String value) {
        // Catalog images are local assets only; never emit arbitrary URL schemes.
        if (value != null && value.matches("images/[a-zA-Z0-9_-]+\\.(jpg|jpeg|png|webp|svg)")) {
            return html(value);
        }
        if (value != null && value.startsWith("media?name=") && mediaName(value.substring(11))) return value;
        return "images/placeholder.svg";
    }

    public static boolean mediaName(String name) {
        return name != null && MEDIA_NAME.matcher(name).matches();
    }
}
