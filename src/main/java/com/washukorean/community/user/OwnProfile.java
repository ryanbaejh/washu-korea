package com.washukorean.community.user;

public record OwnProfile(String email, Affiliation affiliation, String displayName,
                         String program, Integer graduationMonth, Integer graduationYear,
                         String phoneNumber, Boolean showEmail, Boolean showAffiliation,
                         Boolean showProgram, Boolean showGraduation, Boolean showPhone) {}
