package com.washukorean.community.forum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

// This test changes board visibility/order. Only run against a disposable test database.
@EnabledIfEnvironmentVariable(named = "FORUM_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:5432/washu_forum_test_[a-z0-9_]+")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=${FORUM_TEST_DATABASE_URL}")
class ForumBoardIntegrationTests {
    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ForumBoardInitializer initializer;

    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = new JsonMapper();

    @Test
    void publicBoardsRespectVisibilityOrderingAndNonDestructiveInitialization() throws Exception {
        assertThat(jdbc.queryForObject("select current_database()", String.class))
                .startsWith("washu_forum_test_");

        var response = get("/api/boards");
        assertThat(response.statusCode()).isEqualTo(200);
        var boards = json.readTree(response.body());
        assertThat(boards.size()).isEqualTo(5);
        assertThat(boards.get(0).get("slug").asText()).isEqualTo("announcements");
        assertThat(boards.get(0).get("nameKo").asText()).isEqualTo("공지사항");
        assertThat(boards.get(1).get("slug").asText()).isEqualTo("general");
        assertThat(boards.get(1).get("nameKo").asText()).isEqualTo("자유게시판");
        assertThat(boards.get(1).get("descriptionEn").asText()).contains("questions");
        assertThat(boards.get(0).has("status")).isFalse();
        assertThat(boards.get(2).get("nameKo").asText()).isEqualTo("하우징");
        assertThat(boards.get(3).get("nameKo").asText()).isEqualTo("중고장터");
        assertThat(boards.get(4).get("nameKo").asText()).isEqualTo("라이드셰어");

        for (String path : new String[]{"/forum.html", "/css/forum.css", "/js/forum.js", "/js/i18n.js"}) {
            assertThat(get(path).statusCode()).as(path).isEqualTo(200);
        }
        assertThat(get("/api/users/me/profile").statusCode()).isEqualTo(401);
        var post = client.send(HttpRequest.newBuilder(url("/api/boards"))
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .header("Content-Type", "application/json").build(), HttpResponse.BodyHandlers.ofString());
        assertThat(post.statusCode()).isEqualTo(302);
        assertThat(URI.create(post.headers().firstValue("Location").orElseThrow()).getPath().split(";")[0])
                .isEqualTo("/login.html");

        jdbc.update("update forum_boards set display_order = 0, name_en = 'Community chat' where slug = 'general'");
        initializer.run(new DefaultApplicationArguments());
        assertThat(jdbc.queryForObject("select count(*) from forum_boards", Integer.class)).isEqualTo(5);
        boards = json.readTree(get("/api/boards").body());
        assertThat(boards.get(0).get("slug").asText()).isEqualTo("general");
        assertThat(boards.get(0).get("nameEn").asText()).isEqualTo("Community chat");

        jdbc.update("update forum_boards set status = 'HIDDEN' where slug = 'general'");
        initializer.run(new DefaultApplicationArguments());
        boards = json.readTree(get("/api/boards").body());
        assertThat(boards.size()).isEqualTo(4);
        assertThat(boards.get(0).get("slug").asText()).isEqualTo("announcements");

        jdbc.update("update forum_boards set status = 'ARCHIVED' where slug <> 'general'");
        initializer.run(new DefaultApplicationArguments());
        assertThat(json.readTree(get("/api/boards").body()).size()).isZero();
    }

    private URI url(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(url(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
}
