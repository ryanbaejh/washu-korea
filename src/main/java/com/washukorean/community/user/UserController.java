package com.washukorean.community.user;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.security.Principal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    private final UserRepository userRepository;

    public UserController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(@Valid @RequestBody RegistrationRequest request, HttpSession session) {
        long userId = userService.register(request.email(), request.password(), request.affiliation(),
                request.code(), request.displayName());
        session.removeAttribute(PROFILE_STEP);
        if (request.affiliation() == Affiliation.COMMUNITY_MEMBER) {
            return Map.of();
        }
        var step = new ProfileStep(userId, UUID.randomUUID(), Instant.now().plus(Duration.ofMinutes(30)));
        session.setAttribute(PROFILE_STEP, step);
        return Map.of("profileStep", step.token().toString());
    }

    public record RegistrationRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            @NotNull Affiliation affiliation,
            String code,
            @NotBlank @Size(max = 60) String displayName
    ) {}

    private static final String PROFILE_STEP = "signupProfileStep";

    private record ProfileStep(long userId, UUID token, Instant expiresAt) {}

    public record AcademicDetails(@NotNull UUID token, @Size(max = 120) String program,
                                  @Min(1) @Max(12) Integer graduationMonth,
                                  @Min(1000) @Max(9999) Integer graduationYear) {}

    @PostMapping("/registration-profile")
    public ResponseEntity<Void> finishProfile(@Valid @RequestBody AcademicDetails details, HttpSession session) {
        var step = (ProfileStep) session.getAttribute(PROFILE_STEP);
        if (step == null || !step.token().equals(details.token()) || !Instant.now().isBefore(step.expiresAt())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        userService.saveAcademicDetails(step.userId(), details.program(), details.graduationMonth(), details.graduationYear());
        session.removeAttribute(PROFILE_STEP);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(PasswordPolicy.InvalidPassword.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> invalidPassword(PasswordPolicy.InvalidPassword e) { return Map.of("message",e.getMessage()); }

    @ExceptionHandler(UserService.InvalidCodeException.class)
    public org.springframework.http.ResponseEntity<Map<String, Object>> handleRegistrationFailure(
            UserService.InvalidCodeException exception) {
        return EmailVerificationController.respond(exception.result);
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/me/profile")
    public OwnProfile ownProfile(Principal principal, jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return userRepository.findOwnProfile(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @GetMapping("/me")
    public Map<String, Object> currentUser(Principal principal) {
        User account = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return Map.of("email", account.getEmail(),
                "washuEmailVerified", account.isWashuEmailVerified(),
                "canVerifyWashuEmail", account.canVerifyWashuEmail());
    }

    @ExceptionHandler(UserService.InvalidAffiliationEmailException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleInvalidAffiliationEmail(
            UserService.InvalidAffiliationEmailException exception) {
        return Map.of("message", exception.getMessage());
    }
}
