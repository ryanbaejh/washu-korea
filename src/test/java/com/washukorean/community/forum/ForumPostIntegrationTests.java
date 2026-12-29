package com.washukorean.community.forum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.List;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "FORUM_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:5432/washu_forum_test_[a-z0-9_]+")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=${FORUM_TEST_DATABASE_URL}")
class ForumPostIntegrationTests {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired UploadService uploadService;
    @Autowired com.washukorean.community.CommunityManagementController management;
    private final JsonMapper json = new JsonMapper();

    @Test
    void profileVisibilityAndBoardSelectionAreEnforced() throws Exception {
        jdbc.update("update forum_boards set status='ACTIVE'");
        var owner = registerAndLogin("profile-owner@example.test", "Profile owner");
        var viewer = registerAndLogin("profile-viewer@example.test", "Profile viewer");
        long id = jdbc.queryForObject("SELECT id FROM users WHERE email='profile-owner@example.test'", Long.class);
        String publicPath = "/api/users/" + id + "/profile";
        assertThat(get(viewer, publicPath).body()).doesNotContain("email", "affiliation", "phone_number");
        var input = new java.util.HashMap<String,Object>();
        input.put("displayName", "Updated name"); input.put("affiliation", "ALUMNI");
        input.put("program", "Computer Science"); input.put("graduationMonth", 5); input.put("graduationYear", 2027);
        input.put("phoneNumber", "+1 (314) 555-0100");
        for (String key : List.of("showEmail", "showAffiliation", "showProgram", "showGraduation", "showPhone")) input.put(key, false);
        assertThat(send(owner, "/api/users/me/profile", "PUT", input, false).statusCode()).isEqualTo(403);
        assertThat(send(owner, "/api/users/me/profile", "PUT", input, true).statusCode()).isEqualTo(200);
        var own = get(owner, "/api/users/me/profile");
        assertThat(own.body()).contains("Computer Science", "555-0100", "ALUMNI");
        assertThat(own.headers().firstValue("Cache-Control").orElse("")).contains("no-store");
        assertThat(get(viewer, publicPath).body()).contains("Updated name").doesNotContain("Computer Science", "555-0100", "ALUMNI", "email", "graduation_year");
        for (String key : List.of("showEmail", "showAffiliation", "showProgram", "showGraduation", "showPhone")) input.put(key, true);
        assertThat(send(owner, "/api/users/me/profile", "PUT", input, true).statusCode()).isEqualTo(200);
        assertThat(get(viewer, publicPath).body()).contains("Computer Science", "555-0100", "ALUMNI", "profile-owner@example.test", "2027");
        input.put("showPhone", false);
        assertThat(send(owner, "/api/users/me/profile", "PUT", input, true).statusCode()).isEqualTo(200);
        assertThat(get(viewer, publicPath).body()).contains("Computer Science").doesNotContain("555-0100", "phone_number");
        input.put("graduationMonth", 13);
        assertThat(send(owner, "/api/users/me/profile", "PUT", input, true).statusCode()).isEqualTo(400);
        input.put("graduationMonth", 5); input.remove("graduationYear"); input.put("displayName", "Invalid update");
        assertThat(send(owner, "/api/users/me/profile", "PUT", input, true).statusCode()).isEqualTo(400);
        assertThat(get(viewer, publicPath).body()).contains("Updated name").doesNotContain("Invalid update");
        assertThat(get(client(), publicPath).statusCode()).isEqualTo(401);
        assertThat(get(viewer, "/api/users/me/profile").body()).contains("Profile viewer").doesNotContain("Computer Science");

        for (var entry : Map.of("housing", "SUBLET", "marketplace", "SELLING", "rideshare", "RIDE_OFFER").entrySet()) {
            var post = Map.of("title", "New board post", "content", "Details", "flair", entry.getValue());
            var created = send(owner, "/api/boards/" + entry.getKey() + "/posts", "POST", post, true);
            assertThat(created.statusCode()).isEqualTo(201);
            var detail = json.readTree(get(owner, "/api/posts/" + json.readTree(created.body()).get("id").asLong()).body());
            assertThat(detail.get("board").get("slug").asText()).isEqualTo(entry.getKey());
            assertThat(send(owner, "/api/boards/general/posts", "POST", post, true).statusCode()).isEqualTo(400);
        }
        assertThat(send(owner, "/api/boards/announcements/posts", "POST", Map.of("title", "Notice", "content", "Details", "flair", "ANNOUNCEMENT"), true).statusCode()).isEqualTo(403);
    }

