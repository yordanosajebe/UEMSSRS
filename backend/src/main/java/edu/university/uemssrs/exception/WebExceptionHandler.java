package edu.university.uemssrs.exception;

import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Centralized HTML error view handler for Thymeleaf web controllers.
 */
@ControllerAdvice(basePackages = "edu.university.uemssrs.controller.web")
public class WebExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(WebExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public String handleNotFound(
            ResourceNotFoundException exception,
            HttpServletResponse response,
            Model model) {

        logger.warn("Web resource not found: {}", exception.getMessage());
        return renderError(
                response,
                model,
                HttpStatus.NOT_FOUND,
                "Page or Resource Not Found",
                exception.getMessage() != null
                        ? exception.getMessage()
                        : "The requested record could not be found."
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccessDenied(
            AccessDeniedException exception,
            HttpServletResponse response,
            Model model) {

        logger.warn("Web access denied: {}", exception.getMessage());
        return renderError(
                response,
                model,
                HttpStatus.FORBIDDEN,
                "Access Denied",
                "You do not have permission to view or modify this resource."
        );
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentTypeMismatchException.class})
    public String handleBadRequest(
            Exception exception,
            HttpServletResponse response,
            Model model) {

        logger.warn("Web bad request: {}", exception.getMessage());
        return renderError(
                response,
                model,
                HttpStatus.BAD_REQUEST,
                "Invalid Request",
                "The submitted request parameters were invalid."
        );
    }

    @ExceptionHandler(Exception.class)
    public String handleUnexpected(
            Exception exception,
            HttpServletResponse response,
            Model model) {

        logger.error("Unexpected web controller error:", exception);
        return renderError(
                response,
                model,
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Something Went Wrong",
                "An unexpected error occurred while processing your request."
        );
    }

    private String renderError(
            HttpServletResponse response,
            Model model,
            HttpStatus status,
            String heading,
            String message) {

        response.setStatus(status.value());
        model.addAttribute("statusCode", status.value());
        model.addAttribute("statusText", status.getReasonPhrase());
        model.addAttribute("errorHeading", heading);
        model.addAttribute("errorMessage", message);
        return "error/error";
    }
}
