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