    @Test
    void flairsAndAdminDeletionRespectPermissions() throws Exception {
        assertThat(jdbc.queryForObject("select current_database()", String.class)).startsWith("washu_forum_test_");
        jdbc.update("update forum_boards set status = 'ACTIVE'");
        var member = registerAndLogin("flair-member@example.test", "Member");
        var admin = registerAndLogin("flair-admin@example.test", "Admin");
        var otherAdmin = registerAndLogin("flair-other-admin@example.test", "Other admin");
        jdbc.update("update users set role = 'ADMIN' where email in ('flair-admin@example.test', 'flair-other-admin@example.test')");
        var announcement = Map.of("title", "Notice", "content", "Community update", "flair", "ANNOUNCEMENT");
        assertThat(send(member, "/api/boards/all/posts", "POST", announcement, true).statusCode()).isEqualTo(403);
        var created = send(admin, "/api/boards/all/posts", "POST", announcement, true);
        assertThat(created.statusCode()).isEqualTo(201);
        String path = "/api/posts/" + json.readTree(created.body()).get("id").asLong();
        assertThat(json.readTree(get(otherAdmin, path).body()).get("canDelete").asBoolean()).isTrue();
        assertThat(json.readTree(get(otherAdmin, path).body()).get("canEdit").asBoolean()).isFalse();
        assertThat(send(member, path, "DELETE", null, true).statusCode()).isEqualTo(403);
        assertThat(send(otherAdmin, path, "PUT", announcement, true).statusCode()).isEqualTo(403);
        assertThat(send(otherAdmin, path, "DELETE", null, true).statusCode()).isEqualTo(204);
        assertThat(get(member, path).statusCode()).isEqualTo(404);
        var housing = Map.of("title", "Housing", "content", "Looking for housing", "flair", "HOUSING");
        var housingPost = send(member, "/api/boards/all/posts", "POST", housing, true);
        assertThat(housingPost.statusCode()).isEqualTo(201);
        String housingPath = "/api/posts/" + json.readTree(housingPost.body()).get("id").asLong();
        assertThat(send(member, housingPath, "PUT", announcement, true).statusCode()).isEqualTo(403);
        assertThat(json.readTree(get(member, housingPath).body()).get("flair").asText()).isEqualTo("HOUSING");
        assertThat(get(member, "/api/boards/general/posts?flair=HOUSING").body()).contains("Housing");
        assertThat(get(member, "/api/boards/announcements/posts?flair=HOUSING").body()).contains("\"totalElements\":0");
        jdbc.update("update users set role = 'SUPER_ADMIN' where email = 'flair-admin@example.test'");
        assertThat(send(admin, housingPath, "DELETE", null, true).statusCode()).isEqualTo(204);
        jdbc.update("update users set role = 'MEMBER' where email = 'flair-admin@example.test'");
        assertThat(send(admin, "/api/boards/all/posts", "POST", announcement, true).statusCode()).isEqualTo(403);
    }

