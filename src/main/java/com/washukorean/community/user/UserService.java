package com.washukorean.community.user;

import java.util.Locale;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final EmailVerificationService verification;
    private final UserProfileRepository profiles;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, EmailVerificationService verification,
                       UserProfileRepository profiles) {
        this.profiles = profiles;
        this.verification = verification;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(noRollbackFor = InvalidCodeException.class)
    public Long register(String email, String rawPassword, Affiliation affiliation, String code, String displayName) {
        PasswordPolicy.validate(rawPassword, email);
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (affiliation != Affiliation.COMMUNITY_MEMBER
                && !User.hasWashuEmail(normalizedEmail)) {
            throw new InvalidAffiliationEmailException();
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new InvalidCodeException(EmailVerificationService.Result.ALREADY_REGISTERED);
        }

        if (affiliation != Affiliation.COMMUNITY_MEMBER) {
            if (code == null || !code.matches("[0-9]{6}")) {
                throw new InvalidCodeException(EmailVerificationService.Result.NO_CODE);
            }
            var result = verification.verifyCode(normalizedEmail, code);
            if (result != EmailVerificationService.Result.VERIFIED) {
                throw new InvalidCodeException(result);
            }
        }

        String passwordHash = passwordEncoder.encode(rawPassword);
        User user = new User(normalizedEmail, passwordHash, affiliation);
        if (affiliation != Affiliation.COMMUNITY_MEMBER) {
            user.markWashuEmailVerified(Instant.now());
        }
        userRepository.save(user);
        profiles.save(new UserProfile(user, displayName.strip()));
        return user.getId();
    }

    @Transactional
    public void saveAcademicDetails(long userId, String program, Integer graduationMonth, Integer graduationYear) {
        profiles.findById(userId).orElseThrow().setAcademicDetails(program, graduationMonth, graduationYear);
    }

    static class InvalidCodeException extends RuntimeException {
        final EmailVerificationService.Result result;

        InvalidCodeException(EmailVerificationService.Result result) {
            this.result = result;
        }
    }

    public static class InvalidAffiliationEmailException extends RuntimeException {
        public InvalidAffiliationEmailException() {
            super("Use your @wustl.edu email for this affiliation.");
        }
    }
}