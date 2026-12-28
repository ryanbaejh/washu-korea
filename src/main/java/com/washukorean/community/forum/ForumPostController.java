package com.washukorean.community.forum;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ForumPostController {
    private final ForumPostService posts;
    public ForumPostController(ForumPostService posts) { this.posts = posts; }

    @ModelAttribute
    void noCache(HttpServletResponse response) { response.setHeader("Cache-Control", "no-store"); }

    public record PostInput(@NotBlank @Size(max = 200) String title,
                            @NotBlank @Size(max = 20000) String content) {}

    @GetMapping("/boards/{slug}/posts")
    public ForumPostService.PostPage list(@PathVariable String slug, @RequestParam(defaultValue = "0") int page,
                                          Principal principal) {
        return posts.list(slug, page, principal);
    }

    @GetMapping("/posts/{id}")
    public ForumPostService.PostDetail get(@PathVariable long id, Principal principal) {
        return posts.get(id, principal);
    }

    @PostMapping("/boards/{slug}/posts")
    public ResponseEntity<Map<String, Long>> create(@PathVariable String slug, @Valid @RequestBody PostInput input,
                                                   Principal principal) {
        long id = posts.create(slug, input.title(), input.content(), principal);
        return ResponseEntity.created(URI.create("/api/posts/" + id)).body(Map.of("id", id));
    }

    @PutMapping("/posts/{id}")
    public ResponseEntity<Void> update(@PathVariable long id, @Valid @RequestBody PostInput input, Principal principal) {
        posts.update(id, input.title(), input.content(), principal);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/posts/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, Principal principal) {
        posts.delete(id, principal);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Void> status(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).build();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Void> invalidInput() { return ResponseEntity.badRequest().build(); }
}
