package com.washukorean.community.forum;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "forum_boards")
public class ForumBoard {
    public enum Status { ACTIVE, HIDDEN, ARCHIVED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 180)
    private String slug;

    @Column(name = "name_en", nullable = false, length = 150)
    private String nameEn;

    @Column(name = "name_ko", nullable = false, length = 150)
    private String nameKo;

    @Column(name = "description_en", columnDefinition = "text")
    private String descriptionEn;

    @Column(name = "description_ko", columnDefinition = "text")
    private String descriptionKo;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ForumBoard() {}

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public BoardSummary toSummary() {
        return new BoardSummary(id, slug, nameEn, nameKo, descriptionEn, descriptionKo);
    }

    // Return only fields needed by the public page, not the persistence entity.
    public record BoardSummary(Long id, String slug, String nameEn, String nameKo,
                               String descriptionEn, String descriptionKo) {}
}
