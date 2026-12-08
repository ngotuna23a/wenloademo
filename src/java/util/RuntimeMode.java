package util;

public final class RuntimeMode {
    private RuntimeMode() { }
    public static boolean serverless() { return Boolean.parseBoolean(System.getenv("SHOP_SERVERLESS")); }
}
