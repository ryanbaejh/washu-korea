package com.washukorean.community.forum;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Component
public class PostContent {
    public record Clean(String content, String format, Set<String> images) {}
    private static final Safelist ALLOWED = new Safelist()
            .addTags("p", "br", "h2", "h3", "strong", "em", "u", "s", "ul", "ol", "li",
                    "blockquote", "pre", "code", "hr", "a", "span", "img")
            .addAttributes("a", "href", "title").addProtocols("a", "href", "https", "http", "mailto")
            .addEnforcedAttribute("a", "rel", "nofollow noopener noreferrer")
            .addAttributes("img", "src", "alt", "title")
            .addAttributes("span", "style").addAttributes("p", "style").addAttributes("h2", "style")
            .addAttributes("h3", "style");

    public Clean clean(String input, String format, boolean hasFiles) {
        if (input == null || input.length() > 150000) throw bad();
        if (format == null || "TEXT".equals(format)) {
            if (input.length() > 20000 || (input.isBlank() && !hasFiles)) throw bad();
            return new Clean(input.strip(), "TEXT", Set.of());
        }
        if (!"HTML".equals(format)) throw bad();
        var settings = new Document.OutputSettings().prettyPrint(false);
        var doc = Jsoup.parseBodyFragment(Jsoup.clean(input, "", ALLOWED, settings));
        doc.outputSettings(settings);
        Set<String> images = new LinkedHashSet<>();
        for (var img : doc.select("img")) {
            String src = img.attr("src");
            if (!src.matches("/api/uploads/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) throw bad();
            images.add(src.substring("/api/uploads/".length()));
            img.attr("loading", "lazy");
            if (img.attr("alt").length() > 255 || img.attr("title").length() > 255) throw bad();
        }
        for (var element : doc.select("[style]")) {
            var styles = new ArrayList<String>();
            for (String declaration : element.attr("style").split(";")) {
                String[] pair = declaration.split(":", 2);
                if (pair.length != 2) continue;
                String name = pair[0].trim().toLowerCase(Locale.ROOT);
                String value = pair[1].trim().toLowerCase(Locale.ROOT);
                boolean safe = switch (name) {
                    case "font-size" -> Set.of("12px", "14px", "16px", "18px", "24px").contains(value);
                    case "font-family" -> Set.of("sans-serif", "serif", "monospace").contains(value);
                    case "text-align" -> Set.of("left", "center", "right").contains(value);
                    case "color" -> value.matches("#[0-9a-f]{6}") || value.matches("rgb\\(\\s*\\d{1,3}\\s*,\\s*\\d{1,3}\\s*,\\s*\\d{1,3}\\s*\\)");
                    default -> false;
                };
                if (safe) styles.add(name + ": " + value);
            }
            element.removeAttr("style");
            if (!styles.isEmpty()) element.attr("style", String.join("; ", styles));
        }
        String text = doc.body().text();
        if (text.length() > 20000 || (text.isBlank() && images.isEmpty() && !hasFiles)) throw bad();
        return new Clean(doc.body().html(), "HTML", images);
    }

    private ResponseStatusException bad() { return new ResponseStatusException(HttpStatus.BAD_REQUEST); }
}
