package com.washukorean.community.forum;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;

class PostContentTests {
    private final PostContent content = new PostContent();

    @Test void sanitizesHtmlButPreservesSupportedFormattingAndKorean() {
        var clean = content.clean("<h2>안녕하세요</h2><p onclick='evil()'><strong>Bold</strong>"
                + "<span style='font-size: 18px; color: rgb(186, 12, 47); position:fixed; background:url(https://evil.test)'>Color</span>"
                + "<script>alert(1)</script><a href='javascript:alert(1)'>Bad</a>"
                + "<a href='https://example.com'>Good</a></p>", "HTML", false);
        assertThat(clean.content()).contains("<h2>안녕하세요</h2>", "<strong>Bold</strong>", "font-size: 18px", "https://example.com")
                .doesNotContain("onclick", "javascript:", "<script", "position", "background", "evil.test");
    }

    @Test void rejectsRemoteImagesBlankContentAndOversizedText() {
        for (String html : new String[]{"<p><br></p>", "<script>evil()</script>",
                "<img src='https://example.com/a.png'>", "<img src='data:image/png;base64,a'>", "<p>" + "x".repeat(20001) + "</p>"}) {
            assertThatThrownBy(() -> content.clean(html, "HTML", false)).isInstanceOf(ResponseStatusException.class);
        }
    }

    @Test void retainsLegacyTextAndRecognizesLocalImagesAndFileOnlyPosts() {
        assertThat(content.clean("<script>literal text</script>", null, false).content()).isEqualTo("<script>literal text</script>");
        String id = "12345678-1234-1234-1234-123456789abc";
        assertThat(content.clean("<img src='/api/uploads/" + id + "'>", "HTML", false).images()).containsExactly(id);
        assertThat(content.clean("<p></p>", "HTML", true).format()).isEqualTo("HTML");
    }
}
