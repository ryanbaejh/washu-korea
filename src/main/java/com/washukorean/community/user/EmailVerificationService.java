package com.washukorean.community.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class EmailVerificationService {

    public enum Result {
        ALREADY_REGISTERED, SENT, VERIFIED, INELIGIBLE, RATE_LIMITED, NO_CODE, EXPIRED, WRONG_CODE, ATTEMPTS_EXHAUSTED
    }

    private final UserRepository userRepository;
    private final EmailVerificationChallengeRepository challengeRepository;
    private final VerificationEmailSender emailSender;
    private final String secret;
    private final SecureRandom random = new SecureRandom();

    public EmailVerificationService(UserRepository userRepository,
                                    EmailVerificationChallengeRepository challengeRepository,
                                    VerificationEmailSender emailSender,
                                    @Value("${WASHU_VERIFICATION_SECRET:}") String secret) {
        this.userRepository = userRepository;
        this.challengeRepository = challengeRepository;
        this.emailSender = emailSender;
        this.secret = secret;
    }

    @Transactional
    public Result sendCode(String email) {
        email = email.trim().toLowerCase(Locale.ROOT);
        if (!User.hasWashuEmail(email)) {
            return Result.INELIGIBLE;
        }
        if (userRepository.existsByEmail(email)) {
            return Result.ALREADY_REGISTERED;
        }
        challengeRepository.ensureRow(email);
        EmailVerificationChallenge challenge = challengeRepository.findByEmail(email).orElseThrow();
        Instant now = Instant.now();
        if (!challenge.maySend(now)) {
            return Result.RATE_LIMITED;
        }

        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        challenge.issue(HexFormat.of().formatHex(digest(email, code)), now);
        challengeRepository.saveAndFlush(challenge);
        try {
            emailSender.sendVerificationCode(email, code);
        } catch (MailException exception) {
            // The transaction rolls back so a failed delivery does not replace a usable code.
            throw new CodeUnavailableException(exception);
        }
        return Result.SENT;
    }

    @Transactional
    public Result verifyCode(String email, String code) {
        EmailVerificationChallenge challenge = challengeRepository.findByEmail(email).orElse(null);
        if (challenge == null || challenge.getCodeDigest() == null) {
            return Result.NO_CODE;
        }

        Instant now = Instant.now();
        if (challenge.isExpired(now)) {
            return Result.EXPIRED;
        }
        if (!challenge.hasAttemptsRemaining()) {
            return Result.ATTEMPTS_EXHAUSTED;
        }

        byte[] expected = HexFormat.of().parseHex(challenge.getCodeDigest());
        if (!MessageDigest.isEqual(expected, digest(email, code))) {
            challenge.recordFailedAttempt();
            return challenge.hasAttemptsRemaining() ? Result.WRONG_CODE : Result.ATTEMPTS_EXHAUSTED;
        }

        challenge.consume();
        return Result.VERIFIED;
    }

    private byte[] digest(String email, String code) {
        if (secret.isBlank()) {
            throw new CodeUnavailableException(null);
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String value = email + ":" + code;
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not protect the verification code", exception);
        }
    }

    static class CodeUnavailableException extends RuntimeException {
        CodeUnavailableException(Throwable cause) {
            super("Email verification is temporarily unavailable.", cause);
        }
    }
}
