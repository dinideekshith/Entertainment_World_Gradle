package com.talentplatform.brand.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.model.BrandPromotionalVideo;
import com.talentplatform.brand.repository.BrandPromotionalVideoRepository;
import com.talentplatform.brand.service.SubscriptionGuardService;
import com.talentplatform.brand.service.WorkspaceAccessService;
import com.talentplatform.brand.service.WorkspaceAuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
public class BrandPromotionalVideoController {

    private final BrandPromotionalVideoRepository videoRepository;
    private final SubscriptionGuardService guard;
    private final SessionAuthService sessionAuthService;
    private final WorkspaceAccessService accessService;
    private final WorkspaceAuditService auditService;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    public BrandPromotionalVideoController(BrandPromotionalVideoRepository videoRepository,
                                           SubscriptionGuardService guard,
                                           SessionAuthService sessionAuthService,
                                           WorkspaceAccessService accessService,
                                           WorkspaceAuditService auditService) {
        this.videoRepository = videoRepository;
        this.guard = guard;
        this.sessionAuthService = sessionAuthService;
        this.accessService = accessService;
        this.auditService = auditService;
    }

    @GetMapping("/api/public/brand-videos")
    public List<BrandPromotionalVideo> listAllPublicVideos() {
        return videoRepository.findAllByOrderByCreatedAtDescIdDesc();
    }

    @GetMapping("/api/v1/brand/{brandId}/videos")
    public List<BrandPromotionalVideo> listBrandVideos(@PathVariable("brandId") Long brandId, HttpServletRequest request) {
        requireOwnedBrand(brandId, request);
        return videoRepository.findByBrandIdOrderByCreatedAtDescIdDesc(brandId);
    }

    @PostMapping("/api/v1/brand/{brandId}/videos")
    @ResponseStatus(HttpStatus.CREATED)
    public BrandPromotionalVideo addVideoByUrl(@PathVariable("brandId") Long brandId,
                                               @RequestBody Map<String, String> body,
                                               HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.EDITOR, WorkspaceRole.ADMIN);
        BrandProfile profile = membership.brand();
        String title = body == null ? "" : body.getOrDefault("title", "").trim();
        String videoUrl = body == null ? "" : body.getOrDefault("videoUrl", "").trim();
        String description = body == null ? "" : body.getOrDefault("description", "").trim();
        String category = body == null ? "Brand Promo" : body.getOrDefault("category", "Brand Promo").trim();

        if (title.isEmpty() || videoUrl.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Video title and video URL are required.");
        }

        BrandPromotionalVideo video = new BrandPromotionalVideo();
        video.setBrandId(brandId);
        video.setBrandName(profile.getBrandName() != null && !profile.getBrandName().isBlank() ? profile.getBrandName() : "Brand Partner");
        video.setTitle(title);
        video.setDescription(description);
        video.setVideoUrl(videoUrl);
        video.setCategory(category.isEmpty() ? "Brand Promo" : category);
        video.setCreatedAt(LocalDateTime.now());
        return videoRepository.save(video);
    }

    @PostMapping("/api/v1/brand/{brandId}/videos/upload")
    @ResponseStatus(HttpStatus.CREATED)
    public BrandPromotionalVideo uploadVideoFile(@PathVariable("brandId") Long brandId,
                                                 @RequestParam("file") MultipartFile file,
                                                 @RequestParam("title") String title,
                                                 @RequestParam(value = "description", required = false, defaultValue = "") String description,
                                                 @RequestParam(value = "category", required = false, defaultValue = "Brand Promo") String category,
                                                 HttpServletRequest request) {
        BrandProfile profile = accessService.requireAccess(request, brandId, WorkspaceRole.EDITOR, WorkspaceRole.ADMIN).brand();
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please select a video file to upload.");
        }
        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Video title is required.");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "promo.mp4";
        String safeName = originalName.replaceAll("[^A-Za-z0-9._-]", "_");
        String storedName = UUID.randomUUID().toString().substring(0, 8) + "_" + safeName;

        try {
            Path dir = Paths.get(uploadDir, "brand-videos").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(storedName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store promotional video file.");
        }

        BrandPromotionalVideo video = new BrandPromotionalVideo();
        video.setBrandId(brandId);
        video.setBrandName(profile.getBrandName() != null && !profile.getBrandName().isBlank() ? profile.getBrandName() : "Brand Partner");
        video.setTitle(cleanTitle);
        video.setDescription(description == null ? "" : description.trim());
        video.setVideoUrl("/uploads/brand-videos/" + storedName);
        video.setCategory(category == null || category.isBlank() ? "Brand Promo" : category.trim());
        video.setCreatedAt(LocalDateTime.now());
        return videoRepository.save(video);
    }

    @DeleteMapping("/api/v1/brand/{brandId}/videos/{videoId}")
    public Map<String, Boolean> deleteVideo(@PathVariable("brandId") Long brandId, @PathVariable("videoId") Long videoId, HttpServletRequest request) {
        accessService.requireAccess(request, brandId, WorkspaceRole.EDITOR, WorkspaceRole.ADMIN);
        BrandPromotionalVideo video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Video not found."));
        if (!Objects.equals(video.getBrandId(), brandId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot delete another brand's video.");
        }
        videoRepository.delete(video);
        return Map.of("deleted", true);
    }

    private BrandProfile requireOwnedBrand(Long brandId, HttpServletRequest request) {
        return accessService.requireAccess(request, brandId).brand();
    }
}
