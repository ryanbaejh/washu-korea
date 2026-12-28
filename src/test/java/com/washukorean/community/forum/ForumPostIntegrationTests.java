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

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "FORUM_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:5432/washu_forum_test_[a-z0-9_]+")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=${FORUM_TEST_DATABASE_URL}")
class ForumPostIntegrationTests {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    private final JsonMapper json = new JsonMapper();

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
