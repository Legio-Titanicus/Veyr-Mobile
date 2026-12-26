package tessych.veyr.mobile;

import java.io.IOException;
import java.util.Locale;

/** Never show or log raw yt-dlp output, which can include signed stream URLs. */
final class OnlineError extends IOException {
    static final String DRM=I18n.text("Эта запись защищена DRM. Veyr не может её воспроизвести.","This recording is DRM protected. Veyr can’t play it.");
    final boolean retryWithJs;
    OnlineError(String message, Throwable cause) { this(message,cause,false); }
    private OnlineError(String message, Throwable cause, boolean retry) {
        super(message,cause);
        retryWithJs=retry;
    }

    static String describe(Exception e) {
        if (e instanceof OnlineError) return e.getMessage();
        if (e instanceof IOException) return I18n.text("Не удалось прочитать ответ yt-dlp.","Couldn’t read the yt-dlp response.");
        return I18n.text("Не удалось разобрать ответ сервиса.","Couldn’t parse the service response.");
    }

    static OnlineError fromOutput(String output,int code) {
        String error=output.toLowerCase(Locale.ROOT);
        String message;
        if (error.contains("drm protected") || error.contains("drm-protected") ||
                error.contains("protected by drm")) return new OnlineError(DRM,null);
        if (error.contains("importerror") || error.contains("dlopen failed") ||
                error.contains("cannot link executable") || error.contains("modulenotfounderror"))
            message=I18n.text("Не удалось загрузить библиотеки yt-dlp.","Couldn’t load the yt-dlp libraries.");
        else if (error.contains("certificate_verify_failed") || error.contains("sslerror"))
            message=I18n.text("Не удалось проверить защищённое соединение с сервисом.","Couldn’t verify the secure connection.");
        else if (error.contains("timed out") || error.contains("timeout"))
            message=I18n.text("Время ожидания ответа истекло.","The request timed out.");
        else if (error.contains("network is unreachable") || error.contains("name resolution")
                || error.contains("no address associated") || error.contains("getaddrinfo failed")
                || error.contains("name or service not known"))
            message=I18n.text("Не удаётся подключиться к сервису. Проверь интернет и DNS.","Can’t reach the service. Check your connection and DNS.");
        else if (error.contains("http error 429") || error.contains("too many requests"))
            message=I18n.text("Слишком много запросов. Повтори позже.","Too many requests. Try again later.");
        else if (error.contains("http error 403") || error.contains("sign in") || error.contains("login required"))
            message=I18n.text("Сервис ограничил доступ к этому запросу.","The service restricted access to this request.");
        else if (error.contains("requested format") || error.contains("no video formats"))
            message=I18n.text("Нет доступного формата для воспроизведения.","No playable format available.");
        else if (error.contains("unavailable") || error.contains("not available"))
            message=I18n.text("Трек недоступен на этом сервисе.","This track is unavailable on this service.");
        else message=I18n.text("yt-dlp завершился с ошибкой (код ","yt-dlp failed (code ")+code+").";
        return new OnlineError(message,null,error.contains("requested format") ||
                error.contains("no video formats") || error.contains("javascript runtime") ||
                error.contains("signature extraction"));
    }
}
