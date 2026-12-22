package com.iriszone.i18n;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.lang.Nullable;
import org.springframework.web.servlet.LocaleResolver;

import java.time.Duration;
import java.util.Locale;

/**
 * Remembers the visitor's language (English or Kannada) in a small, non-sensitive cookie so the
 * choice survives page navigation, redirects, form submissions and browser restarts.
 * Anything other than the exact value {@code kn} is treated as English, so a tampered or
 * unknown cookie value can never select an unsupported language.
 */
public class IrisLocaleResolver implements LocaleResolver {
    public static final String COOKIE_NAME = "iris_language";
    public static final String ENGLISH = "en";
    public static final String KANNADA = "kn";
    private static final Duration MAX_AGE = Duration.ofDays(365);

    /** Returns "kn" only for an exact Kannada code, otherwise "en". */
    public static String normalize(@Nullable String value) {
        return value != null && KANNADA.equals(value.trim().toLowerCase(Locale.ROOT)) ? KANNADA : ENGLISH;
    }

    public static boolean isSupported(@Nullable String value) {
        if (value == null) return false;
        String v = value.trim().toLowerCase(Locale.ROOT);
        return ENGLISH.equals(v) || KANNADA.equals(v);
    }

    public static Locale toLocale(@Nullable String value) {
        return KANNADA.equals(normalize(value)) ? Locale.forLanguageTag("kn") : Locale.ENGLISH;
    }

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (COOKIE_NAME.equals(cookie.getName())) {
                    return toLocale(cookie.getValue());
                }
            }
        }
        return Locale.ENGLISH;
    }

    @Override
    public void setLocale(HttpServletRequest request, @Nullable HttpServletResponse response, @Nullable Locale locale) {
        if (response == null) return;
        String code = locale != null && KANNADA.equals(locale.getLanguage()) ? KANNADA : ENGLISH;
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, code)
                .path("/")
                .maxAge(MAX_AGE)
                .sameSite("Lax")
                .httpOnly(false)
                .secure(request.isSecure())
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
