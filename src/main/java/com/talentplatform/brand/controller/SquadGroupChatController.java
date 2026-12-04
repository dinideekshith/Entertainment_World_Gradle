package com.talentplatform.brand.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.model.InfluencerTeamSquad;
import com.talentplatform.brand.model.SquadGroupMessage;
import com.talentplatform.brand.model.TalentProfile;
import com.talentplatform.brand.repository.BrandProfileRepository;
import com.talentplatform.brand.repository.InfluencerTeamSquadRepository;
import com.talentplatform.brand.repository.SquadGroupMessageRepository;
import com.talentplatform.brand.repository.TalentProfileRepository;
import com.talentplatform.brand.service.SubscriptionGuardService;
import com.talentplatform.brand.service.WorkspaceAccessService;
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
import java.util.*;

@RestController
public class SquadGroupChatController {

    private final SquadGroupMessageRepository messageRepo;
    private final InfluencerTeamSquadRepository squadRepo;
    private final BrandProfileRepository brandRepo;
    private final TalentProfileRepository talentRepo;
    private final SubscriptionGuardService guard;
    private final SessionAuthService sessionAuthService;
    private final WorkspaceAccessService accessService;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    public SquadGroupChatController(SquadGroupMessageRepository messageRepo,
                                    InfluencerTeamSquadRepository squadRepo,
                                    BrandProfileRepository brandRepo,
                                    TalentProfileRepository talentRepo,
                                    SubscriptionGuardService guard,
                                    SessionAuthService sessionAuthService,
                                    WorkspaceAccessService accessService) {
        this.messageRepo = messageRepo;
        this.squadRepo = squadRepo;
        this.brandRepo = brandRepo;
        this.talentRepo = talentRepo;
        this.guard = guard;
        this.sessionAuthService = sessionAuthService;
        this.accessService = accessService;
    }

    @GetMapping("/api/v1/brand/{brandId}/squads/{squadId}/messages")
    public List<SquadGroupMessage> listBrandSquadMessages(@PathVariable("brandId") Long brandId,
                                                          @PathVariable("squadId") Long squadId,
                                                          HttpServletRequest request) {
        requireOwnedSquad(brandId, squadId, request);
        return messageRepo.findBySquadIdOrderBySentAtAscIdAsc(squadId);
    }

    @PostMapping("/api/v1/brand/{brandId}/squads/{squadId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public SquadGroupMessage postBrandSquadMessage(@PathVariable("brandId") Long brandId,
                                                   @PathVariable("squadId") Long squadId,
                                                   @RequestBody Map<String, String> body,
                                                   HttpServletRequest request) {
        BrandProfile profile = requireOwnedBrand(brandId, request);
        requireOwnedSquad(brandId, squadId, request, WorkspaceRole.EDITOR, WorkspaceRole.ADMIN);
        String senderName = (profile.getBrandName() != null && !profile.getBrandName().isBlank())
                ? profile.getBrandName() : "Brand Team";
        return saveMessage(squadId, brandId, senderName, "BRAND",
                body == null ? "" : body.getOrDefault("message", ""),
                body == null ? "" : body.getOrDefault("linkUrl", ""),
                body == null ? "" : body.getOrDefault("photoUrl", ""));
    }

    @PostMapping("/api/v1/brand/{brandId}/squads/{squadId}/messages/upload")
    @ResponseStatus(HttpStatus.CREATED)
    public SquadGroupMessage uploadBrandSquadPhoto(@PathVariable("brandId") Long brandId,
                                                   @PathVariable("squadId") Long squadId,
                                                   @RequestParam(value = "photo", required = false) MultipartFile photo,
                                                   @RequestParam(value = "message", required = false, defaultValue = "") String message,
                                                   @RequestParam(value = "linkUrl", required = false, defaultValue = "") String linkUrl,
                                                   HttpServletRequest request) {
        BrandProfile profile = requireOwnedBrand(brandId, request);
        requireOwnedSquad(brandId, squadId, request, WorkspaceRole.EDITOR, WorkspaceRole.ADMIN);
        String photoUrl = storePhotoIfPresent(photo);
        String senderName = (profile.getBrandName() != null && !profile.getBrandName().isBlank())
                ? profile.getBrandName() : "Brand Team";
        return saveMessage(squadId, brandId, senderName, "BRAND", message, linkUrl, photoUrl);
    }

    @GetMapping("/api/professional/squad-groups")
    public List<Map<String, Object>> listProfessionalGroups(HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        Optional<TalentProfile> talentOpt = talentRepo.findByAccountEmailIgnoreCase(me.getEmail());
        if (talentOpt.isEmpty()) return List.of();
        String tid = String.valueOf(talentOpt.get().getId());

        Map<Long, String> brandNames = new HashMap<>();
        brandRepo.findAll().forEach(b -> brandNames.put(b.getId(),
                b.getBrandName() != null && !b.getBrandName().isBlank() ? b.getBrandName() : "Brand #" + b.getId()));

        List<Map<String, Object>> out = new ArrayList<>();
        for (InfluencerTeamSquad sq : squadRepo.findAll()) {
            Set<String> ids = parseIds(sq.getTalentIds());
            if (ids.contains(tid)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", sq.getId());
                m.put("squadName", sq.getSquadName());
                m.put("brandId", sq.getBrandId());
                m.put("brandName", brandNames.getOrDefault(sq.getBrandId(), "Brand Partner"));
                m.put("combinedBudget", sq.getCombinedBudget());
                m.put("memberCount", ids.size() + 1);
                out.add(m);
            }
        }
        return out;
    }

