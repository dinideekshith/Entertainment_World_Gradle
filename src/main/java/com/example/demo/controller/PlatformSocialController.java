package com.example.demo.controller;

import com.example.demo.model.*;
import com.example.demo.repository.*;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/platform")
public class PlatformSocialController {

    private final SessionAuthService sessionAuthService;
    private final UserAccountRepository userAccountRepository;
    private final SavedWishlistItemRepository wishlistRepository;
    private final UserFollowRepository followRepository;
    private final UserLikeRepository likeRepository;
    private final NetworkConnectionRepository networkConnectionRepository;
    private final ProfessionalVideoRepository videoRepository;
    private final UserSubscriptionRepository subscriptionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final VendorNotificationRepository notificationRepository;

    public PlatformSocialController(
            SessionAuthService sessionAuthService,
            UserAccountRepository userAccountRepository,
            SavedWishlistItemRepository wishlistRepository,
            UserFollowRepository followRepository,
            UserLikeRepository likeRepository,
            NetworkConnectionRepository networkConnectionRepository,
            ProfessionalVideoRepository videoRepository,
            UserSubscriptionRepository subscriptionRepository,
            ChatMessageRepository chatMessageRepository,
            SupportTicketRepository supportTicketRepository,
            VendorNotificationRepository notificationRepository
    ) {
        this.sessionAuthService = sessionAuthService;
        this.userAccountRepository = userAccountRepository;
        this.wishlistRepository = wishlistRepository;
        this.followRepository = followRepository;
        this.likeRepository = likeRepository;
        this.networkConnectionRepository = networkConnectionRepository;
        this.videoRepository = videoRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.notificationRepository = notificationRepository;
    }

    // ==================== WISHLIST / SAVED ====================

