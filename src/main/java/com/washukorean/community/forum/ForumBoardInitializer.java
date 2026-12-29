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
        addBoard("housing", "Housing", "하우징", "Find housing, sublets, and roommates.", "집, 서브렛, 룸메이트를 찾는 공간입니다.", 30);
        addBoard("marketplace", "Marketplace", "중고장터", "Buy, sell, and give away items within the community.", "중고 물품을 사고팔거나 나누는 공간입니다.", 40);
        addBoard("rideshare", "Rideshare", "라이드셰어", "Offer a ride or find someone to travel with.", "차량을 함께 이용하거나 동행을 찾는 공간입니다.", 50);
        jdbc.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS blocked_until TIMESTAMPTZ");
        jdbc.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS block_reason VARCHAR(500)");
        jdbc.execute("ALTER TABLE posts ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ");
        jdbc.execute("ALTER TABLE posts ADD COLUMN IF NOT EXISTS deleted_by BIGINT REFERENCES users(id)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS forum_flairs (code VARCHAR(30) PRIMARY KEY, name_en VARCHAR(60) NOT NULL, name_ko VARCHAR(60) NOT NULL, board_id BIGINT NOT NULL REFERENCES forum_boards(id), admin_only BOOLEAN NOT NULL DEFAULT false)");
        for (var flair : PostFlair.values()) jdbc.update("INSERT INTO forum_flairs (code,name_en,name_ko,board_id,admin_only) SELECT ?,?,?,id,? FROM forum_boards WHERE slug=? ON CONFLICT DO NOTHING", flair.name(),flair.nameEn,flair.nameKo,flair == PostFlair.ANNOUNCEMENT,flair.boardSlug());
        addFlair("ROOMMATE", "Roommate", "룸메이트", "housing");
        addFlair("SUBLET", "Sublet", "서브렛", "housing");
        addFlair("HOUSING_WANTED", "Housing wanted", "집 구해요", "housing");
        addFlair("HOUSING_AVAILABLE", "Housing available", "집 있어요", "housing");
        addFlair("SELLING", "Selling", "팝니다", "marketplace");
        addFlair("BUYING", "Buying", "삽니다", "marketplace");
        addFlair("GIVEAWAY", "Giveaway", "무료 나눔", "marketplace");
        addFlair("RIDE_OFFER", "Offering a ride", "차량 제공", "rideshare");
        addFlair("RIDE_REQUEST", "Looking for a ride", "차량 구함", "rideshare");
        jdbc.execute("CREATE TABLE IF NOT EXISTS comments (id BIGSERIAL PRIMARY KEY, post_id BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE, author_id BIGINT NOT NULL REFERENCES users(id), content TEXT NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, deleted_at TIMESTAMPTZ, deleted_by BIGINT REFERENCES users(id))");
        jdbc.execute("CREATE INDEX IF NOT EXISTS comments_post_feed ON comments(post_id,created_at,id)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS admin_audit (id BIGSERIAL PRIMARY KEY, actor_id BIGINT NOT NULL REFERENCES users(id), action VARCHAR(60) NOT NULL, target_id BIGINT NOT NULL, detail TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP)");
        jdbc.update("UPDATE posts SET deleted_at=updated_at WHERE status='DELETED' AND deleted_at IS NULL");
        jdbc.update("UPDATE posts SET flair = CASE WHEN board_id = (SELECT id FROM forum_boards WHERE slug = 'announcements') THEN 'ANNOUNCEMENT' ELSE 'GENERAL' END WHERE flair IS NULL");
        jdbc.execute("ALTER TABLE posts ALTER COLUMN flair SET DEFAULT 'GENERAL'");
        jdbc.execute("ALTER TABLE posts ALTER COLUMN flair SET NOT NULL");
        jdbc.execute("CREATE INDEX IF NOT EXISTS posts_flair_feed ON posts (flair, status, created_at, id)");
    }

    private void addFlair(String code, String en, String ko, String board) {
        jdbc.update("INSERT INTO forum_flairs(code,name_en,name_ko,board_id) SELECT ?,?,?,id FROM forum_boards WHERE slug=? ON CONFLICT DO NOTHING",code,en,ko,board);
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
