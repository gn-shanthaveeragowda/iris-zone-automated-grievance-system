package com.iriszone.i18n;

import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class I18nHelperTest {

    private I18n helper() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return new I18n(source);
    }

    @Test
    void statusLabels_areTranslatedForDisplayOnly() {
        I18n i18n = helper();
        LocaleContextHolder.setLocale(Locale.forLanguageTag("kn"));
        try {
            assertThat(i18n.status("PENDING")).isEqualTo("ಬಾಕಿಯಿದೆ");
            assertThat(i18n.status("IN_PROGRESS")).isEqualTo("ಪ್ರಗತಿಯಲ್ಲಿದೆ");
            assertThat(i18n.language()).isEqualTo("kn");
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        try {
            assertThat(i18n.status("IN_PROGRESS")).isEqualTo("In progress");
            assertThat(i18n.status("SOMETHING_NEW")).isEqualTo("SOMETHING NEW");
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
    }

    @Test
    void unknownCategoriesAndRemarks_areShownUnchanged() {
        I18n i18n = helper();
        Locale kn = Locale.forLanguageTag("kn");
        assertThat(i18n.category(kn, "Pothole")).isEqualTo("ರಸ್ತೆ ಗುಂಡಿ");
        assertThat(i18n.category(kn, "Some Unusual Hazard")).isEqualTo("Some Unusual Hazard");
        LocaleContextHolder.setLocale(kn);
        try {
            assertThat(i18n.remark("Work started")).isEqualTo("ಕೆಲಸ ಆರಂಭವಾಗಿದೆ");
            assertThat(i18n.remark("Crew dispatched to site")).isEqualTo("Crew dispatched to site");
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
    }
}
