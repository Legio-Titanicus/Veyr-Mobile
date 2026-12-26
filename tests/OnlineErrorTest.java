package tessych.veyr.mobile;

public final class OnlineErrorTest {
    static void check(String diagnostic, String expected) {
        String detail = " https://example.org/?token=private";
        String result=OnlineError.describe(OnlineError.fromOutput(diagnostic+detail,1));
        if (!result.contains(expected) || result.contains("private")) throw new AssertionError(result);
    }

    public static void main(String[] args) {
        java.util.Locale.setDefault(java.util.Locale.ENGLISH);
        check("HTTP Error 403", "restricted");
        check("timed out", "timed out");
        java.util.Locale.setDefault(new java.util.Locale("ru"));
        check("ImportError: dlopen failed: libz.so.1 is too small", "библиотеки");
        check("Temporary failure in name resolution", "DNS");
        check("ERROR: [soundcloud] 2272619801: This video is DRM protected", "DRM");
        check("HTTP Error 403", "ограничил");
        check("HTTP Error 429", "запросов");
        check("CERTIFICATE_VERIFY_FAILED", "защищённое");
        check("timed out", "Время");
        check("unrecognized failure", "код 1");
        System.out.println("PASS: online errors and URL redaction");
    }
}