    @GetMapping("/api/professional/squad-groups/{squadId}/messages")
    public List<SquadGroupMessage> listProSquadMessages(@PathVariable("squadId") Long squadId, HttpServletRequest request) {
        requireMemberSquad(squadId, request);
        return messageRepo.findBySquadIdOrderBySentAtAscIdAsc(squadId);
    }

    @PostMapping("/api/professional/squad-groups/{squadId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public SquadGroupMessage postProSquadMessage(@PathVariable("squadId") Long squadId,
                                                 @RequestBody Map<String, String> body,
                                                 HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        InfluencerTeamSquad squad = requireMemberSquad(squadId, request);
        String senderName = me.getFullName() != null && !me.getFullName().isBlank() ? me.getFullName() : "Creator";
        return saveMessage(squadId, squad.getBrandId(), senderName, "CREATOR",
                body == null ? "" : body.getOrDefault("message", ""),
                body == null ? "" : body.getOrDefault("linkUrl", ""),
                body == null ? "" : body.getOrDefault("photoUrl", ""));
    }

    @PostMapping("/api/professional/squad-groups/{squadId}/messages/upload")
    @ResponseStatus(HttpStatus.CREATED)
    public SquadGroupMessage uploadProSquadPhoto(@PathVariable("squadId") Long squadId,
                                                 @RequestParam(value = "photo", required = false) MultipartFile photo,
                                                 @RequestParam(value = "message", required = false, defaultValue = "") String message,
                                                 @RequestParam(value = "linkUrl", required = false, defaultValue = "") String linkUrl,
                                                 HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        InfluencerTeamSquad squad = requireMemberSquad(squadId, request);
        String photoUrl = storePhotoIfPresent(photo);
        String senderName = me.getFullName() != null && !me.getFullName().isBlank() ? me.getFullName() : "Creator";
        return saveMessage(squadId, squad.getBrandId(), senderName, "CREATOR", message, linkUrl, photoUrl);
    }

    private SquadGroupMessage saveMessage(Long squadId, Long brandId, String senderName, String senderRole,
                                          String message, String linkUrl, String photoUrl) {
        String cleanMsg = message == null ? "" : message.trim();
        String cleanLink = linkUrl == null ? "" : linkUrl.trim();
        String cleanPhoto = photoUrl == null ? "" : photoUrl.trim();
        if (cleanMsg.isEmpty() && cleanLink.isEmpty() && cleanPhoto.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a message, link, or photo.");
        }
        SquadGroupMessage msg = new SquadGroupMessage();
        msg.setSquadId(squadId);
        msg.setBrandId(brandId);
        msg.setSenderName(senderName);
        msg.setSenderRole(senderRole);
        msg.setMessage(cleanMsg);
        msg.setLinkUrl(cleanLink);
        msg.setPhotoUrl(cleanPhoto);
        msg.setSentAt(LocalDateTime.now());
        return messageRepo.save(msg);
    }

    private String storePhotoIfPresent(MultipartFile photo) {
        if (photo == null || photo.isEmpty()) return "";
        String original = photo.getOriginalFilename() != null ? photo.getOriginalFilename() : "photo.jpg";
        String safe = original.replaceAll("[^A-Za-z0-9._-]", "_");
        String stored = UUID.randomUUID().toString().substring(0, 8) + "_" + safe;
        try {
            Path dir = Paths.get(uploadDir, "squad-chat").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Files.copy(photo.getInputStream(), dir.resolve(stored), StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/squad-chat/" + stored;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save photo.");
        }
    }

    private BrandProfile requireOwnedBrand(Long brandId, HttpServletRequest request) {
        return accessService.requireAccess(request, brandId).brand();
    }

    private InfluencerTeamSquad requireOwnedSquad(Long brandId, Long squadId, HttpServletRequest request, WorkspaceRole... roles) {
        accessService.requireAccess(request, brandId, roles);
        InfluencerTeamSquad squad = squadRepo.findById(squadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team squad not found."));
        if (!Objects.equals(squad.getBrandId(), brandId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Team does not belong to this brand.");
        }
        return squad;
    }

    private InfluencerTeamSquad requireMemberSquad(Long squadId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        TalentProfile talent = talentRepo.findByAccountEmailIgnoreCase(me.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Creator profile not found."));
        InfluencerTeamSquad squad = squadRepo.findById(squadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team squad not found."));
        if (!parseIds(squad.getTalentIds()).contains(String.valueOf(talent.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this team group.");
        }
        return squad;
    }

    private Set<String> parseIds(String raw) {
        Set<String> ids = new HashSet<>();
        if (raw == null) return ids;
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) ids.add(trimmed);
        }
        return ids;
    }
}
