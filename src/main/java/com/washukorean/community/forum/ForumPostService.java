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

    public record PostSummary(long id, String title, String authorName, long authorId, Instant createdAt, Instant updatedAt, String flair) {}
    public record PostDetail(long id, ForumBoard.BoardSummary board, String title, String content,
                             String contentFormat, List<UploadService.Upload> attachments,
                             String authorName, long authorId, Instant createdAt, Instant updatedAt, boolean canEdit, boolean canDelete, String flair, List<String> allowedFlairs) {}
    public record PostPage(ForumBoard.BoardSummary board, List<PostSummary> posts, int page,
                           long totalPages, long totalElements, boolean canCreate, List<String> allowedFlairs) {}

    private ForumBoard.BoardSummary board(String slug) {
        if ("all".equals(slug)) return new ForumBoard.BoardSummary(0L, "all", "All posts", "전체글", "", "");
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

    private boolean admin(Principal principal) {
        return principal != null && Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM users WHERE email = ? AND account_status = 'ACTIVE' AND role IN ('ADMIN','SUPER_ADMIN'))",
                Boolean.class, principal.getName()));
    }

    private List<String> allowed(Principal principal) {
        if (viewerId(principal) == null || blocked(principal)) return List.of();
        return jdbc.query("SELECT f.code FROM forum_flairs f JOIN forum_boards b ON b.id=f.board_id WHERE b.status='ACTIVE' AND (NOT f.admin_only OR ?) AND (b.slug <> 'announcements' OR ?) ORDER BY f.code", (rs,n)->rs.getString(1),admin(principal),admin(principal));
    }
    private boolean blocked(Principal principal) {
        return principal != null && Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM users WHERE email=? AND blocked_until>CURRENT_TIMESTAMP)",Boolean.class,principal.getName()));
    }
    private void requireFlair(String flair, Principal principal) {
        if (!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM forum_flairs WHERE code=?)",Boolean.class,flair))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (!allowed(principal).contains(flair)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    private String flairBoard(String flair) {
        return jdbc.query("SELECT b.slug FROM forum_flairs f JOIN forum_boards b ON b.id=f.board_id WHERE f.code=?",(rs,n)->rs.getString(1),flair).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST));
    }

    public PostPage list(String slug, int page, String flair, Principal principal) {
        if (page < 0 || page > 1_000_000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var board = board(slug);
        String where = " FROM posts p JOIN forum_boards b ON b.id = p.board_id WHERE p.status = 'PUBLISHED' AND b.status = 'ACTIVE'";

        var args = new java.util.ArrayList<Object>();
        if (!"all".equals(slug)) { where += " AND b.slug = ?"; args.add(slug); }
        if (flair != null && !Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM forum_flairs WHERE code=?)",Boolean.class,flair))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (flair != null) { where += " AND p.flair = ?"; args.add(flair); }
        long count = jdbc.queryForObject("SELECT count(*)" + where, Long.class, args.toArray());
        args.add(PAGE_SIZE); args.add(page * PAGE_SIZE);
        var posts = jdbc.query("SELECT p.*, (SELECT display_name FROM public_profiles WHERE user_id = p.author_id) AS display_name" + where
                + " ORDER BY p.created_at DESC, p.id DESC LIMIT ? OFFSET ?",
                (rs, row) -> new PostSummary(rs.getLong("id"), rs.getString("title"), rs.getString("display_name"), rs.getLong("author_id"),
                        rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant(),
                        rs.getString("flair")), args.toArray());
        return new PostPage(board, posts, page, (count + PAGE_SIZE - 1) / PAGE_SIZE, count,
                viewerId(principal) != null && !blocked(principal) && (!"announcements".equals(slug) || admin(principal)), allowed(principal));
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
                rs.getString("display_name"), rs.getLong("author_id"),
                rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant(),
                viewer != null && viewer == rs.getLong("author_id") && allowed(principal).contains(rs.getString("flair")),
                viewer != null && (viewer == rs.getLong("author_id") || admin(principal)),
                rs.getString("flair"), allowed(principal)),
                id).stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public long create(String slug, ForumPostController.PostInput input, Principal principal) {
        long author = requireUser(principal);
        board(slug);
        String flair = input.flair() != null ? input.flair() : ("announcements".equals(slug) ? "ANNOUNCEMENT" : "GENERAL");
        requireFlair(flair, principal);
        var board = board(flairBoard(flair));
        if (!"all".equals(slug) && !slug.equals(board.slug())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var clean = content.clean(input.content(), input.contentFormat(), !input.attachmentIds().isEmpty());
        long id = jdbc.queryForObject("""
                INSERT INTO posts (board_id, author_id, title, content, content_format, flair, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, 'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id
                """, Long.class, board.id(), author, input.title().strip(), clean.content(), clean.format(), flair);
        uploads.bind(id, principal, clean.images(), input.attachmentIds());
        return id;
    }

    private String checkOwner(long id, Principal principal, boolean deleting) {
        long author = requireUser(principal);
        var owner = jdbc.query("""
                SELECT p.author_id, p.flair FROM posts p JOIN forum_boards b ON b.id = p.board_id
                WHERE p.id = ? AND p.status = 'PUBLISHED' AND b.status = 'ACTIVE' FOR UPDATE OF p
                """, (rs, row) -> new Object[]{rs.getLong("author_id"), rs.getString("flair")}, id)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!Long.valueOf(author).equals(owner[0]) && !(deleting && admin(principal))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        String flair = (String) owner[1];
        if (!deleting) requireFlair(flair, principal);
        return flair;
    }

    @Transactional
    public void update(long id, ForumPostController.PostInput input, Principal principal) {
        String previous = checkOwner(id, principal, false);
        String flair = input.flair() == null ? previous : input.flair();
        requireFlair(flair, principal);
        var destination = board(flairBoard(flair));
        var clean = content.clean(input.content(), input.contentFormat(), !input.attachmentIds().isEmpty());
        uploads.bind(id, principal, clean.images(), input.attachmentIds());
        jdbc.update("UPDATE posts SET title = ?, content = ?, content_format = ?, flair = ?, board_id = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                input.title().strip(), clean.content(), clean.format(), flair, destination.id(), id);
    }

    @Transactional
    public void delete(long id, Principal principal) {
        checkOwner(id, principal, true);
        jdbc.update("UPDATE posts SET status = 'DELETED', deleted_at = CURRENT_TIMESTAMP, deleted_by = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", requireUser(principal), id);
    }
}
