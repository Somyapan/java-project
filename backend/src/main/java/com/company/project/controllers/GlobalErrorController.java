package com.company.project.controllers;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class GlobalErrorController implements ErrorController {

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object statusCode = request.getAttribute("javax.servlet.error.status_code");
        String message = "Something went wrong.";

        if (statusCode != null) {
            int code = Integer.parseInt(statusCode.toString());
            switch (code) {
                case 404 -> message = "Oops! Page not found.";
                case 500 -> message = "Internal server error. Please try again later.";
                default -> message = "Unexpected error occurred.";
            }
            model.addAttribute("statusCode", code);
        }

        model.addAttribute("message", message);
        return "error"; // renders error.html
    }
}
