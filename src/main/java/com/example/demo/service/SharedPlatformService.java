package com.example.demo.service;

import com.example.demo.model.*;
import com.example.demo.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class SharedPlatformService {

    private static final String MODULE = "SHARED_PLATFORM";
    private static final Set<String> TICKET_STATUSES = Set.of("OPEN", "IN_PROGRESS", "WAITING_FOR_USER", "RESOLVED", "CLOSED");

    private final VendorNotificationRepository notificationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final BookingReviewRepository reviewRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final SupportTicketReplyRepository supportTicketReplyRepository;
    private final UserAccountRepository userAccountRepository;
    private final VenueBookingRepository venueBookingRepository;
    private final CategoryVendorBookingRepository categoryVendorBookingRepository;
    private final EventProfessionalBookingRepository profBookingRepository;
    private final AuditLogService auditLogService;

    public SharedPlatformService(
            VendorNotificationRepository notificationRepository,
            ChatMessageRepository chatMessageRepository,
            BookingReviewRepository reviewRepository,
            SupportTicketRepository supportTicketRepository,
            SupportTicketReplyRepository supportTicketReplyRepository,
            UserAccountRepository userAccountRepository,
            VenueBookingRepository venueBookingRepository,
            CategoryVendorBookingRepository categoryVendorBookingRepository,
            EventProfessionalBookingRepository profBookingRepository,
            AuditLogService auditLogService) {
        this.notificationRepository = notificationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.reviewRepository = reviewRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.supportTicketReplyRepository = supportTicketReplyRepository;
        this.userAccountRepository = userAccountRepository;
        this.venueBookingRepository = venueBookingRepository;
        this.categoryVendorBookingRepository = categoryVendorBookingRepository;
        this.profBookingRepository = profBookingRepository;
        this.auditLogService = auditLogService;
    }

    // ==================== 1. SHARED NOTIFICATIONS ====================

    public Map<String, Object> listNotifications(
            UserAccount user, String category, Boolean unreadOnly, LocalDate fromDate, LocalDate toDate, int page, int size) {
        String catNorm = norm(category);
        List<VendorNotification> all = notificationRepository.findByRecipientOrderByCreatedAtDesc(user);
        long unreadCount = all.stream().filter(n -> !n.isReadFlag()).count();

        List<VendorNotification> filtered = all.stream()
                .filter(n -> catNorm.isEmpty() || (n.getType() != null && n.getType().toLowerCase().contains(catNorm)))
                .filter(n -> unreadOnly == null || !unreadOnly || !n.isReadFlag())
                .filter(n -> fromDate == null || (n.getCreatedAt() != null && !n.getCreatedAt().toLocalDate().isBefore(fromDate)))
                .filter(n -> toDate == null || (n.getCreatedAt() != null && !n.getCreatedAt().toLocalDate().isAfter(toDate)))
                .toList();

        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        int fromIdx = Math.min(safePage * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("unreadCount", unreadCount);
        res.put("totalCount", filtered.size());
        res.put("page", safePage);
        res.put("size", safeSize);
        res.put("items", filtered.subList(fromIdx, toIdx).stream().map(this::toNotificationMap).toList());
        return res;
    }

    public Map<String, Object> getUnreadNotificationCount(UserAccount user) {
        long count = notificationRepository.findByRecipientOrderByCreatedAtDesc(user).stream()
                .filter(n -> !n.isReadFlag()).count();
        return Map.of("unreadCount", count);
    }

    @Transactional
    public Map<String, Object> markNotificationRead(UserAccount user, Long id) {
        VendorNotification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
        if (!n.getRecipient().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify another user's notification.");
        }
        n.setReadFlag(true);
        return toNotificationMap(notificationRepository.save(n));
    }

    @Transactional
    public Map<String, Object> markAllNotificationsRead(UserAccount user) {
        List<VendorNotification> unread = notificationRepository.findByRecipientOrderByCreatedAtDesc(user).stream()
                .filter(n -> !n.isReadFlag()).toList();
        for (VendorNotification n : unread) {
            n.setReadFlag(true);
        }
        notificationRepository.saveAll(unread);
        return Map.of("markedRead", unread.size(), "unreadCount", 0);
    }

    // ==================== 2. SHARED MESSAGING ====================

    public List<Map<String, Object>> listMessagingContacts(UserAccount me, String roleFilter, String q) {
        String rNorm = norm(roleFilter);
        String qNorm = norm(q);
        return userAccountRepository.findAll().stream()
                .filter(u -> !u.getId().equals(me.getId()))
                .filter(u -> !u.isSuspended())
                .filter(u -> u.getVerificationStatus() == VerificationStatus.APPROVED)
                .filter(u -> rNorm.isEmpty() || u.getRole().name().equalsIgnoreCase(rNorm))
                .filter(u -> qNorm.isEmpty()
                        || containsIgnoreCase(u.getFullName(), qNorm)
                        || containsIgnoreCase(u.getOrganizationName(), qNorm)
                        || containsIgnoreCase(u.getProfessionalCategory(), qNorm))
                .limit(60)
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("displayName", u.getOrganizationName() != null && !u.getOrganizationName().isBlank()
                            ? u.getOrganizationName() : u.getFullName());
                    m.put("role", u.getRole().name());
                    m.put("roleDisplay", u.getRole().getDisplayName());
                    m.put("category", u.getProfessionalCategory());
                    m.put("city", u.getCity());
                    return m;
                }).toList();
    }

    public Map<String, Object> getUnreadMessageCount(UserAccount me) {
        long count = chatMessageRepository.findByRecipientAndReadFlagFalse(me).size();
        return Map.of("unreadCount", count);
    }

    public List<Map<String, Object>> listConversations(UserAccount me) {
        List<ChatMessage> all = chatMessageRepository.findAll().stream()
                .filter(m -> m.getSender().getId().equals(me.getId()) || m.getRecipient().getId().equals(me.getId()))
                .sorted(Comparator.comparing(ChatMessage::getSentAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        Map<Long, Map<String, Object>> byPartner = new LinkedHashMap<>();
        for (ChatMessage m : all) {
            UserAccount partner = m.getSender().getId().equals(me.getId()) ? m.getRecipient() : m.getSender();
            Map<String, Object> entry = byPartner.get(partner.getId());
            if (entry == null) {
                entry = new LinkedHashMap<>();
                entry.put("partnerId", partner.getId());
                entry.put("partnerName", partner.getOrganizationName() != null && !partner.getOrganizationName().isBlank()
                        ? partner.getOrganizationName() : partner.getFullName());
                entry.put("partnerRole", partner.getRole().getDisplayName());
                entry.put("lastMessage", m.getMessageText());
                entry.put("lastSentAt", m.getSentAt() != null ? m.getSentAt().toString() : null);
                entry.put("unreadCount", 0L);
                byPartner.put(partner.getId(), entry);
            }
            if (m.getRecipient().getId().equals(me.getId()) && !m.isReadFlag()) {
                entry.put("unreadCount", ((Long) entry.get("unreadCount")) + 1L);
            }
        }
        return new ArrayList<>(byPartner.values());
    }

    @Transactional
    public List<Map<String, Object>> getConversationWith(UserAccount me, Long partnerId) {
        UserAccount partner = userAccountRepository.findById(partnerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        List<ChatMessage> msgs = chatMessageRepository.findConversation(me, partner);
        List<ChatMessage> toMark = new ArrayList<>();
        for (ChatMessage m : msgs) {
            if (m.getRecipient().getId().equals(me.getId()) && !m.isReadFlag()) {
                m.setReadFlag(true);
                toMark.add(m);
            }
        }
        if (!toMark.isEmpty()) chatMessageRepository.saveAll(toMark);
        return msgs.stream().map(m -> toChatMap(m, me.getId())).toList();
    }

    @Transactional
    public Map<String, Object> sendMessageTo(UserAccount me, Long partnerId, Map<String, Object> body) {
        if (me.getId().equals(partnerId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot send a message to yourself.");
        }
        UserAccount recipient = userAccountRepository.findById(partnerId)
                .filter(u -> !u.isSuspended())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipient not found."));
        String text = requireNonBlank(str(body.get("messageText")), "messageText");
        if (text.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot exceed 1000 characters.");
        }

        ChatMessage msg = new ChatMessage();
        msg.setSender(me);
        msg.setRecipient(recipient);
        msg.setContextType(strOrDefault(body.get("contextType"), "GENERAL").toUpperCase());
        msg.setContextId(toLong(body.get("contextId")));
        msg.setMessageText(text);
        msg.setReadFlag(false);
        msg.setSentAt(LocalDateTime.now());
        ChatMessage saved = chatMessageRepository.save(msg);

        notificationRepository.save(new VendorNotification(
                recipient,
                "New Message from " + me.getFullName(),
                text.length() > 120 ? text.substring(0, 120) + "..." : text,
                "PLATFORM_MESSAGE",
                saved.getId()
        ));

        return toChatMap(saved, me.getId());
    }

    // ==================== 3. SHARED REVIEWS & RATINGS ====================

    public Map<String, Object> listReviews(String targetTypeRaw, Long targetId) {
        String targetType = requireNonBlank(targetTypeRaw, "targetType").toUpperCase();
        if (targetId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "targetId is required.");
        List<BookingReview> list = reviewRepository.findByTargetTypeAndTargetIdOrderByIdDesc(targetType, targetId);
        double avg = list.stream().mapToInt(BookingReview::getRating).average().orElse(0.0);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("targetType", targetType);
        res.put("targetId", targetId);
        res.put("reviewCount", list.size());
        res.put("averageRating", Math.round(avg * 10.0) / 10.0);
        res.put("reviews", list.stream().map(this::toReviewMap).toList());
        return res;
    }

    public List<Map<String, Object>> listMyReviews(UserAccount me) {
        return reviewRepository.findByReviewerOrderByIdDesc(me).stream().map(this::toReviewMap).toList();
    }

    @Transactional
    public Map<String, Object> submitReview(UserAccount me, Map<String, Object> body) {
        String targetType = requireNonBlank(str(body.get("targetType")), "targetType").toUpperCase();
        Long bookingId = toLong(body.get("bookingId"));
        if (bookingId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bookingId is required.");
        Integer rating = toNullableInt(body.get("rating"));
        if (rating == null || rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5.");
        }
        String title = requireNonBlank(str(body.get("title")), "Review title");
        String description = trimOrNull(str(body.get("description")));

        if (reviewRepository.existsByReviewerAndTargetTypeAndBookingId(me, targetType, bookingId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this completed booking.");
        }

        Long targetId;
        switch (targetType) {
            case "VENUE" -> {
                VenueBooking vb = venueBookingRepository.findById(bookingId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venue booking not found."));
                if (!"COMPLETED".equalsIgnoreCase(vb.getStatus())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Reviews can only be submitted after booking completion.");
                }
                if (vb.getRequester() == null || !vb.getRequester().getId().equals(me.getId())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the booking requester can review this venue booking.");
                }
                targetId = vb.getVenue().getId();
            }
            case "SERVICE_VENDOR" -> {
                CategoryVendorBooking cb = categoryVendorBookingRepository.findById(bookingId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service vendor booking not found."));
                if (!"COMPLETED".equalsIgnoreCase(cb.getStatus())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Reviews can only be submitted after booking completion.");
                }
                if (cb.getOrganizer() == null || !cb.getOrganizer().getId().equals(me.getId())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the booking client can review this service vendor booking.");
                }
                targetId = cb.getVendor().getId();
            }
            case "PROFESSIONAL" -> {
                EventProfessionalBooking pb = profBookingRepository.findById(bookingId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Professional booking not found."));
                if (!"COMPLETED".equalsIgnoreCase(pb.getStatus())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Reviews can only be submitted after booking completion.");
                }
                if (!pb.getOrganizer().getId().equals(me.getId())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the event organizer can review this professional booking.");
                }
                targetId = pb.getProfessional().getId();
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported targetType. Use VENUE, SERVICE_VENDOR, or PROFESSIONAL.");
        }

        BookingReview review = new BookingReview();
        review.setReviewer(me);
        review.setTargetType(targetType);
        review.setTargetId(targetId);
        review.setBookingId(bookingId);
        review.setRating(rating);
        review.setTitle(title);
        review.setDescription(description);
        review.setCreatedAt(LocalDateTime.now());
        BookingReview saved = reviewRepository.save(review);

        auditLogService.record(me, "SUBMIT_BOOKING_REVIEW", MODULE, saved.getId(), null, "CREATED",
                "Submitted " + rating + "-star review for " + targetType + " #" + targetId);
        return toReviewMap(saved);
    }

    // ==================== 4. SUPPORT TICKETS & HELP CENTER ====================

    public List<Map<String, Object>> listSupportTickets(UserAccount actor, String status, String category) {
        String st = norm(status);
        String cat = norm(category);
        List<SupportTicket> raw = actor.getRole() == UserRole.ADMIN
                ? supportTicketRepository.findAllByOrderByCreatedAtDesc()
                : supportTicketRepository.findByUserOrderByCreatedAtDesc(actor);
        return raw.stream()
                .filter(t -> st.isEmpty() || t.getStatus().equalsIgnoreCase(st))
                .filter(t -> cat.isEmpty() || (t.getCategory() != null && t.getCategory().equalsIgnoreCase(cat)))
                .map(t -> toTicketMap(t, false))
                .toList();
    }

    @Transactional
    public Map<String, Object> createSupportTicket(UserAccount user, Map<String, Object> body) {
        String subject = requireNonBlank(str(body.get("subject")), "Subject");
        String description = requireNonBlank(str(body.get("description")), "Description");
        String category = strOrDefault(body.get("category"), "GENERAL").toUpperCase();
        String priority = strOrDefault(body.get("priority"), "MEDIUM").toUpperCase();
        if (!Set.of("LOW", "MEDIUM", "HIGH", "URGENT").contains(priority)) priority = "MEDIUM";

        SupportTicket t = new SupportTicket();
        t.setTicketCode("TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        t.setUser(user);
        t.setSubject(subject);
        t.setDescription(description);
        t.setCategory(category);
        t.setPriority(priority);
        t.setStatus("OPEN");
        t.setCreatedAt(LocalDateTime.now());
        t.setUpdatedAt(LocalDateTime.now());
        SupportTicket saved = supportTicketRepository.save(t);

        auditLogService.record(user, "CREATE_SUPPORT_TICKET", MODULE, saved.getId(), null, "OPEN",
                "Created support ticket " + saved.getTicketCode() + ": " + subject);

        userAccountRepository.findByRoleInOrderByIdDesc(List.of(UserRole.ADMIN)).forEach(admin ->
                notificationRepository.save(new VendorNotification(
                        admin,
                        "New Support Ticket (" + saved.getTicketCode() + ")",
                        user.getFullName() + " (" + user.getRole().getDisplayName() + "): " + subject,
                        "SUPPORT_TICKET_OPEN",
                        saved.getId()
                )));
        return toTicketMap(saved, true);
    }

    public Map<String, Object> getSupportTicket(UserAccount actor, Long id) {
        SupportTicket t = supportTicketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support ticket not found."));
        if (actor.getRole() != UserRole.ADMIN && !t.getUser().getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access another user's support ticket.");
        }
        return toTicketMap(t, true);
    }

    @Transactional
    public Map<String, Object> replyToTicket(UserAccount actor, Long id, Map<String, Object> body) {
        SupportTicket t = supportTicketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support ticket not found."));
        if (actor.getRole() != UserRole.ADMIN && !t.getUser().getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot reply to another user's support ticket.");
        }
        String msg = requireNonBlank(str(body.get("message")), "Reply message");

        SupportTicketReply reply = new SupportTicketReply();
        reply.setTicket(t);
        reply.setSender(actor);
        reply.setMessage(msg);
        reply.setCreatedAt(LocalDateTime.now());
        supportTicketReplyRepository.save(reply);

        if (actor.getRole() == UserRole.ADMIN) {
            t.setAdminResponse(msg.length() > 500 ? msg.substring(0, 500) : msg);
            if ("OPEN".equals(t.getStatus())) t.setStatus("IN_PROGRESS");
            notificationRepository.save(new VendorNotification(
                    t.getUser(),
                    "Support Ticket Reply (" + (t.getTicketCode() != null ? t.getTicketCode() : "#" + t.getId()) + ")",
                    "Admin replied: " + (msg.length() > 120 ? msg.substring(0, 120) + "..." : msg),
                    "SUPPORT_TICKET_REPLY",
                    t.getId()
            ));
        }
        t.setUpdatedAt(LocalDateTime.now());
        SupportTicket saved = supportTicketRepository.save(t);
        auditLogService.record(actor, "SUPPORT_TICKET_REPLY", MODULE, saved.getId(), saved.getStatus(), saved.getStatus(),
                actor.getFullName() + " replied to ticket #" + saved.getId());
        return toTicketMap(saved, true);
    }

    @Transactional
    public Map<String, Object> updateTicketStatus(UserAccount admin, Long id, Map<String, Object> body) {
        SupportTicket t = supportTicketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support ticket not found."));
        String next = strOrDefault(body.get("status"), "").toUpperCase();
        if (!TICKET_STATUSES.contains(next)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ticket status.");
        }
        String prev = t.getStatus();
        t.setStatus(next);
        String resp = trimOrNull(str(body.get("adminResponse")));
        if (resp != null) t.setAdminResponse(resp);
        t.setUpdatedAt(LocalDateTime.now());
        SupportTicket saved = supportTicketRepository.save(t);

        auditLogService.record(admin, "SUPPORT_TICKET_STATUS", MODULE, saved.getId(), prev, next,
                "Admin updated ticket #" + saved.getId() + " to " + next);

        notificationRepository.save(new VendorNotification(
                saved.getUser(),
                "Support Ticket " + next + " (" + (saved.getTicketCode() != null ? saved.getTicketCode() : "#" + saved.getId()) + ")",
                "Your support ticket \"" + saved.getSubject() + "\" is now " + next + (resp != null ? ": " + resp : ""),
                "SUPPORT_TICKET_" + next,
                saved.getId()
        ));
        return toTicketMap(saved, true);
    }

    // ==================== 5. PROFILE & ACCOUNT PREFERENCES ====================

    public Map<String, Object> getOwnProfile(UserAccount user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", user.getId());
        m.put("fullName", user.getFullName());
        m.put("email", user.getEmail());
        m.put("role", user.getRole().name());
        m.put("roleDisplay", user.getRole().getDisplayName());
        m.put("professionalCategory", user.getProfessionalCategory());
        m.put("experienceCategory", user.getExperienceCategory());
        m.put("organizationName", user.getOrganizationName());
        m.put("phone", user.getPhone());
        m.put("city", user.getCity());
        m.put("portfolioOrBio", user.getPortfolioOrBio());
        m.put("verificationStatus", user.getVerificationStatus() != null ? user.getVerificationStatus().name() : "PENDING");
        m.put("suspended", user.isSuspended());
        return m;
    }

    @Transactional
    public Map<String, Object> updateOwnProfile(UserAccount user, Map<String, Object> body) {
        if (body.containsKey("fullName") && isNotBlank(str(body.get("fullName")))) {
            user.setFullName(str(body.get("fullName")).trim());
        }
        if (body.containsKey("phone")) user.setPhone(trimOrNull(str(body.get("phone"))));
        if (body.containsKey("city")) user.setCity(trimOrNull(str(body.get("city"))));
        if (body.containsKey("portfolioOrBio")) user.setPortfolioOrBio(trimOrNull(str(body.get("portfolioOrBio"))));
        if (body.containsKey("organizationName")) user.setOrganizationName(trimOrNull(str(body.get("organizationName"))));
        UserAccount saved = userAccountRepository.save(user);
        auditLogService.record(saved, "UPDATE_OWN_PROFILE", MODULE, saved.getId(), null, "UPDATED",
                "User updated own profile settings");
        return getOwnProfile(saved);
    }

    @Transactional
    public Map<String, Object> changeOwnPassword(UserAccount user, Map<String, Object> body) {
        String current = requireNonBlank(str(body.get("currentPassword")), "currentPassword");
        String next = requireNonBlank(str(body.get("newPassword")), "newPassword");
        if (!Objects.equals(user.getPassword(), current)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        if (next.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be at least 6 characters.");
        }
        user.setPassword(next);
        userAccountRepository.save(user);
        auditLogService.record(user, "CHANGE_PASSWORD", MODULE, user.getId(), null, "UPDATED",
                "User changed account password");
        return Map.of("success", true, "message", "Password updated successfully.");
    }

    // ==================== MAPPERS & HELPERS ====================

    private Map<String, Object> toNotificationMap(VendorNotification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("type", n.getType());
        m.put("referenceId", n.getReferenceId());
        m.put("read", n.isReadFlag());
        m.put("createdAt", n.getCreatedAt() != null ? n.getCreatedAt().toString() : null);
        return m;
    }

    private Map<String, Object> toChatMap(ChatMessage m, Long myId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", m.getId());
        map.put("senderId", m.getSender().getId());
        map.put("senderName", m.getSender().getFullName());
        map.put("recipientId", m.getRecipient().getId());
        map.put("recipientName", m.getRecipient().getFullName());
        map.put("contextType", m.getContextType());
        map.put("contextId", m.getContextId());
        map.put("messageText", m.getMessageText());
        map.put("read", m.isReadFlag());
        map.put("mine", m.getSender().getId().equals(myId));
        map.put("sentAt", m.getSentAt() != null ? m.getSentAt().toString() : null);
        return map;
    }

    private Map<String, Object> toReviewMap(BookingReview r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("reviewerId", r.getReviewer().getId());
        m.put("reviewerName", r.getReviewer().getFullName());
        m.put("targetType", r.getTargetType());
        m.put("targetId", r.getTargetId());
        m.put("bookingId", r.getBookingId());
        m.put("rating", r.getRating());
        m.put("title", r.getTitle());
        m.put("description", r.getDescription());
        m.put("createdAt", r.getCreatedAt() != null ? r.getCreatedAt().toString() : null);
        return m;
    }

    private Map<String, Object> toTicketMap(SupportTicket t, boolean includeReplies) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("ticketCode", t.getTicketCode() != null ? t.getTicketCode() : "TKT-" + t.getId());
        m.put("userId", t.getUser().getId());
        m.put("userName", t.getUser().getFullName());
        m.put("userRole", t.getUser().getRole().getDisplayName());
        m.put("subject", t.getSubject());
        m.put("description", t.getDescription());
        m.put("category", t.getCategory() != null ? t.getCategory() : "GENERAL");
        m.put("priority", t.getPriority() != null ? t.getPriority() : "MEDIUM");
        m.put("status", t.getStatus());
        m.put("adminResponse", t.getAdminResponse());
        m.put("createdAt", t.getCreatedAt() != null ? t.getCreatedAt().toString() : null);
        m.put("updatedAt", t.getUpdatedAt() != null ? t.getUpdatedAt().toString() : null);
        if (includeReplies) {
            m.put("replies", supportTicketReplyRepository.findByTicketOrderByCreatedAtAsc(t).stream().map(r -> {
                Map<String, Object> rm = new LinkedHashMap<>();
                rm.put("id", r.getId());
                rm.put("senderId", r.getSender().getId());
                rm.put("senderName", r.getSender().getFullName());
                rm.put("senderRole", r.getSender().getRole().getDisplayName());
                rm.put("message", r.getMessage());
                rm.put("createdAt", r.getCreatedAt() != null ? r.getCreatedAt().toString() : null);
                return rm;
            }).toList());
        }
        return m;
    }

    private String requireNonBlank(String val, String field) {
        if (val == null || val.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required.");
        return val.trim();
    }
    private String str(Object o) { return o == null ? null : String.valueOf(o); }
    private String strOrDefault(Object o, String def) {
        String s = str(o);
        return (s == null || s.isBlank()) ? def : s.trim();
    }
    private String trimOrNull(String s) { return (s == null || s.trim().isEmpty()) ? null : s.trim(); }
    private boolean isNotBlank(String s) { return s != null && !s.isBlank(); }
    private String norm(String s) { return s == null ? "" : s.trim().toLowerCase(); }
    private boolean containsIgnoreCase(String hay, String needle) { return hay != null && hay.toLowerCase().contains(needle); }
    private Long toLong(Object o) {
        if (o == null || String.valueOf(o).isBlank()) return null;
        try { return Long.parseLong(String.valueOf(o).trim()); } catch (Exception e) { return null; }
    }
    private Integer toNullableInt(Object o) {
        if (o == null || String.valueOf(o).isBlank()) return null;
        try { return Integer.parseInt(String.valueOf(o).trim()); } catch (Exception e) { return null; }
    }
}