    @Test
    void richPostsAndUploadsPreserveFormattingAndEnforceVisibilityAndOwnership() throws Exception {
        assertThat(jdbc.queryForObject("select current_database()", String.class)).startsWith("washu_forum_test_");
        jdbc.update("update forum_boards set status = 'ACTIVE'");
        var guest = client();
        var owner = registerAndLogin("rich-owner@example.test", "Rich author");
        var other = registerAndLogin("rich-other@example.test", "Other author");
        byte[] file = "첨부 파일 내용".getBytes(StandardCharsets.UTF_8);
        assertThat(upload(guest, "notes.txt", file, true).statusCode()).isEqualTo(401);
        assertThat(upload(owner, "notes.txt", file, false).statusCode()).isEqualTo(403);
        assertThat(upload(owner, "danger.html", file, true).statusCode()).isEqualTo(415);
        assertThat(upload(owner, "fake.png", file, true).statusCode()).isEqualTo(415);
        assertThat(upload(owner, "fake.pdf", file, true).statusCode()).isEqualTo(415);
        assertThat(upload(owner, "fake.docx", file, true).statusCode()).isEqualTo(415);
        assertThat(upload(owner, "large.txt", new byte[10 * 1024 * 1024 + 1], true).statusCode()).isEqualTo(413);
        var uploaded = upload(owner, "notes.txt", file, true);
        assertThat(uploaded.statusCode()).isEqualTo(201);
        var attachment = json.readTree(uploaded.body());
        String attachmentId = attachment.get("id").asText();
        String attachmentUrl = attachment.get("url").asText();
        assertThat(get(guest, attachmentUrl).statusCode()).isEqualTo(404);
        assertThat(get(other, attachmentUrl).statusCode()).isEqualTo(404);
        assertThat(get(owner, attachmentUrl).statusCode()).isEqualTo(200);
        assertThat(get(owner, attachmentUrl).headers().firstValue("Content-Disposition").orElseThrow()).startsWith("attachment;");
        assertThat(get(owner, attachmentUrl).headers().firstValue("Content-Type").orElseThrow()).isEqualTo("application/octet-stream");

        var imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", imageBytes);
        var imageUpload = upload(owner, "photo.png", imageBytes.toByteArray(), true);
        assertThat(imageUpload.statusCode()).isEqualTo(201);
        var image = json.readTree(imageUpload.body());
        String imageUrl = image.get("url").asText();
        assertThat(get(owner, imageUrl).headers().firstValue("Content-Type").orElseThrow()).isEqualTo("image/png");
        String html = "<h2>제목</h2><p><strong>Bold</strong> <em>Italic</em></p><img src='" + imageUrl
                + "' onerror='alert(1)'><script>alert(1)</script>";
        var input = Map.of("title", "Rich post", "content", html, "contentFormat", "HTML", "attachmentIds", List.of(attachmentId));
        String feed = "/api/boards/general/posts";
        assertThat(send(other, feed, "POST", input, true).statusCode()).isEqualTo(400);
        var created = send(owner, feed, "POST", input, true);
        assertThat(created.statusCode()).isEqualTo(201);
        String path = "/api/posts/" + json.readTree(created.body()).get("id").asLong();
        var detail = json.readTree(get(guest, path).body());
        assertThat(detail.get("contentFormat").asText()).isEqualTo("HTML");
        assertThat(detail.get("content").asText()).contains("<strong>Bold</strong>", "<h2>제목</h2>", imageUrl)
                .doesNotContain("onerror", "<script");
        assertThat(detail.get("attachments").size()).isEqualTo(1);
        assertThat(get(guest, attachmentUrl).statusCode()).isEqualTo(200);
        assertThat(get(guest, imageUrl).statusCode()).isEqualTo(200);
        assertThat(send(owner, feed, "POST", input, true).statusCode()).isEqualTo(400); // No cross-post upload reuse.
        assertThat(send(other, path, "PUT", input, true).statusCode()).isEqualTo(403);
        assertThat(send(owner, path, "PUT", input, true).statusCode()).isEqualTo(204); // Save/reopen preserves references.

        jdbc.update("update forum_boards set status = 'ARCHIVED' where slug = 'general'");
        assertThat(get(guest, imageUrl).statusCode()).isEqualTo(404);
        assertThat(get(guest, attachmentUrl).statusCode()).isEqualTo(404);
        jdbc.update("update forum_boards set status = 'ACTIVE' where slug = 'general'");
        var withoutFiles = Map.of("title", "Edited", "content", "<p>Updated</p>", "contentFormat", "HTML", "attachmentIds", List.of());
        assertThat(send(owner, path, "PUT", withoutFiles, true).statusCode()).isEqualTo(204);
        assertThat(get(guest, attachmentUrl).statusCode()).isEqualTo(404);
        assertThat(get(guest, imageUrl).statusCode()).isEqualTo(404);
        assertThat(get(owner, imageUrl).statusCode()).isEqualTo(200);
        assertThat(send(owner, path, "PUT", input, true).statusCode()).isEqualTo(204);
        assertThat(send(owner, path, "DELETE", null, true).statusCode()).isEqualTo(204);
        assertThat(get(owner, imageUrl).statusCode()).isEqualTo(404);
        assertThat(get(guest, attachmentUrl).statusCode()).isEqualTo(404);

        var abandoned = json.readTree(upload(owner, "unused.txt", file, true).body());
        String abandonedId = abandoned.get("id").asText();
        jdbc.update("update post_uploads set created_at = CURRENT_TIMESTAMP - INTERVAL '25 hours' where id = ?", abandonedId);
        uploadService.cleanupAbandoned();
        assertThat(get(owner, abandoned.get("url").asText()).statusCode()).isEqualTo(404);
        for (String resource : List.of("/js/rich-editor.js", "/js/vendor/tiptap.js"))
            assertThat(get(guest, resource).statusCode()).isEqualTo(200);
    }

