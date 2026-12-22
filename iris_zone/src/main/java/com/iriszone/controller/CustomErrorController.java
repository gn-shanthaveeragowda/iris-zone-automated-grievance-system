package com.iriszone.controller;

import com.iriszone.i18n.I18n;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class CustomErrorController implements ErrorController {
    private final I18n i18n;

    public CustomErrorController(I18n i18n) {
        this.i18n = i18n;
    }

    @RequestMapping("/error")
    String error(HttpServletRequest request, HttpServletResponse response, Model model) {
        Object attr = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = attr instanceof Integer i ? i : 500;
        response.setStatus(status);
        String message = switch (HttpStatus.resolve(status) == null ? HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.resolve(status)) {
            case NOT_FOUND -> i18n.msg("error.notFound", "The page you were looking for could not be found.");
            case FORBIDDEN -> i18n.msg("error.forbidden", "You do not have permission to view this resource.");
            case METHOD_NOT_ALLOWED, BAD_REQUEST -> i18n.msg("error.badRequest", "That request could not be understood.");
            default -> i18n.msg("error.unexpected", "Something went wrong on our side. Please try again.");
        };
        model.addAttribute("message", message);
        return "error/error";
    }
}
