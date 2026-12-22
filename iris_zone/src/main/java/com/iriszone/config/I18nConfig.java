package com.iriszone.config;

import com.iriszone.i18n.IrisLocaleResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * English / Kannada support. The selected language is stored in a cookie by
 * {@link IrisLocaleResolver}; visiting any page with {@code ?lang=en} or {@code ?lang=kn}
 * switches language and redirects to the same page without the parameter.
 * (Separate from WebConfig so the upload resource handlers there stay untouched.)
 */
@Configuration
public class I18nConfig implements WebMvcConfigurer {

    @Bean
    public LocaleResolver localeResolver() {
        return new IrisLocaleResolver();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                String lang = request.getParameter("lang");
                if (!"GET".equalsIgnoreCase(request.getMethod()) || !IrisLocaleResolver.isSupported(lang)) {
                    return true;
                }
                new IrisLocaleResolver().setLocale(request, response, IrisLocaleResolver.toLocale(lang));
                UriComponentsBuilder target = UriComponentsBuilder.newInstance().path(request.getRequestURI().replaceAll("^/+", "/"));
                request.getParameterMap().forEach((name, values) -> {
                    if (!"lang".equals(name)) {
                        for (String value : values) target.queryParam(name, value);
                    }
                });
                response.sendRedirect(target.build().encode().toUriString());
                return false;
            }
        });
    }
}
