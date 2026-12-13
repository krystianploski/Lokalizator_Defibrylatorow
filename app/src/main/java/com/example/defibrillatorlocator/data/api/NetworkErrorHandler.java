package com.example.defibrillatorlocator.data.api;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.defibrillatorlocator.data.util.Resource;
import com.google.gson.JsonSyntaxException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import javax.net.ssl.SSLException;

import okhttp3.Headers;
import okhttp3.ResponseBody;

/**
 * Helper component analyzing network exceptions and HTTP responses to detect
 * TLS/SSL issues, WAF locks (Web Application Firewall), rate limiting, and HTML blockages.
 */
public class NetworkErrorHandler {

    private static final String TAG = "NetworkErrorHandler";

    public static class Details {
        @NonNull
        public final String message;
        @NonNull
        public final Resource.ErrorType errorType;

        public Details(@NonNull String message, @NonNull Resource.ErrorType errorType) {
            this.message = message;
            this.errorType = errorType;
        }
    }

    private NetworkErrorHandler() {
    }

    /**
     * Analyzes HTTP response error codes, headers, and body content for WAF or server errors.
     *
     * @param code      HTTP status code
     * @param errorBody optional error response body
     * @param headers   optional response headers
     * @return structured error details
     */
    public static Details analyzeHttpResponse(int code, ResponseBody errorBody, Headers headers) {
        String rawBody = "";
        if (errorBody != null) {
            try {
                rawBody = errorBody.string();
            } catch (Exception e) {
                Log.w(TAG, "Could not extract error body string", e);
            }
        }

        boolean isWafHeader = false;
        if (headers != null) {
            String serverHeader = headers.get("Server");
            if (serverHeader != null) {
                String lower = serverHeader.toLowerCase();
                if (lower.contains("cloudflare") || lower.contains("imperva") || lower.contains("akamai") || lower.contains("modsecurity") || lower.contains("f5")) {
                    isWafHeader = true;
                }
            }
            if (headers.get("CF-RAY") != null || headers.get("x-cdn") != null || headers.get("X-Iinfo") != null) {
                isWafHeader = true;
            }
        }

        boolean isHtmlBody = isHtmlOrWafContent(rawBody);

        if (code == 403) {
            String msg = "Błąd 403: Dostęp do API zablokowany przez zaporę sieciową (WAF).";
            if (isHtmlBody || isWafHeader) {
                msg += " Serwer zwrócił ekran weryfikacji bezpieczeństwa (Cloudflare/WAF).";
            }
            return new Details(msg, Resource.ErrorType.WAF_BLOCKED);
        }

        if (code == 429) {
            return new Details("Błąd 429: Zbyt wiele zapytań (Rate Limit / WAF). Odczekaj chwilę przed ponowną próbą.", Resource.ErrorType.WAF_BLOCKED);
        }

        if (code == 406 || code == 503) {
            if (isHtmlBody || isWafHeader) {
                return new Details("Błąd " + code + ": Ekran blokady zaporowej WAF / Serwer tymczasowo niedostępny.", Resource.ErrorType.WAF_BLOCKED);
            }
            return new Details("Błąd " + code + ": Serwer jest przeciążony lub wyłączony.", Resource.ErrorType.SERVER_ERROR);
        }

        if (isHtmlBody) {
            return new Details("Zwrócono treść HTML zamiast oczekiwanego JSON (wykryto zaporę WAF lub stronę błędu serwera).", Resource.ErrorType.WAF_BLOCKED);
        }

        if (code >= 500) {
            return new Details("Błąd serwera (HTTP " + code + "). " + (rawBody.isEmpty() ? "" : rawBody), Resource.ErrorType.SERVER_ERROR);
        }

        String message = "Błąd serwera. Kod HTTP: " + code;
        if (!rawBody.isEmpty()) {
            message += " - " + rawBody;
        }
        return new Details(message, Resource.ErrorType.SERVER_ERROR);
    }

    /**
     * Analyzes Throwable exceptions (e.g. Retrofit failure or connection issues).
     *
     * @param t thrown exception
     * @return structured error details
     */
    public static Details analyzeThrowable(Throwable t) {
        if (t == null) {
            return new Details("Brak opisu błędu.", Resource.ErrorType.UNKNOWN);
        }

        if (isTlsSslException(t)) {
            return new Details("Błąd bezpiecznego połączenia TLS/SSL: " + t.getLocalizedMessage() + ". Sprawdź ustawienia daty/godziny i certyfikaty.", Resource.ErrorType.TLS_SSL_ERROR);
        }

        if (t instanceof UnknownHostException || t instanceof ConnectException) {
            return new Details("Brak połączenia z siecią internetową lub serwer jest nieosiągalny.", Resource.ErrorType.NETWORK_UNAVAILABLE);
        }

        if (t instanceof SocketTimeoutException) {
            return new Details("Przekroczono czas oczekiwania na odpowiedź serwera (Timeout).", Resource.ErrorType.NETWORK_UNAVAILABLE);
        }

        if (t instanceof JsonSyntaxException || (t.getCause() != null && t.getCause() instanceof JsonSyntaxException)) {
            return new Details("Błąd parsowania odpowiedzi JSON. Serwer zwrócił odpowiedź HTML (prawdopodobnie blokada WAF).", Resource.ErrorType.PARSE_ERROR);
        }

        return new Details("Błąd komunikacji sieciowej: " + t.getLocalizedMessage(), Resource.ErrorType.UNKNOWN);
    }

    /**
     * Inspects whether a Throwable root cause involves TLS or SSL certificates.
     */
    public static boolean isTlsSslException(Throwable t) {
        Throwable current = t;
        while (current != null) {
            if (current instanceof SSLException) {
                return true;
            }
            String className = current.getClass().getName();
            if (className.contains("ssl") || className.contains("SSL") || className.contains("Cert") || className.contains("cert")) {
                return true;
            }
            String msg = current.getMessage();
            if (msg != null) {
                String lowerMsg = msg.toLowerCase();
                if (lowerMsg.contains("ssl") || lowerMsg.contains("tls") || lowerMsg.contains("certificate") || lowerMsg.contains("handshake")) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * Checks if raw body text contains HTML tags or WAF block strings.
     */
    public static boolean isHtmlOrWafContent(String text) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        String lower = text.trim().toLowerCase();
        return lower.startsWith("<!doctype html")
                || lower.startsWith("<html")
                || lower.contains("just a moment...")
                || lower.contains("attention required")
                || lower.contains("access denied")
                || lower.contains("cloudflare")
                || lower.contains("ray id");
    }
}
