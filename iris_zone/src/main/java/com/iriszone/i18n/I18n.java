package com.iriszone.i18n;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Template helper ({@code ${@i18n.status(c.status)}}). It only translates how values are
 * <em>displayed</em>; the stored/internal values (PENDING, IN_PROGRESS, ...) are never changed.
 * Unknown values (for example free text typed by a user) are returned unchanged.
 */
@Component("i18n")
public class I18n {
    private final MessageSource messages;

    public I18n(MessageSource messages) {
        this.messages = messages;
    }

    public Locale locale() {
        return LocaleContextHolder.getLocale();
    }

    public String language() {
        return IrisLocaleResolver.normalize(locale().getLanguage());
    }

    public String msg(String key, String defaultMessage, Object... args) {
        return msg(locale(), key, defaultMessage, args);
    }

    public String msg(Locale locale, String key, String defaultMessage, Object... args) {
        return messages.getMessage(key, args, defaultMessage, locale);
    }

    private String lookup(Locale locale, String prefix, String value) {
        if (value == null) return null;
        return messages.getMessage(prefix + value, null, value, locale);
    }

    /** PENDING / IN_PROGRESS / RESOLVED / REJECTED -> localized label. */
    public String status(Object status) {
        if (status == null) return "";
        String raw = status.toString();
        return messages.getMessage("status." + raw, null, raw.replace('_', ' '), locale());
    }

    /** Same as {@link #status} but for filter options (capitalised English fallback). */
    public String statusOption(Object status) {
        if (status == null) return "";
        String raw = status.toString();
        String lower = raw.replace('_', ' ').toLowerCase(Locale.ROOT);
        String fallback = lower.isEmpty() ? lower : Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
        return messages.getMessage("status." + raw, null, fallback, locale());
    }

    public String severity(String value) {
        return severity(locale(), value);
    }

    public String severity(Locale locale, String value) {
        if (value == null || value.isBlank()) return "—";
        return messages.getMessage("severity." + value.trim().toUpperCase(Locale.ROOT), null, value, locale);
    }

    public String category(String value) {
        return category(locale(), value);
    }

    /** AI category text ("Pothole", "Garbage Dump", PENDING_REVIEW...) -> localized when known. */
    public String category(Locale locale, String value) {
        if (value == null || value.isBlank()) return value;
        String slug = value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return messages.getMessage("category." + slug, null, value, locale);
    }

    /** Built-in timeline remarks ("Submitted", "Work started", "Resolved"); user-typed remarks stay as written. */
    public String remark(String value) {
        if (value == null) return "";
        String slug = value.trim().replace(' ', '_');
        return messages.getMessage("remark." + slug, null, value, locale());
    }

    /** Page-title fragment argument ("Report issue") -> localized title. */
    public String title(String value) {
        if (value == null) return "";
        String slug = value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return messages.getMessage("title." + slug, null, value, locale());
    }

    public String feedbackCategory(String value) {
        if (value == null) return "";
        return messages.getMessage("feedback.category." + value, null, value.replace('_', ' '), locale());
    }

    public String routing(Object value) {
        return value == null ? "" : lookup(locale(), "routing.", value.toString());
    }
}