    private HttpResponse<String> upload(HttpClient client, String filename, byte[] bytes, boolean token) throws Exception {
        String boundary = "forum-upload-test-boundary";
        var body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(bytes);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        var request = HttpRequest.newBuilder(url("/api/uploads"))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary);
        if (token) {
            var csrf = json.readTree(get(client, "/api/users/csrf").body());
            request.header(csrf.get("headerName").asText(), csrf.get("token").asText());
        }
        return client.send(request.POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void membersCanPublishReadEditAndDeleteOnlyTheirOwnPosts() throws Exception {
        assertThat(jdbc.queryForObject("select current_database()", String.class)).startsWith("washu_forum_test_");
        jdbc.update("update forum_boards set status = 'ACTIVE'");
        var guest = client();
        var owner = registerAndLogin("forum-owner@example.test", "작성자");
        var other = registerAndLogin("forum-other@example.test", "Other member");
        String feed = "/api/boards/general/posts";
        var input = Map.of("title", "Test 질문 <script>alert(1)</script>", "content", "First line\n두 번째 줄");

        assertThat(send(guest, feed, "POST", input, true).statusCode()).isEqualTo(401);
        assertThat(send(owner, feed, "POST", input, false).statusCode()).isEqualTo(403);
        assertThat(send(owner, "/api/boards/announcements/posts", "POST", input, true).statusCode()).isEqualTo(403);
        for (var invalid : new Map[]{Map.of("title", "   ", "content", "Text"),
                Map.of("title", "Title", "content", "  "), Map.of("title", "x".repeat(201), "content", "Text"),
                Map.of("title", "Title", "content", "x".repeat(20001))}) {
            assertThat(send(owner, feed, "POST", invalid, true).statusCode()).isEqualTo(400);
        }

        var created = send(owner, feed, "POST", input, true);
        assertThat(created.statusCode()).isEqualTo(201);
        long id = json.readTree(created.body()).get("id").asLong();
        String path = "/api/posts/" + id;
        var detail = json.readTree(get(guest, path).body());
        assertThat(detail.get("title").asText()).isEqualTo(input.get("title"));
        assertThat(detail.get("content").asText()).isEqualTo(input.get("content"));
        assertThat(detail.get("authorName").asText()).isEqualTo("작성자");
        assertThat(detail.get("canEdit").asBoolean()).isFalse();
        assertThat(get(guest, path).body()).doesNotContain("example.test", "password");
        assertThat(json.readTree(get(owner, path).body()).get("canEdit").asBoolean()).isTrue();
        assertThat(json.readTree(get(other, path).body()).get("canEdit").asBoolean()).isFalse();
        assertThat(json.readTree(get(guest, feed).body()).get("canCreate").asBoolean()).isFalse();
        assertThat(json.readTree(get(owner, feed).body()).get("canCreate").asBoolean()).isTrue();

        var edited = Map.of("title", "Edited title", "content", "수정한 내용");
        assertThat(send(other, path, "PUT", edited, true).statusCode()).isEqualTo(403);
        assertThat(send(other, path, "DELETE", null, true).statusCode()).isEqualTo(403);
        assertThat(send(owner, path, "PUT", edited, false).statusCode()).isEqualTo(403);
        assertThat(send(owner, path, "PUT", edited, true).statusCode()).isEqualTo(204);
        assertThat(json.readTree(get(guest, path).body()).get("content").asText()).isEqualTo("수정한 내용");
        assertThat(json.readTree(get(guest, feed).body()).get("posts").get(0).get("title").asText())
                .isEqualTo("Edited title");

        jdbc.update("update users set account_status = 'DISABLED' where email = 'forum-owner@example.test'");
        assertThat(send(owner, path, "PUT", input, true).statusCode()).isEqualTo(401);
        jdbc.update("update users set account_status = 'ACTIVE' where email = 'forum-owner@example.test'");
        jdbc.update("update forum_boards set status = 'HIDDEN' where slug = 'general'");
        assertThat(get(guest, feed).statusCode()).isEqualTo(404);
        assertThat(get(guest, path).statusCode()).isEqualTo(404);
        assertThat(send(owner, path, "PUT", input, true).statusCode()).isEqualTo(404);
        assertThat(send(owner, feed, "POST", input, true).statusCode()).isEqualTo(404);
        jdbc.update("update forum_boards set status = 'ACTIVE' where slug = 'general'");

        for (int i = 0; i < 21; i++) {
            assertThat(send(owner, feed, "POST", Map.of("title", "Page test " + i, "content", "Text"), true)
                    .statusCode()).isEqualTo(201);
        }
        var first = json.readTree(get(guest, feed).body());
        var second = json.readTree(get(guest, feed + "?page=1").body());
        assertThat(first.get("posts").size()).isEqualTo(20);
        assertThat(first.get("posts").get(0).get("title").asText()).isEqualTo("Page test 20");
        assertThat(second.get("posts").size()).isEqualTo(2);
        assertThat(first.get("totalElements").asLong()).isEqualTo(22);
        assertThat(get(guest, feed + "?page=-1").statusCode()).isEqualTo(400);
        assertThat(get(guest, "/api/boards/missing/posts").statusCode()).isEqualTo(404);

        assertThat(send(owner, path, "DELETE", null, true).statusCode()).isEqualTo(204);
        assertThat(get(guest, path).statusCode()).isEqualTo(404);
        assertThat(send(owner, path, "PUT", edited, true).statusCode()).isEqualTo(404);
        assertThat(json.readTree(get(guest, feed).body()).get("totalElements").asLong()).isEqualTo(21);
        assertThat(jdbc.queryForObject("select status from posts where id = ?", String.class, id)).isEqualTo("DELETED");
        for (String resource : new String[]{"/board.html", "/post.html", "/js/board.js", "/js/post.js", "/js/forum-api.js"}) {
            assertThat(get(guest, resource).statusCode()).as(resource).isEqualTo(200);
        }
    }

    @Test
    void memberManagementCommentsAndRecovery() throws Exception {
        var member=registerAndLogin("management-member@example.test","Original name");
        var other=registerAndLogin("management-other@example.test","Other");
        var admin=registerAndLogin("management-admin@example.test","Administrator");
        jdbc.update("UPDATE users SET role='SUPER_ADMIN' WHERE email='management-admin@example.test'");
        long memberId=jdbc.queryForObject("SELECT id FROM users WHERE email='management-member@example.test'",Long.class);
        long adminId=jdbc.queryForObject("SELECT id FROM users WHERE email='management-admin@example.test'",Long.class);
        assertThat(get(member,"/api/admin/members").statusCode()).isEqualTo(403);
        assertThat(send(admin,"/api/admin/members/"+adminId+"/role","PUT",Map.of("role","MEMBER"),true).statusCode()).isEqualTo(409);
        assertThat(send(member,"/api/users/me/profile","PUT",Map.of("displayName","New name","role","ADMIN"),true).statusCode()).isEqualTo(200);
        assertThat(get(other,"/api/users/"+memberId+"/profile").body()).contains("New name").doesNotContain("email","password");
        assertThat(jdbc.queryForObject("SELECT role FROM users WHERE id=?",String.class,memberId)).isEqualTo("MEMBER");
        var post=send(member,"/api/boards/general/posts","POST",Map.of("title","Recovery test","content","Body"),true);
        long postId=json.readTree(post.body()).get("id").asLong();
        String comments="/api/posts/"+postId+"/comments";
        var comment=send(member,comments,"POST",Map.of("content","Comment text"),true);
        assertThat(comment.statusCode()).isEqualTo(200);
        long commentId=json.readTree(comment.body()).get("id").asLong();
        assertThat(send(other,"/api/comments/"+commentId,"PUT",Map.of("content","Not mine"),true).statusCode()).isEqualTo(403);
        assertThat(send(admin,"/api/admin/members/"+memberId+"/block","PUT",Map.of("days",2,"reason","Test"),true).statusCode()).isEqualTo(200);
        assertThat(send(member,comments,"POST",Map.of("content","Blocked"),true).statusCode()).isEqualTo(403);
        assertThat(send(member,"/api/boards/general/posts","POST",Map.of("title","Blocked","content","Body"),true).statusCode()).isEqualTo(403);
        assertThat(get(member,"/api/users/me/profile").statusCode()).isEqualTo(200);
        assertThat(send(admin,"/api/admin/members/"+memberId+"/block","PUT",Map.of("days",0),true).statusCode()).isEqualTo(200);
        assertThat(send(member,"/api/comments/"+commentId,"DELETE",null,true).statusCode()).isEqualTo(200);
        assertThat(get(other,comments).body()).doesNotContain("Comment text");
        assertThat(send(admin,"/api/admin/restore/comments/"+commentId,"POST",null,true).statusCode()).isEqualTo(200);
        assertThat(send(admin,"/api/posts/"+postId,"DELETE",null,true).statusCode()).isEqualTo(204);
        assertThat(get(other,comments).statusCode()).isEqualTo(404);
        assertThat(send(admin,"/api/admin/restore/posts/"+postId,"POST",null,true).statusCode()).isEqualTo(200);
        assertThat(get(other,comments).body()).contains("Comment text");
        assertThat(send(member,"/api/comments/"+commentId,"DELETE",null,true).statusCode()).isEqualTo(200);
        jdbc.update("UPDATE comments SET deleted_at=CURRENT_TIMESTAMP-INTERVAL '8 days' WHERE id=?",commentId);
        assertThat(send(admin,"/api/admin/restore/comments/"+commentId,"POST",null,true).statusCode()).isEqualTo(409);
        management.purge();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM comments WHERE id=?",Long.class,commentId)).isZero();
        assertThat(send(admin,"/api/posts/"+postId,"DELETE",null,true).statusCode()).isEqualTo(204);
        jdbc.update("UPDATE posts SET deleted_at=CURRENT_TIMESTAMP-INTERVAL '8 days' WHERE id=?",postId);
        management.purge();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM posts WHERE id=?",Long.class,postId)).isZero();
        assertThat(send(admin,"/api/admin/flairs","PUT",Map.of("code","NEW_TOPIC","nameEn","New topic","nameKo","새 주제","board","general","adminOnly",false),true).statusCode()).isEqualTo(200);
        assertThat(send(member,"/api/boards/general/posts","POST",Map.of("title","Dynamic flair","content","Body","flair","NEW_TOPIC"),true).statusCode()).isEqualTo(201);
        assertThat(send(admin,"/api/admin/members/"+memberId+"/role","PUT",Map.of("role","ADMIN"),true).statusCode()).isEqualTo(200);
        assertThat(get(member,"/api/admin/members?q=management-member").statusCode()).isEqualTo(200);
        assertThat(send(admin,"/api/admin/members/"+memberId+"/role","PUT",Map.of("role","MEMBER"),true).statusCode()).isEqualTo(200);
        assertThat(get(member,"/api/admin/members").statusCode()).isEqualTo(403);
    }

    private HttpClient client() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
    }

