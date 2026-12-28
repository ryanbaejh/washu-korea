package com.washukorean.community.forum;

import com.washukorean.community.user.User;
import jakarta.persistence.*;
import java.time.Instant;

/** Schema mapping. ForumPostService uses parameterized SQL for public profile projections. */
@Entity
@Table(name = "posts", indexes = @Index(name = "posts_board_feed", columnList = "board_id,status,created_at,id"))
class ForumPost {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "board_id", nullable = false)
    private ForumBoard board;
    @Column(length = 30)
    private String flair;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false, columnDefinition = "text")
    private String content;
    @Column(name = "content_format", length = 10)
    private String contentFormat;
    @Column(nullable = false, length = 30)
    private String status;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ForumPost() {}
}
