package com.iriszone.exception;

import com.iriszone.i18n.I18n;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final I18n i18n;

    public GlobalExceptionHandler(I18n i18n) {
        this.i18n = i18n;
    }

    @ExceptionHandler(AppException.class)
    String applicationError(AppException exception, Model model, HttpServletResponse response) {
        log.warn("Request could not be completed: {}", exception.getMessage());
        String key = exception.getMessageKey();
        response.setStatus(key != null && key.startsWith("ai.verification.")
                ? HttpServletResponse.SC_SERVICE_UNAVAILABLE : HttpServletResponse.SC_BAD_REQUEST);
        model.addAttribute("message", key == null ? exception.getMessage()
                : i18n.msg(key, exception.getMessage(), exception.getMessageArgs()));
        return "error/error";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    String uploadTooLarge(MaxUploadSizeExceededException exception, Model model, HttpServletResponse response) {
        log.warn("Uploaded image exceeded the configured size limit");
        response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        model.addAttribute("message", i18n.msg("upload.tooLarge", "The image is too large (limit 10 MB). Please retake it at a lower resolution."));
        return "error/error";
    }

    @ExceptionHandler(DataAccessException.class)
    String databaseError(DataAccessException exception, Model model, HttpServletResponse response) {
        log.error("Database operation failed", exception);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        model.addAttribute("message", i18n.msg("error.database", "A database operation failed. Please try again in a moment."));
        return "error/error";
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<Void> missingResource(NoResourceFoundException exception) {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(AccessDeniedException.class)
    void accessDenied(AccessDeniedException exception) {
        throw exception; // let Spring Security render /access-denied
    }

    @ExceptionHandler(Exception.class)
    String unexpectedError(Exception exception, Model model, HttpServletResponse response) {
        log.error("Unexpected request failure", exception);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        model.addAttribute("message", i18n.msg("error.unexpected", "Something went wrong on our side. Please try again."));
        return "error/error";
    }
}
