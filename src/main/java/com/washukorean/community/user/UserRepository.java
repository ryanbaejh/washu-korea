package com.washukorean.community.user;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    @org.springframework.data.jpa.repository.Query("""
            select new com.washukorean.community.user.OwnProfile(
                u.email, u.affiliation, p.displayName, p.majorOrProgram, p.graduationMonth, p.graduationYear,
                p.phoneNumber, p.showEmail, p.showAffiliation, p.showProgram, p.showGraduation, p.showPhone)
            from User u left join UserProfile p on p.user = u
            where u.email = :email and u.accountStatus = 'ACTIVE'
            """)
    Optional<OwnProfile> findOwnProfile(String email);

    Optional<User> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findLockedByEmail(String email);
    boolean existsByEmail(String email);
}
