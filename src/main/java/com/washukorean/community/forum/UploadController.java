package com.washukorean.community.forum;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.Principal;

@RestController
@RequestMapping("/api/uploads")
public class UploadController {
    private final UploadService uploads;
    public UploadController(UploadService uploads) { this.uploads = uploads; }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadService.Upload> upload(@RequestParam("file") MultipartFile file, Principal principal) {
        return ResponseEntity.status(201).body(uploads.store(file, principal));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> download(@PathVariable String id, Principal principal) {
        var file = uploads.download(id, principal);
        if (!Files.isRegularFile(file.path())) return ResponseEntity.notFound().build();
        var disposition = (file.image() ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(file.name(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; sandbox")
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(file.mediaType())).body(new FileSystemResource(file.path()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> discard(@PathVariable String id, Principal principal) {
        uploads.discard(id, principal);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Void> status(ResponseStatusException error) { return ResponseEntity.status(error.getStatusCode()).build(); }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Void> tooLarge() { return ResponseEntity.status(413).build(); }
}
