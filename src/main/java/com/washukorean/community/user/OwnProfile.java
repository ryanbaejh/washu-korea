package com.washukorean.community.user;

public record OwnProfile(String email, Affiliation affiliation, String displayName,
                         String program, Integer graduationMonth, Integer graduationYear) {}
