package com.washukorean.community.forum;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.Principal;
import java.util.*;
import java.util.zip.ZipFile;

@Service
@EnableScheduling
public class UploadService {
    public static final long MAX_BYTES = 10 * 1024 * 1024;
    private static final long USER_QUOTA_BYTES = 100 * 1024 * 1024;
    private final JdbcTemplate jdbc;
    private final Path root;
    public record Upload(String id, String name, String url, long size, boolean image) {}
    public record Download(Path path, String name, String mediaType, boolean image) {}

    public UploadService(JdbcTemplate jdbc, @Value("${community.upload-directory:uploads}") String directory) {
        this.jdbc = jdbc;
        root = Path.of(directory).toAbsolutePath().normalize();
    }

    private long user(Principal principal, boolean lock) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return jdbc.query("SELECT id FROM users WHERE email = ? AND account_status = 'ACTIVE'" + (lock ? " FOR UPDATE" : ""),
                (rs, row) -> rs.getLong(1), principal.getName()).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @Transactional
    public Upload store(MultipartFile file, Principal principal) {
        long owner = user(principal, true);
        if (file.isEmpty() || file.getSize() > MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        Long used = jdbc.queryForObject("SELECT coalesce(sum(size_bytes), 0) FROM post_uploads WHERE owner_id = ?", Long.class, owner);
        if (used + file.getSize() > USER_QUOTA_BYTES) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        String name = Objects.requireNonNullElse(file.getOriginalFilename(), "file").replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "_");
        if (name.isBlank() || name.length() > 200) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        boolean image = Set.of("png", "jpg", "jpeg").contains(ext);
        if (!image && !Set.of("pdf", "txt", "csv", "docx", "xlsx", "pptx", "zip").contains(ext))
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        String id = UUID.randomUUID().toString();
        String mediaType = "application/octet-stream";
        String key = id + (image ? (ext.equals("png") ? ".png" : ".jpg") : ".bin");
        Path destination = root.resolve(key);
        try {
            Files.createDirectories(root);
            byte[] bytes = file.getBytes();
            if (image) {
                try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                    var readers = ImageIO.getImageReaders(input);
                    if (!readers.hasNext()) throw unsupported();
                    var reader = readers.next();
                    try {
                        reader.setInput(input);
                        String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                        if (!(format.equals("png") || format.equals("jpeg"))
                                || (long) reader.getWidth(0) * reader.getHeight(0) > 16_000_000) throw unsupported();
                        var decoded = reader.read(0);
                        var output = new ByteArrayOutputStream();
                        String outputFormat = ext.equals("png") ? "png" : "jpeg";
                        if (!ImageIO.write(decoded, outputFormat, output)) throw unsupported();
                        bytes = output.toByteArray();
                        mediaType = "image/" + outputFormat;
                    } finally { reader.dispose(); }
                }
            } else if (ext.equals("pdf")) {
                if (!new String(bytes, 0, Math.min(5, bytes.length), StandardCharsets.US_ASCII).equals("%PDF-")) throw unsupported();
            } else if (ext.equals("txt") || ext.equals("csv")) {
                String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
                if (text.indexOf(0) >= 0) throw unsupported();
            }
            if (bytes.length > MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
            if (used + bytes.length > USER_QUOTA_BYTES) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
            Files.write(destination, bytes, StandardOpenOption.CREATE_NEW);
            if (Set.of("docx", "xlsx", "pptx", "zip").contains(ext)) {
                try (var zip = new ZipFile(destination.toFile())) {
                    if (zip.size() > 10000) throw unsupported();
                    String required = switch (ext) {
                        case "docx" -> "word/document.xml";
                        case "xlsx" -> "xl/workbook.xml";
                        case "pptx" -> "ppt/presentation.xml";
                        default -> null;
                    };
                    if (required != null && (zip.getEntry(required) == null || zip.getEntry("[Content_Types].xml") == null)) throw unsupported();
                }
            }
            jdbc.update("""
                    INSERT INTO post_uploads (id, owner_id, storage_key, original_filename, media_type, size_bytes, image, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                    """, id, owner, key, name, mediaType, bytes.length, image);
            return new Upload(id, name, "/api/uploads/" + id, bytes.length, image);
        } catch (IOException error) {
            removeFile(destination);
            if (error instanceof java.nio.charset.CharacterCodingException || error instanceof java.util.zip.ZipException)
                throw unsupported();
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload could not be processed");
        } catch (RuntimeException error) { removeFile(destination); throw error; }
    }

