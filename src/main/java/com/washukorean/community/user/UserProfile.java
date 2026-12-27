package com.washukorean.community.user;

import jakarta.persistence.*;

@Entity
@Table(name = "public_profiles")
class UserProfile {
    @Id
    private Long userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 60)
    private String displayName;

    @Column(length = 120)
    private String majorOrProgram;

    private Integer graduationMonth;
    private Integer graduationYear;

    protected UserProfile() {}

    UserProfile(User user, String displayName) {
        this.user = user;
        this.displayName = displayName;
    }

    void setAcademicDetails(String program, Integer graduationMonth, Integer graduationYear) {
        this.majorOrProgram = program == null || program.isBlank() ? null : program.strip();
        this.graduationMonth = graduationMonth;
        this.graduationYear = graduationYear;
    }
}
