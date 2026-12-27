package com.washukorean.community.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import java.util.Map;

@RestController
@RequestMapping("/api/users/email-verification")
public class EmailVerificationController {

    private final EmailVerificationService verificationService;

    public EmailVerificationController(EmailVerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @PostMapping("/code")
    public ResponseEntity<Map<String, Object>> sendCode(@Valid @RequestBody EmailRequest request) {
        return respond(verificationService.sendCode(request.email()));
    }

    static ResponseEntity<Map<String, Object>> respond(EmailVerificationService.Result result) {
        return switch (result) {
            case ALREADY_REGISTERED -> message(HttpStatus.CONFLICT, "An account with this email already exists.");
            case SENT -> message(HttpStatus.OK, "Check your WashU inbox for a six-digit code.");
            case VERIFIED -> ResponseEntity.ok(Map.of("message", "WashU email verified.", "verified", true));
            case INELIGIBLE -> message(HttpStatus.BAD_REQUEST, "Use your @wustl.edu email for this affiliation.");
            case RATE_LIMITED -> message(HttpStatus.TOO_MANY_REQUESTS,
                    "A code was sent recently or you reached the hourly limit. Use your latest code or try again later.");
            case NO_CODE -> message(HttpStatus.BAD_REQUEST, "Request a verification code first.");
            case EXPIRED -> message(HttpStatus.BAD_REQUEST, "That code expired. Request another code.");
            case WRONG_CODE -> message(HttpStatus.BAD_REQUEST, "That code is incorrect. Check your email and try again.");
            case ATTEMPTS_EXHAUSTED -> message(HttpStatus.BAD_REQUEST, "Too many incorrect guesses. Request another code.");
        };
    }

    @ExceptionHandler(EmailVerificationService.CodeUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleUnavailable() {
        return message(HttpStatus.SERVICE_UNAVAILABLE, "Could not send or check a code. Try again later.");
    }

    private static ResponseEntity<Map<String, Object>> message(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    public record EmailRequest(@Email @NotBlank String email) {
    }
}
