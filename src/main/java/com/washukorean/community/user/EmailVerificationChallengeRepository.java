package com.washukorean.community.user;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

interface EmailVerificationChallengeRepository extends JpaRepository<EmailVerificationChallenge, String> {
    @Modifying
    @Query(value = """
            INSERT INTO signup_email_challenges (email, attempts_remaining, sends_in_window)
            VALUES (:email, 0, 0) ON CONFLICT (email) DO NOTHING
            """, nativeQuery = true)
    void ensureRow(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmailVerificationChallenge> findByEmail(String email);
}
