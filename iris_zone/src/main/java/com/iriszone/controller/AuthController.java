package com.iriszone.controller;

import com.iriszone.dto.PasswordResetRequest;
import com.iriszone.entity.Admin;
import com.iriszone.repository.AdminRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Controller
public class AuthController {
    private final AdminRepository admins;
    private final PasswordEncoder encoder;

    @Value("${app.admin.recovery-code}")
    private String recoveryCode;

    public AuthController(AdminRepository admins, PasswordEncoder encoder) {
        this.admins = admins;
        this.encoder = encoder;
    }

    @GetMapping({"/login", "/councillor/login"})
    String councillor(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return "councillor/login";
    }

    @GetMapping("/admin/login")
    String admin() {
        return "admin/login";
    }

    // ---------------------------------------------------------------- admin forgot password
    // Councillors are never covered here: the admin resets a councillor's password directly
    // through the existing edit-councillor form. This flow is for the one admin account only,
    // and intentionally does not use email (this app has no SMTP integration) — it uses a
    // separate recovery secret set via the ADMIN_RECOVERY_CODE environment variable instead.

    @GetMapping("/admin/forgot-password")
    String forgotPasswordForm(Model model) {
        if (!model.containsAttribute("request")) {
            model.addAttribute("request", new PasswordResetRequest());
        }
        model.addAttribute("recoveryConfigured", recoveryCode != null && !recoveryCode.isBlank());
        return "admin/forgot-password";
    }

    @PostMapping("/admin/forgot-password")
    String resetPassword(@Valid @ModelAttribute("request") PasswordResetRequest request,
                          BindingResult errors, Model model) {
        boolean configured = recoveryCode != null && !recoveryCode.isBlank();
        model.addAttribute("recoveryConfigured", configured);

        if (!configured) {
            // Nothing to check the submitted code against — reject outright rather than
            // silently comparing against an empty string, which would make an empty
            // submission "succeed".
            errors.reject("admin.recovery.notConfigured", "Password recovery isn't configured for this deployment. Contact whoever manages the server.");
        } else if (!errors.hasFieldErrors("recoveryCode") && !constantTimeEquals(request.getRecoveryCode(), recoveryCode)) {
            // Generic message — never confirm or deny whether a different part of the
            // submission was the problem.
            errors.rejectValue("recoveryCode", "admin.recovery.incorrect", "Incorrect recovery code");
        }

        if (!errors.hasFieldErrors("newPassword") && !errors.hasFieldErrors("confirmPassword")
                && !request.getNewPassword().equals(request.getConfirmPassword())) {
            errors.rejectValue("confirmPassword", "admin.password.mismatch", "Passwords do not match");
        }

        if (errors.hasErrors()) {
            return "admin/forgot-password";
        }

        Admin admin = admins.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No admin account exists"));
        admin.setPassword(encoder.encode(request.getNewPassword()));
        admins.save(admin);

        return "redirect:/admin/login?reset";
    }

    /** Avoids leaking, via response-time differences, how many leading characters of the recovery code were correct. */
    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
