package util;

import java.util.*;

/** Small JSON codec for the bounded Claude response. No executable JSON evaluation. */
public final class Json {
    private final String source;
    private int at;
    private Json(String source) { this.source = source; }

    public static Object parse(String source) {
        if (source == null || source.length() > 65536) throw new IllegalArgumentException("Invalid JSON size");
        Json parser = new Json(source);
        Object result = parser.value(0);
        parser.space();
        if (parser.at != source.length()) throw new IllegalArgumentException("Trailing JSON");
        return result;
    }
    public static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (char ch : value.toCharArray()) {
            switch (ch) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (ch < 32) out.append(String.format("\\u%04x", (int)ch));
                    else out.append(ch);
                }
            }
        }
        return out.append('"').toString();
    }
    private void space() { while (at < source.length() && " \t\r\n".indexOf(source.charAt(at)) >= 0) at++; }
    private char take() {
        if (at >= source.length()) throw new IllegalArgumentException("Incomplete JSON");
        return source.charAt(at++);
    }
    private Object value(int depth) {
        if (depth > 24) throw new IllegalArgumentException("JSON nesting");
        space();
        char ch = take();
        if (ch == '"') return string();
        if (ch == '{') {
            Map<String,Object> result = new LinkedHashMap<>();
            space();
            if (at < source.length() && source.charAt(at) == '}') { at++; return result; }
            do {
                space();
                if (take() != '"') throw new IllegalArgumentException("JSON key");
                String key = string(); space();
                if (take() != ':') throw new IllegalArgumentException("JSON colon");
                if (result.containsKey(key)) throw new IllegalArgumentException("Duplicate JSON key");
                result.put(key, value(depth + 1)); space();
                ch = take();
                if (ch == '}') return result;
            } while (ch == ',');
            throw new IllegalArgumentException("JSON object");
        }
        if (ch == '[') {
            List<Object> result = new ArrayList<>(); space();
            if (at < source.length() && source.charAt(at) == ']') { at++; return result; }
            do {
                result.add(value(depth + 1)); space(); ch = take();
                if (ch == ']') return result;
            } while (ch == ',');
            throw new IllegalArgumentException("JSON array");
        }
        int start = at - 1;
        while (at < source.length() && ",]} \t\r\n".indexOf(source.charAt(at)) < 0) at++;
        String token = source.substring(start, at);
        return switch (token) {
            case "true" -> Boolean.TRUE;
            case "false" -> Boolean.FALSE;
            case "null" -> null;
            default -> {
                if (!token.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")) throw new IllegalArgumentException("JSON value");
                yield new java.math.BigDecimal(token);
            }
        };
    }
    private String string() {
        StringBuilder result = new StringBuilder();
        while (true) {
            char ch = take();
            if (ch == '"') return result.toString();
            if (ch < 32) throw new IllegalArgumentException("JSON control character");
            if (ch == '\\') {
                ch = take();
                switch (ch) {
                    case '"', '\\', '/' -> result.append(ch);
                    case 'n' -> result.append('\n');
                    case 'r' -> result.append('\r');
                    case 't' -> result.append('\t');
                    case 'b' -> result.append('\b');
                    case 'f' -> result.append('\f');
                    case 'u' -> {
                        if (at + 4 > source.length()) throw new IllegalArgumentException("JSON unicode");
                        result.append((char)Integer.parseInt(source.substring(at, at + 4), 16)); at += 4;
                    }
                    default -> throw new IllegalArgumentException("JSON escape");
                }
            } else result.append(ch);
        }
    }
}
