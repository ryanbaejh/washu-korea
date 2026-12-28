package com.washukorean.community.forum;

import com.washukorean.community.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "post_uploads", indexes = {
        @Index(name = "uploads_owner", columnList = "owner_id"),
        @Index(name = "uploads_post", columnList = "post_id")})
class PostUpload {
    @Id @Column(length = 36) private String id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false) private User owner;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id") private ForumPost post;
    @Column(nullable = false, length = 80) private String storageKey;
    @Column(nullable = false, length = 255) private String originalFilename;
    @Column(nullable = false, length = 100) private String mediaType;
    @Column(nullable = false) private long sizeBytes;
    @Column(nullable = false) private boolean image;
    @Column(nullable = false) private Instant createdAt;
    protected PostUpload() {}
}
