package com.washukorean.community.forum;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import java.security.Principal;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ForumPostController {
    private final ForumPostService posts;
    public ForumPostController(ForumPostService posts) { this.posts = posts; }

    @ModelAttribute
    void noCache(HttpServletResponse response) { response.setHeader("Cache-Control", "no-store"); }

    public record PostInput(@NotBlank @Size(max = 200) String title,
                            @Size(max = 150000) String content,
                            @Pattern(regexp = "TEXT|HTML") String contentFormat,
                            PostFlair flair,
                            @Size(max = 10) List<@NotBlank @Pattern(regexp = "[0-9a-f-]{36}") String> attachmentIds) {
        public PostInput { if (attachmentIds == null) attachmentIds = List.of(); }
    }

    @GetMapping("/boards/{slug}/posts")
    public ForumPostService.PostPage list(@PathVariable String slug, @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(required = false) PostFlair flair, Principal principal) {
        return posts.list(slug, page, flair, principal);
    }

    @GetMapping("/posts/{id}")
    public ForumPostService.PostDetail get(@PathVariable long id, Principal principal) {
        return posts.get(id, principal);
    }

    @PostMapping("/boards/{slug}/posts")
    public ResponseEntity<Map<String, Long>> create(@PathVariable String slug, @Valid @RequestBody PostInput input,
                                                   Principal principal) {
        long id = posts.create(slug, input, principal);
        return ResponseEntity.created(URI.create("/api/posts/" + id)).body(Map.of("id", id));
    }

    @PutMapping("/posts/{id}")
    public ResponseEntity<Void> update(@PathVariable long id, @Valid @RequestBody PostInput input, Principal principal) {
        posts.update(id, input, principal);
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
