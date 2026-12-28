package com.washukorean.community.forum;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.time.Instant;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ForumPostService {
    private static final int PAGE_SIZE = 20;
    private final JdbcTemplate jdbc;
    private final PostContent content;
    private final UploadService uploads;

    public ForumPostService(JdbcTemplate jdbc, PostContent content, UploadService uploads) {
        this.jdbc = jdbc; this.content = content; this.uploads = uploads;
    }

    public record PostSummary(long id, String title, String authorName, Instant createdAt, Instant updatedAt) {}
    public record PostDetail(long id, ForumBoard.BoardSummary board, String title, String content,
                             String contentFormat, List<UploadService.Upload> attachments,
                             String authorName, Instant createdAt, Instant updatedAt, boolean canEdit) {}
    public record PostPage(ForumBoard.BoardSummary board, List<PostSummary> posts, int page,
                           long totalPages, long totalElements, boolean canCreate) {}

    private ForumBoard.BoardSummary board(String slug) {
        return jdbc.query("""
                SELECT id, slug, name_en, name_ko, description_en, description_ko
                FROM forum_boards WHERE slug = ? AND status = 'ACTIVE'
                """, (rs, row) -> new ForumBoard.BoardSummary(rs.getLong("id"), rs.getString("slug"),
                rs.getString("name_en"), rs.getString("name_ko"), rs.getString("description_en"),
                rs.getString("description_ko")), slug).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Long viewerId(Principal principal) {
        if (principal == null) return null;
        return jdbc.query("SELECT id FROM users WHERE email = ? AND account_status = 'ACTIVE'",
                (rs, row) -> rs.getLong("id"), principal.getName()).stream().findFirst().orElse(null);
    }

    private long requireUser(Principal principal) {
        Long id = viewerId(principal);
        if (id == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return id;
    }

    public PostPage list(String slug, int page, Principal principal) {
        if (page < 0 || page > 1_000_000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var board = board(slug);
        long count = jdbc.queryForObject("SELECT count(*) FROM posts WHERE board_id = ? AND status = 'PUBLISHED'",
                Long.class, board.id());
        var posts = jdbc.query("""
                SELECT p.id, p.title, profile.display_name, p.created_at, p.updated_at
                FROM posts p LEFT JOIN public_profiles profile ON profile.user_id = p.author_id
                WHERE p.board_id = ? AND p.status = 'PUBLISHED'
                ORDER BY p.created_at DESC, p.id DESC LIMIT ? OFFSET ?
                """, (rs, row) -> new PostSummary(rs.getLong("id"), rs.getString("title"),
                rs.getString("display_name"), rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()), board.id(), PAGE_SIZE, page * PAGE_SIZE);
        return new PostPage(board, posts, page, (count + PAGE_SIZE - 1) / PAGE_SIZE, count,
                "general".equals(slug) && viewerId(principal) != null);
    }

    public PostDetail get(long id, Principal principal) {
        Long viewer = viewerId(principal);
        return jdbc.query("""
                SELECT p.*, b.slug, b.name_en, b.name_ko, b.description_en, b.description_ko, profile.display_name
                FROM posts p JOIN forum_boards b ON b.id = p.board_id
                LEFT JOIN public_profiles profile ON profile.user_id = p.author_id
                WHERE p.id = ? AND p.status = 'PUBLISHED' AND b.status = 'ACTIVE'
                """, (rs, row) -> new PostDetail(rs.getLong("id"),
                new ForumBoard.BoardSummary(rs.getLong("board_id"), rs.getString("slug"),
                        rs.getString("name_en"), rs.getString("name_ko"),
                        rs.getString("description_en"), rs.getString("description_ko")),
                rs.getString("title"), rs.getString("content"),
                "HTML".equals(rs.getString("content_format")) ? "HTML" : "TEXT", uploads.attachments(id),
                rs.getString("display_name"),
                rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant(),
                viewer != null && viewer == rs.getLong("author_id") && "general".equals(rs.getString("slug"))),
                id).stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public long create(String slug, ForumPostController.PostInput input, Principal principal) {
        long author = requireUser(principal);
        var board = board(slug);
        // Announcement publishing waits for role-based moderation.
        if (!"general".equals(slug)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var clean = content.clean(input.content(), input.contentFormat(), !input.attachmentIds().isEmpty());
        long id = jdbc.queryForObject("""
                INSERT INTO posts (board_id, author_id, title, content, content_format, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, 'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id
                """, Long.class, board.id(), author, input.title().strip(), clean.content(), clean.format());
        uploads.bind(id, principal, clean.images(), input.attachmentIds());
        return id;
    }

    private void checkOwner(long id, Principal principal) {
        long author = requireUser(principal);
        var owner = jdbc.query("""
                SELECT p.author_id, b.slug FROM posts p JOIN forum_boards b ON b.id = p.board_id
                WHERE p.id = ? AND p.status = 'PUBLISHED' AND b.status = 'ACTIVE' FOR UPDATE OF p
                """, (rs, row) -> new Object[]{rs.getLong("author_id"), rs.getString("slug")}, id)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!Long.valueOf(author).equals(owner[0]) || !"general".equals(owner[1])) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @Transactional
    public void update(long id, ForumPostController.PostInput input, Principal principal) {
        checkOwner(id, principal);
        var clean = content.clean(input.content(), input.contentFormat(), !input.attachmentIds().isEmpty());
        uploads.bind(id, principal, clean.images(), input.attachmentIds());
        jdbc.update("UPDATE posts SET title = ?, content = ?, content_format = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                input.title().strip(), clean.content(), clean.format(), id);
    }

    @Transactional
    public void delete(long id, Principal principal) {
        checkOwner(id, principal);
        jdbc.update("UPDATE posts SET status = 'DELETED', updated_at = CURRENT_TIMESTAMP WHERE id = ?", id);
    }
}
