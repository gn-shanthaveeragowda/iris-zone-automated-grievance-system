package com.iriszone.config;

import com.iriszone.repository.AdminRepository;
import com.iriszone.repository.CouncillorRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(AdminRepository admins, CouncillorRepository councillors) {
        return username -> admins.findByEmailIgnoreCase(username)
                .map(a -> (org.springframework.security.core.userdetails.UserDetails) new User(a.getEmail(), a.getPassword(),
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .or(() -> councillors.findByEmailIgnoreCase(username)
                        .filter(c -> c.isActive())
                        .map(c -> new User(c.getEmail(), c.getPassword(),
                                List.of(new SimpleGrantedAuthority("ROLE_COUNCILLOR")))))
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity h) throws Exception {
        AuthenticationFailureHandler failure = (req, res, exception) ->
                res.sendRedirect(req.getContextPath()
                        + ("admin".equals(req.getParameter("portal")) ? "/admin/login?error" : "/councillor/login?error"));

        AuthenticationSuccessHandler success = (req, res, auth) -> {
            boolean isAdmin = auth.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_ADMIN"));
            boolean requestedAdminPortal = "admin".equals(req.getParameter("portal"));
            if (isAdmin != requestedAdminPortal) {
                // Credentials were valid, but for the OTHER portal — e.g. an admin's email/
                // password submitted on the councillor login form. Authenticating here would
                // silently log an admin into the councillor login page (or vice versa). Treat
                // this exactly like a failed login: drop the session and send them back with
                // a generic error, never revealing that the credentials belonged to a
                // different account type.
                new SecurityContextLogoutHandler().logout(req, res, auth);
                res.sendRedirect(req.getContextPath()
                        + (requestedAdminPortal ? "/admin/login?error" : "/councillor/login?error"));
                return;
            }
            res.sendRedirect(req.getContextPath() + (isAdmin ? "/admin/dashboard" : "/councillor/dashboard"));
        };

        h.authorizeHttpRequests(a -> a
                        .requestMatchers("/", "/aboutus", "/feedback", "/complaint", "/complaint/**",
                                "/track", "/track/**", "/css/**", "/js/**", "/images/**", "/favicon.ico",
                                "/uploads/**", "/login", "/admin/login", "/councillor/login",
                                "/admin/forgot-password",
                                "/access-denied", "/error").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/councillor/**").hasRole("COUNCILLOR")
                        .anyRequest().authenticated())
                .formLogin(f -> f.loginPage("/login").loginProcessingUrl("/login")
                        .successHandler(success).failureHandler(failure).permitAll())
                .logout(l -> l.logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
                        .clearAuthentication(true).invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID").logoutSuccessUrl("/"))
                .exceptionHandling(e -> e
                        .accessDeniedPage("/access-denied")
                        .authenticationEntryPoint((req, res, ex) -> {
                            String uri = req.getRequestURI();
                            res.sendRedirect(req.getContextPath()
                                    + (uri.startsWith(req.getContextPath() + "/admin") ? "/admin/login" : "/councillor/login"));
                        }))
                // Throttles /login, /complaint, /feedback, /track/result before they're
                // processed — protects against brute-force login attempts, complaint spam,
                // and enumeration of complaint-tracking codes.
                .addFilterBefore(new RateLimitFilter(), UsernamePasswordAuthenticationFilter.class)
                .headers(hd -> hd
                        .frameOptions(fo -> fo.sameOrigin())
                        .referrerPolicy(rp -> rp.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        // 'unsafe-inline' is required because the existing templates use inline
                        // <script> (the animated background canvas) and inline onclick handlers
                        // (error pages) and inline <style> blocks (login/feedback pages) — removing
                        // those to run a stricter nonce-based CSP would be a template rewrite, which
                        // is out of scope for a security-only change. Even with 'unsafe-inline', this
                        // still blocks loading scripts/styles/fonts from any origin other than the
                        // two actually used (Google Fonts, unpkg.com for the icon font), blocks
                        // <object>/<embed>, and blocks this site from being framed by another origin.
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; "
                                        + "script-src 'self' 'unsafe-inline' https://unpkg.com; "
                                        + "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; "
                                        + "font-src 'self' https://fonts.gstatic.com; "
                                        + "img-src 'self' data:; "
                                        + "object-src 'none'; "
                                        + "base-uri 'self'; "
                                        + "frame-ancestors 'self'")));
        return h.build();
    }
}
