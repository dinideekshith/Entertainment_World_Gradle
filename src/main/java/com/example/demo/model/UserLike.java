package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_likes", uniqueConstraints = @UniqueConstraint(columnNames = {"liker_id", "liked_user_id"}))
public class UserLike {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "liker_id", nullable = false)
    private UserAccount liker;

    @ManyToOne(optional = false)
    @JoinColumn(name = "liked_user_id", nullable = false)
    private UserAccount likedUser;

    private LocalDateTime createdAt;

    public UserLike() {
    }

    public UserLike(UserAccount liker, UserAccount likedUser) {
        this.liker = liker;
        this.likedUser = likedUser;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public UserAccount getLiker() { return liker; }
    public UserAccount getLikedUser() { return likedUser; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
