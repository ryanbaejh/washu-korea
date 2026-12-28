package com.washukorean.community.forum;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ForumBoardInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public ForumBoardInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        addBoard("announcements", "Announcements", "공지사항",
                "Important news and updates for the WashU Korean community.",
                "WashU 한인 커뮤니티의 주요 소식과 공지사항입니다.", 10);
        addBoard("general", "General Discussion", "자유게시판",
                "Ask questions, share information, and talk with the community.",
                "궁금한 점을 질문하고, 정보를 나누고, 자유롭게 이야기하는 공간입니다.", 20);
        jdbc.update("UPDATE posts SET flair = CASE WHEN board_id = (SELECT id FROM forum_boards WHERE slug = 'announcements') THEN 'ANNOUNCEMENT' ELSE 'GENERAL' END WHERE flair IS NULL");
        jdbc.execute("ALTER TABLE posts ALTER COLUMN flair SET DEFAULT 'GENERAL'");
        jdbc.execute("ALTER TABLE posts ALTER COLUMN flair SET NOT NULL");
        jdbc.execute("CREATE INDEX IF NOT EXISTS posts_flair_feed ON posts (flair, status, created_at, id)");
    }

    private void addBoard(String slug, String nameEn, String nameKo,
                          String descriptionEn, String descriptionKo, int displayOrder) {
        // PostgreSQL's conflict handling also makes concurrent application starts safe.
        // Existing names, order, and hidden/archived status are never reset on restart.
        jdbc.update("""
                INSERT INTO forum_boards
                    (slug, name_en, name_ko, description_en, description_ko,
                     display_order, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                ON CONFLICT (slug) DO NOTHING
                """, slug, nameEn, nameKo, descriptionEn, descriptionKo, displayOrder);
    }
}