    private HttpClient registerAndLogin(String email, String displayName) throws Exception {
        var client = client();
        String password = "Forum-test-password-123!";
        var registration = Map.of("email", email, "password", password, "displayName", displayName,
                "affiliation", "COMMUNITY_MEMBER");
        assertThat(send(client, "/api/users/register", "POST", registration, true).statusCode()).isEqualTo(201);
        var csrf = json.readTree(get(client, "/api/users/csrf").body());
        var login = HttpRequest.newBuilder(url("/login"))
                .header(csrf.get("headerName").asText(), csrf.get("token").asText())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=" + URLEncoder.encode(email, StandardCharsets.UTF_8)
                        + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8))).build();
        assertThat(client.send(login, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(302);
        assertThat(get(client, "/api/users/me").statusCode()).isEqualTo(200);
        return client;
    }

    private URI url(String path) { return URI.create("http://127.0.0.1:" + port + path); }
    private HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(url(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
    private HttpResponse<String> send(HttpClient client, String path, String method, Object body, boolean token) throws Exception {
        var request = HttpRequest.newBuilder(url(path)).header("Content-Type", "application/json");
        if (token) {
            var csrf = json.readTree(get(client, "/api/users/csrf").body());
            request.header(csrf.get("headerName").asText(), csrf.get("token").asText());
        }
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