    @GetMapping("/wishlist")
    public List<SavedWishlistItem> listWishlist(HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request);
        return wishlistRepository.findByUserOrderByCreatedAtDesc(user);
    }

    @PostMapping("/wishlist")
    public SavedWishlistItem saveToWishlist(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request);
        String itemType = String.valueOf(body.getOrDefault("itemType", "SERVICE"));
        Long targetId = Long.valueOf(String.valueOf(body.get("targetId")));
        if (wishlistRepository.existsByUserAndItemTypeAndTargetId(user, itemType, targetId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already saved in your wishlist.");
        }
        SavedWishlistItem item = new SavedWishlistItem();
        item.setUser(user);
        item.setItemType(itemType);
        item.setTargetId(targetId);
        item.setTitle(String.valueOf(body.getOrDefault("title", "Saved Item")));
        item.setSubtitle(body.get("subtitle") == null ? null : String.valueOf(body.get("subtitle")));
        item.setCreatedAt(LocalDateTime.now());
        return wishlistRepository.save(item);
    }

    @DeleteMapping("/wishlist/{id}")
    public Map<String, Boolean> removeWishlist(@PathVariable Long id, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request);
        SavedWishlistItem item = wishlistRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Saved item not found."));
        if (!item.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied.");
        }
        wishlistRepository.delete(item);
        return Map.of("deleted", true);
    }

    // ==================== FOLLOWERS & FOLLOWING ====================

    @GetMapping("/directory")
    public List<Map<String, Object>> directory(HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        return userAccountRepository.findAll().stream()
                .filter(u -> !u.getId().equals(me.getId()))
                .filter(u -> u.getRole() != UserRole.ADMIN && !u.isSuspended())
                .filter(u -> u.getVerificationStatus() == VerificationStatus.APPROVED)
                .map(u -> toMemberSummary(me, u))
                .toList();
    }

    private Map<String, Object> toMemberSummary(UserAccount me, UserAccount u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("organizationName", u.getOrganizationName() == null ? "" : u.getOrganizationName());
        m.put("role", u.getRole().name());
        m.put("roleDisplayName", u.getRole().getDisplayName());
        m.put("professionalCategory", u.getProfessionalCategory() == null ? "" : u.getProfessionalCategory());
        m.put("city", u.getCity() == null ? "" : u.getCity());
        m.put("bio", u.getPortfolioOrBio() == null ? "" : u.getPortfolioOrBio());
        m.put("profilePhotoUrl", com.example.demo.service.PortalBridgeService.buildPhotoUrl(u.getProfilePhotoFileName()));
        m.put("verified", u.getVerificationStatus() == VerificationStatus.APPROVED);
        m.put("followersCount", followRepository.countByFollowing(u));
        m.put("following", followRepository.findByFollowerAndFollowing(me, u).isPresent());
        m.put("likesCount", likeRepository.countByLikedUser(u));
        m.put("liked", likeRepository.findByLikerAndLikedUser(me, u).isPresent());
        String planTier = subscriptionRepository.findFirstByUserAndStatusOrderByIdDesc(u, "ACTIVE")
                .map(s -> s.getPlan() != null ? s.getPlan().getTier() : "FREE")
                .orElse("FREE");
        m.put("planTier", planTier);
        List<Map<String, Object>> reels = videoRepository.findByUserOrderByUploadedAtDescIdDesc(u).stream()
                .map(v -> Map.<String, Object>of(
                        "id", v.getId(),
                        "title", v.getTitle() == null ? "Showreel" : v.getTitle(),
                        "category", v.getCategory() == null ? "Showreel" : v.getCategory(),
                        "videoUrl", v.getVideoUrl() == null ? "" : v.getVideoUrl(),
                        "durationLabel", v.getDurationLabel() == null ? "" : v.getDurationLabel(),
                        "uploadedAt", v.getUploadedAt() == null ? "" : v.getUploadedAt().toString()
                ))
                .toList();
        m.put("videos", reels);
        m.put("videosCount", reels.size());

        NetworkConnection activeConn = resolveActiveConnection(me, u);
        if (activeConn == null) {
            m.put("connectionStatus", "NONE");
            m.put("connectionRequestId", null);
            m.put("canChat", false);
        } else if ("ACCEPTED".equalsIgnoreCase(activeConn.getStatus())) {
            m.put("connectionStatus", "ACCEPTED");
            m.put("connectionRequestId", activeConn.getId());
            m.put("canChat", true);
        } else if ("PENDING".equalsIgnoreCase(activeConn.getStatus())) {
            boolean sentByMe = activeConn.getRequester().getId().equals(me.getId());
            m.put("connectionStatus", sentByMe ? "PENDING_SENT" : "PENDING_RECEIVED");
            m.put("connectionRequestId", activeConn.getId());
            m.put("canChat", false);
        } else {
            m.put("connectionStatus", "NONE");
            m.put("connectionRequestId", null);
            m.put("canChat", false);
        }
        return m;
    }

    private NetworkConnection resolveActiveConnection(UserAccount me, UserAccount other) {
        List<NetworkConnection> between = networkConnectionRepository.findBetweenUsers(me, other);
        return between.stream()
                .filter(nc -> "ACCEPTED".equalsIgnoreCase(nc.getStatus()))
                .findFirst()
                .orElseGet(() -> between.stream()
                        .filter(nc -> "PENDING".equalsIgnoreCase(nc.getStatus()))
                        .findFirst()
                        .orElse(null));
    }

    @PostMapping("/follow/{targetId}")
    public Map<String, Object> follow(@PathVariable Long targetId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        UserAccount target = userAccountRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (me.getId().equals(target.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot follow yourself.");
        }
        if (followRepository.findByFollowerAndFollowing(me, target).isEmpty()) {
            followRepository.save(new UserFollow(me, target));
            notificationRepository.save(new VendorNotification(
                    target,
                    "New Follower",
                    me.getFullName() + " (" + me.getRole().getDisplayName() + ") started following you.",
                    "NEW_FOLLOWER",
                    me.getId()
            ));
        }
        return Map.of("following", true, "followersCount", followRepository.countByFollowing(target));
    }

    @DeleteMapping("/follow/{targetId}")
    public Map<String, Object> unfollow(@PathVariable Long targetId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        UserAccount target = userAccountRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        followRepository.findByFollowerAndFollowing(me, target).ifPresent(followRepository::delete);
        return Map.of("following", false, "followersCount", followRepository.countByFollowing(target));
    }

    @PostMapping("/like/{targetId}")
    public Map<String, Object> like(@PathVariable Long targetId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        UserAccount target = userAccountRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (me.getId().equals(target.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot like your own profile.");
        }
        if (likeRepository.findByLikerAndLikedUser(me, target).isEmpty()) {
            likeRepository.save(new UserLike(me, target));
            notificationRepository.save(new VendorNotification(
                    target,
                    "New Profile Like",
                    me.getFullName() + " (" + me.getRole().getDisplayName() + ") liked your profile.",
                    "NEW_LIKE",
                    me.getId()
            ));
        }
        return Map.of("liked", true, "likesCount", likeRepository.countByLikedUser(target));
    }

    @DeleteMapping("/like/{targetId}")
    public Map<String, Object> unlike(@PathVariable Long targetId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        UserAccount target = userAccountRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        likeRepository.findByLikerAndLikedUser(me, target).ifPresent(likeRepository::delete);
        return Map.of("liked", false, "likesCount", likeRepository.countByLikedUser(target));
    }

    // ==================== MY NETWORK MUTUAL CONNECTIONS ====================

    @GetMapping("/network")
    public Map<String, Object> networkOverview(HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);

        List<NetworkConnection> accepted = networkConnectionRepository.findAcceptedForUser(me);
        Set<Long> connectedUserIds = new LinkedHashSet<>();
        List<Map<String, Object>> connections = new ArrayList<>();
        for (NetworkConnection nc : accepted) {
            UserAccount other = nc.getRequester().getId().equals(me.getId()) ? nc.getRecipient() : nc.getRequester();
            if (other.getRole() == UserRole.ADMIN || other.isSuspended()
                    || other.getVerificationStatus() != VerificationStatus.APPROVED
                    || !connectedUserIds.add(other.getId())) {
                continue;
            }
            Map<String, Object> row = toMemberSummary(me, other);
            row.put("connectionId", nc.getId());
            row.put("connectedAt", String.valueOf(nc.getRespondedAt() != null ? nc.getRespondedAt() : nc.getCreatedAt()));
            connections.add(row);
        }

        List<Map<String, Object>> incomingRequests = networkConnectionRepository
                .findByRecipientAndStatusOrderByCreatedAtDesc(me, "PENDING").stream()
                .filter(nc -> !connectedUserIds.contains(nc.getRequester().getId()))
                .map(nc -> {
                    Map<String, Object> row = toMemberSummary(me, nc.getRequester());
                    row.put("requestId", nc.getId());
                    row.put("requestedAt", String.valueOf(nc.getCreatedAt()));
                    return row;
                })
                .toList();

        List<Map<String, Object>> outgoingRequests = networkConnectionRepository
                .findByRequesterAndStatusOrderByCreatedAtDesc(me, "PENDING").stream()
                .filter(nc -> !connectedUserIds.contains(nc.getRecipient().getId()))
                .map(nc -> {
                    Map<String, Object> row = toMemberSummary(me, nc.getRecipient());
                    row.put("requestId", nc.getId());
                    row.put("requestedAt", String.valueOf(nc.getCreatedAt()));
                    return row;
                })
                .toList();

        Set<Long> pendingIds = new HashSet<>();
        incomingRequests.forEach(m -> pendingIds.add((Long) m.get("id")));
        outgoingRequests.forEach(m -> pendingIds.add((Long) m.get("id")));

        List<Map<String, Object>> discover = userAccountRepository.findAll().stream()
                .filter(u -> !u.getId().equals(me.getId()))
                .filter(u -> u.getRole() != UserRole.ADMIN && !u.isSuspended())
                .filter(u -> u.getVerificationStatus() == VerificationStatus.APPROVED)
                .filter(u -> !connectedUserIds.contains(u.getId()) && !pendingIds.contains(u.getId()))
                .map(u -> toMemberSummary(me, u))
                .toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("connections", connections);
        out.put("incomingRequests", incomingRequests);
        out.put("outgoingRequests", outgoingRequests);
        out.put("discover", discover);
        return out;
    }

    @PostMapping("/network/connect/{targetId}")
    public Map<String, Object> requestConnection(@PathVariable Long targetId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        UserAccount target = userAccountRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found."));
        if (me.getId().equals(target.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot connect with yourself.");
        }

        List<NetworkConnection> existing = networkConnectionRepository.findBetweenUsers(me, target);
        Optional<NetworkConnection> acceptedOpt = existing.stream()
                .filter(nc -> "ACCEPTED".equalsIgnoreCase(nc.getStatus()))
                .findFirst();
        if (acceptedOpt.isPresent()) {
            return Map.of("status", "ACCEPTED", "requestId", acceptedOpt.get().getId(), "mutual", true);
        }

        // If the target already sent a pending request to me, sending a request back mutually accepts it.
        Optional<NetworkConnection> inversePending = existing.stream()
                .filter(nc -> "PENDING".equalsIgnoreCase(nc.getStatus()) && nc.getRequester().getId().equals(target.getId()))
                .findFirst();
        if (inversePending.isPresent()) {
            NetworkConnection nc = inversePending.get();
            nc.setStatus("ACCEPTED");
            nc.setRespondedAt(LocalDateTime.now());
            NetworkConnection saved = networkConnectionRepository.save(nc);
            notifyMutualAcceptance(target, me, saved.getId());
            return Map.of("status", "ACCEPTED", "requestId", saved.getId(), "mutual", true);
        }

        Optional<NetworkConnection> myPending = existing.stream()
                .filter(nc -> "PENDING".equalsIgnoreCase(nc.getStatus()) && nc.getRequester().getId().equals(me.getId()))
                .findFirst();
        if (myPending.isPresent()) {
            return Map.of("status", "PENDING", "requestId", myPending.get().getId(), "mutual", false);
        }

        NetworkConnection nc = networkConnectionRepository.findByRequesterAndRecipient(me, target)
                .orElseGet(NetworkConnection::new);
        nc.setRequester(me);
        nc.setRecipient(target);
        nc.setStatus("PENDING");
        nc.setCreatedAt(LocalDateTime.now());
        nc.setRespondedAt(null);
        NetworkConnection saved = networkConnectionRepository.save(nc);

        notificationRepository.save(new VendorNotification(
                target,
                "New Connection Request",
                me.getFullName() + " (" + me.getRole().getDisplayName() + ") wants to connect with you in My Network.",
                "CONNECTION_REQUEST",
                saved.getId()
        ));
        return Map.of("status", "PENDING", "requestId", saved.getId(), "mutual", false);
    }

    @PostMapping("/network/requests/{requestId}/accept")
    public Map<String, Object> acceptConnection(@PathVariable Long requestId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        NetworkConnection nc = networkConnectionRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Connection request not found."));
        if (!nc.getRecipient().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the recipient can accept this connection request.");
        }
        nc.setStatus("ACCEPTED");
        nc.setRespondedAt(LocalDateTime.now());
        NetworkConnection saved = networkConnectionRepository.save(nc);
        notifyMutualAcceptance(nc.getRequester(), me, saved.getId());
        return Map.of("status", "ACCEPTED", "requestId", saved.getId(), "mutual", true);
    }

    @PostMapping("/network/requests/{requestId}/decline")
    public Map<String, Object> declineConnection(@PathVariable Long requestId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        NetworkConnection nc = networkConnectionRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Connection request not found."));
        if (!nc.getRecipient().getId().equals(me.getId()) && !nc.getRequester().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied.");
        }
        nc.setStatus("DECLINED");
        nc.setRespondedAt(LocalDateTime.now());
        NetworkConnection saved = networkConnectionRepository.save(nc);
        return Map.of("status", "DECLINED", "requestId", saved.getId(), "mutual", false);
    }

    @DeleteMapping("/network/connections/{targetId}")
    public Map<String, Object> removeConnection(@PathVariable Long targetId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        UserAccount target = userAccountRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found."));
        List<NetworkConnection> between = networkConnectionRepository.findBetweenUsers(me, target);
        if (!between.isEmpty()) {
            networkConnectionRepository.deleteAll(between);
        }
        return Map.of("removed", true);
    }

    private void notifyMutualAcceptance(UserAccount requester, UserAccount acceptor, Long connectionId) {
        notificationRepository.save(new VendorNotification(
                requester,
                "Connection Request Accepted",
                acceptor.getFullName() + " accepted your connection request. You can now chat in My Network.",
                "CONNECTION_ACCEPTED",
                connectionId
        ));
    }

    private void requireMutualConnection(UserAccount me, UserAccount other) {
        if (me.getId().equals(other.getId()) || !networkConnectionRepository.existsAcceptedBetween(me, other)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Both members must mutually accept a connection in My Network before chatting."
            );
        }
    }

    // ==================== SHARED CHAT ====================

    @GetMapping("/chat/{otherUserId}")
    public List<Map<String, Object>> getConversation(@PathVariable Long otherUserId, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        UserAccount other = userAccountRepository.findById(otherUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipient not found."));
        requireMutualConnection(me, other);
        return chatMessageRepository.findConversation(me, other).stream()
                .map(m -> Map.<String, Object>of(
                        "id", m.getId(),
                        "senderId", m.getSender().getId(),
                        "senderName", m.getSender().getFullName(),
                        "messageText", m.getMessageText(),
                        "sentAt", String.valueOf(m.getSentAt())
                ))
                .toList();
    }

    @PostMapping("/chat")
    public Map<String, Object> sendMessage(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        Long recipientId = Long.valueOf(String.valueOf(body.get("recipientId")));
        String text = String.valueOf(body.getOrDefault("messageText", "")).trim();
        if (text.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty.");
        }
        UserAccount recipient = userAccountRepository.findById(recipientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipient not found."));
        requireMutualConnection(me, recipient);

        ChatMessage msg = new ChatMessage();
        msg.setSender(me);
        msg.setRecipient(recipient);
        msg.setContextType(String.valueOf(body.getOrDefault("contextType", "GENERAL")));
        msg.setMessageText(text);
        msg.setSentAt(LocalDateTime.now());
        ChatMessage saved = chatMessageRepository.save(msg);

        notificationRepository.save(new VendorNotification(
                recipient,
                "New Message from " + me.getFullName(),
                text.length() > 100 ? text.substring(0, 100) + "..." : text,
                "NEW_MESSAGE",
                me.getId()
        ));

        return Map.of(
                "id", saved.getId(),
                "senderId", me.getId(),
                "senderName", me.getFullName(),
                "messageText", saved.getMessageText(),
                "sentAt", String.valueOf(saved.getSentAt())
        );
    }

    // ==================== SUPPORT TICKETS ====================

    @GetMapping("/support")
    public List<SupportTicket> myTickets(HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        return supportTicketRepository.findByUserOrderByCreatedAtDesc(me);
    }

    @PostMapping("/support")
    public SupportTicket createTicket(@RequestBody Map<String, String> body, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        SupportTicket t = new SupportTicket();
        t.setUser(me);
        t.setSubject(body.getOrDefault("subject", "Support Request"));
        t.setDescription(body.getOrDefault("description", ""));
        t.setStatus("OPEN");
        t.setCreatedAt(LocalDateTime.now());
        return supportTicketRepository.save(t);
    }

    // ==================== REFERRAL CODE SYSTEM ====================

    @GetMapping("/referral")
    public Map<String, Object> myReferral(HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        String code = com.example.demo.service.PortalBridgeService.ensureReferralCode(me, userAccountRepository);
        List<Map<String, Object>> referredUsers = userAccountRepository
                .findByReferredByCodeIgnoreCaseOrderByIdDesc(code).stream()
                .map(u -> Map.<String, Object>of(
                        "id", u.getId(),
                        "fullName", u.getFullName(),
                        "role", u.getRole().getDisplayName(),
                        "createdAt", u.getCreatedAt() == null ? "" : u.getCreatedAt().toString()
                )).toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("referralCode", me.getReferralCode());
        out.put("referralCount", Math.max(me.getReferralCount(), referredUsers.size()));
        out.put("referredByCode", me.getReferredByCode() == null ? "" : me.getReferredByCode());
        out.put("referredUsers", referredUsers);
        return out;
    }

    @PostMapping("/referral/apply")
    public Map<String, Object> applyReferral(@RequestBody Map<String, String> body, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request);
        if (me.getReferredByCode() != null && !me.getReferredByCode().isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied referral code: " + me.getReferredByCode());
        }
        String code = body.getOrDefault("referralCode", "").trim().toUpperCase(java.util.Locale.ROOT);
        if (code.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a referral code.");
        }
        UserAccount referrer = userAccountRepository.findByReferralCodeIgnoreCase(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid referral code."));
        if (referrer.getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot apply your own referral code.");
        }

        me.setReferredByCode(referrer.getReferralCode());
        referrer.setReferralCount(referrer.getReferralCount() + 1);
        userAccountRepository.save(me);
        userAccountRepository.save(referrer);

        notificationRepository.save(new VendorNotification(
                referrer,
                "New Referral Joined!",
                me.getFullName() + " (" + me.getRole().getDisplayName() + ") used your referral code " + referrer.getReferralCode() + ".",
                "REFERRAL_JOINED",
                me.getId()
        ));

        return Map.of(
                "applied", true,
                "referredByCode", referrer.getReferralCode(),
                "referrerName", referrer.getFullName()
        );
    }
}
