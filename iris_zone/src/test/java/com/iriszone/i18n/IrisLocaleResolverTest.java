package com.iriszone.i18n;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class IrisLocaleResolverTest {
    private final IrisLocaleResolver resolver = new IrisLocaleResolver();

    @Test
    void defaultsToEnglish_whenNoCookie() {
        assertThat(resolver.resolveLocale(new MockHttpServletRequest()).getLanguage()).isEqualTo("en");
    }

    @Test
    void usesKannada_whenCookieIsKn() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(IrisLocaleResolver.COOKIE_NAME, "kn"));
        assertThat(resolver.resolveLocale(request).getLanguage()).isEqualTo("kn");
    }

    @Test
    void tamperedOrUnsupportedCookie_fallsBackToEnglish() {
        for (String bad : new String[]{"fr", "KN\"; x=1", "", "<script>", "kn-IN", "en"}) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setCookies(new Cookie(IrisLocaleResolver.COOKIE_NAME, bad));
            assertThat(resolver.resolveLocale(request).getLanguage()).as(bad).isEqualTo("en");
        }
    }

    @Test
    void setLocale_writesLongLivedLaxCookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        resolver.setLocale(new MockHttpServletRequest(), response, Locale.forLanguageTag("kn"));
        String header = response.getHeader("Set-Cookie");
        assertThat(header).contains("iris_language=kn").contains("Path=/").contains("SameSite=Lax").contains("Max-Age=");
    }

    @Test
    void normalize_acceptsOnlyKnAsKannada() {
        assertThat(IrisLocaleResolver.normalize("kn")).isEqualTo("kn");
        assertThat(IrisLocaleResolver.normalize(" KN ")).isEqualTo("kn");
        assertThat(IrisLocaleResolver.normalize("hi")).isEqualTo("en");
        assertThat(IrisLocaleResolver.normalize(null)).isEqualTo("en");
        assertThat(IrisLocaleResolver.isSupported("fr")).isFalse();
    }
}
