package com.washukorean.community.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "signup_email_challenges")
class EmailVerificationChallenge {

    private static final Duration VALID_FOR = Duration.ofMinutes(10);
    private static final Duration RESEND_COOLDOWN = Duration.ofMinutes(1);
    private static final Duration SEND_WINDOW = Duration.ofHours(1);
    private static final int MAX_ATTEMPTS = 5;
    private static final int MAX_SENDS_PER_WINDOW = 5;

    @Id
    private String email;

    @Column(length = 64)
    private String codeDigest;

    private Instant sentAt;
    private int attemptsRemaining;
    private Instant sendWindowStartedAt;
    private int sendsInWindow;

    protected EmailVerificationChallenge() {
    }

    boolean maySend(Instant now) {
        boolean cooldownPassed = sentAt == null || !now.isBefore(sentAt.plus(RESEND_COOLDOWN));
        return cooldownPassed && (isNewWindow(now) || sendsInWindow < MAX_SENDS_PER_WINDOW);
    }

    void issue(String digest, Instant now) {
        if (isNewWindow(now)) {
            sendWindowStartedAt = now;
            sendsInWindow = 0;
        }
        sendsInWindow++;
        codeDigest = digest;
        sentAt = now;
        attemptsRemaining = MAX_ATTEMPTS;
    }

    private boolean isNewWindow(Instant now) {
        return sendWindowStartedAt == null || !now.isBefore(sendWindowStartedAt.plus(SEND_WINDOW));
    }

    boolean isExpired(Instant now) {
        return sentAt == null || !now.isBefore(sentAt.plus(VALID_FOR));
    }

    String getCodeDigest() {
        return codeDigest;
    }

    boolean hasAttemptsRemaining() {
        return attemptsRemaining > 0;
    }

    void recordFailedAttempt() {
        attemptsRemaining--;
    }

    void consume() {
        codeDigest = null;
        attemptsRemaining = 0;
    }
}
