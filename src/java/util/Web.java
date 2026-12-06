package util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Output encoding for JSP HTML text/quoted attributes and query values. */
public final class Web {
    private Web() { }

    public static String html(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static String query(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    public static String image(String value) {
        // Catalog images are local assets only; never emit arbitrary URL schemes.
        if (value != null && value.matches("images/[a-zA-Z0-9_-]+\\.(jpg|jpeg|png|webp|svg)")) {
            return html(value);
        }
        return "images/placeholder.svg";
    }
}
