package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "media_promo_views", indexes = {
        @Index(name = "idx_mpv_type_owner", columnList = "target_type, owner_id"),
        @Index(name = "idx_mpv_item", columnList = "target_type, owner_id, item_id")
})
public class MediaPromoView {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "target_type", nullable = false, length = 32)
    private String targetType; // CASTING_VIDEO or BRAND_PROMO

    @Column(name = "owner_id", nullable = false)
    private Long ownerId; // CastingCompany.id or Brand UserAccount.id

    @Column(name = "item_id", nullable = false, length = 120)
    private String itemId; // movieId or campaignId

    @Column(name = "viewer_user_id", nullable = false)
    private Long viewerUserId;

    @Column(name = "viewed_at", nullable = false)
    private LocalDateTime viewedAt = LocalDateTime.now();

    public MediaPromoView() {}

    public MediaPromoView(String targetType, Long ownerId, String itemId, Long viewerUserId) {
        this.targetType = targetType;
        this.ownerId = ownerId;
        this.itemId = itemId;
        this.viewerUserId = viewerUserId;
        this.viewedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    public Long getViewerUserId() { return viewerUserId; }
    public void setViewerUserId(Long viewerUserId) { this.viewerUserId = viewerUserId; }
    public LocalDateTime getViewedAt() { return viewedAt; }
    public void setViewedAt(LocalDateTime viewedAt) { this.viewedAt = viewedAt; }
}
