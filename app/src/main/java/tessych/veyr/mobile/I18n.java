package tessych.veyr.mobile;

import java.util.Locale;

/** Android applies the app language to the process locale, including services. */
final class I18n {
    private I18n() {}
    static boolean russian() { return "ru".equals(Locale.getDefault().getLanguage()); }
    static String text(String ru, String en) { return russian() ? ru : en; }
}
