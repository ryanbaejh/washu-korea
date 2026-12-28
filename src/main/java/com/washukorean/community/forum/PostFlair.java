package com.washukorean.community.forum;

public enum PostFlair {
    GENERAL("General", "일반"), QUESTION("Question", "질문"), HOUSING("Housing", "주거"),
    CAREER("Career", "취업"), ANNOUNCEMENT("Announcement", "공지");

    public final String nameEn;
    public final String nameKo;
    PostFlair(String en, String ko) { nameEn = en; nameKo = ko; }
    public String boardSlug() { return this == ANNOUNCEMENT ? "announcements" : "general"; }
}