    private ResponseStatusException unsupported() { return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE); }
    private void removeFile(Path path) { try { Files.deleteIfExists(path); } catch (IOException ignored) { /* Retried by maintenance if still tracked. */ } }

    @Transactional(readOnly = true)
    public Download download(String id, Principal principal) {
        String email = principal == null ? "" : principal.getName();
        return jdbc.query("""
                SELECT u.storage_key, u.original_filename, u.media_type, u.image FROM post_uploads u
                JOIN users owner ON owner.id = u.owner_id
                LEFT JOIN posts p ON p.id = u.post_id LEFT JOIN forum_boards b ON b.id = p.board_id
                WHERE u.id = ? AND ((p.status = 'PUBLISHED' AND b.status = 'ACTIVE')
                    OR (u.post_id IS NULL AND owner.email = ? AND owner.account_status = 'ACTIVE'))
                """, (rs, row) -> new Download(root.resolve(rs.getString(1)), rs.getString(2), rs.getString(3), rs.getBoolean(4)),
                id, email).stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<Upload> attachments(long postId) {
        return jdbc.query("SELECT id, original_filename, size_bytes, image FROM post_uploads WHERE post_id = ? AND image = false ORDER BY created_at, id",
                (rs, row) -> new Upload(rs.getString(1), rs.getString(2), "/api/uploads/" + rs.getString(1), rs.getLong(3), rs.getBoolean(4)), postId);
    }

    // Called inside the same transaction as post creation/update. Locks prevent upload reuse races.
    public void bind(long postId, Principal principal, Set<String> images, List<String> attachments) {
        long owner = user(principal, false);
        Set<String> ids = new TreeSet<>(images);
        ids.addAll(attachments);
        if (ids.size() > 10) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        for (String id : ids) {
            var match = jdbc.query("""
                    SELECT image FROM post_uploads WHERE id = ? AND owner_id = ?
                    AND (post_id IS NULL OR post_id = ?) FOR UPDATE
                    """, (rs, row) -> rs.getBoolean(1), id, owner, postId);
            if (match.isEmpty() || match.getFirst() != images.contains(id)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        jdbc.update("UPDATE post_uploads SET post_id = NULL, created_at = CURRENT_TIMESTAMP WHERE post_id = ?", postId);
        for (String id : ids) jdbc.update("UPDATE post_uploads SET post_id = ? WHERE id = ?", postId, id);
    }

    @Transactional
    public void discard(String id, Principal principal) {
        long owner = user(principal, false);
        var keys = jdbc.query("SELECT storage_key FROM post_uploads WHERE id = ? AND owner_id = ? AND post_id IS NULL FOR UPDATE",
                (rs, row) -> rs.getString(1), id, owner);
        if (keys.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        jdbc.update("DELETE FROM post_uploads WHERE id = ?", id);
        removeFile(root.resolve(keys.getFirst()));
    }

    @Scheduled(initialDelay = 3600000, fixedDelay = 3600000)
    @Transactional
    public void cleanupAbandoned() {
        var rows = jdbc.query("SELECT id, storage_key FROM post_uploads WHERE post_id IS NULL AND created_at < CURRENT_TIMESTAMP - INTERVAL '24 hours' FOR UPDATE SKIP LOCKED",
                (rs, row) -> new String[]{rs.getString(1), rs.getString(2)});
        for (var row : rows) {
            jdbc.update("DELETE FROM post_uploads WHERE id = ?", row[0]);
            removeFile(root.resolve(row[1]));
        }
    }
}
