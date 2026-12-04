package com.example.demo.controller;

import com.example.demo.model.*;
import com.example.demo.repository.*;
import com.example.demo.service.RoleAuthService;
import com.example.demo.service.SessionAuthService;
import in.sp.main.entity.ArtistProfile;
import in.sp.main.entity.CastingCompany;
import in.sp.main.entity.CastingProject;
import in.sp.main.repository.ArtistProfileRepository;
import in.sp.main.repository.CastingCompanyRepository;
import in.sp.main.repository.CastingProjectRepository;
import in.sp.main.service.CastingMediaJsonHelper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Live database-backed REST API for the Users / Audience Dashboard.
 * Replaces all static catalog and localStorage state with real DB records.
 */
@RestController
@RequestMapping("/api/users/dashboard")
public class UserAudienceController {

    private final SessionAuthService sessionAuthService;
    private final UserAccountRepository userAccountRepo;
    private final CastingCompanyRepository companyRepo;
    private final CastingProjectRepository projectRepo;
    private final CastingMediaJsonHelper mediaJsonHelper;
    private final BrandCampaignRepository brandCampaignRepo;
    private final EventRepository eventRepo;
    private final ArtistProfileRepository artistRepo;
    private final OrganizerProfileRepository organizerProfileRepo;
    private final SavedWishlistItemRepository wishlistRepo;
    private final UserAudienceBookingRepository bookingRepo;
    private final VendorNotificationRepository notificationRepo;
    private final RazorpayPaymentTransactionRepository razorpayTxRepo;
    private final MovieReelReviewRepository movieReelReviewRepo;
    private final UserFollowRepository followRepo;
    private final UserLikeRepository likeRepo;
    private final ProfessionalVideoRepository videoRepo;

    public UserAudienceController(
            SessionAuthService sessionAuthService,
            UserAccountRepository userAccountRepo,
            CastingCompanyRepository companyRepo,
            CastingProjectRepository projectRepo,
            CastingMediaJsonHelper mediaJsonHelper,
            BrandCampaignRepository brandCampaignRepo,
            EventRepository eventRepo,
            ArtistProfileRepository artistRepo,
            OrganizerProfileRepository organizerProfileRepo,
            SavedWishlistItemRepository wishlistRepo,
            UserAudienceBookingRepository bookingRepo,
            VendorNotificationRepository notificationRepo,
            RazorpayPaymentTransactionRepository razorpayTxRepo,
            MovieReelReviewRepository movieReelReviewRepo,
            UserFollowRepository followRepo,
            UserLikeRepository likeRepo,
            ProfessionalVideoRepository videoRepo
    ) {
        this.sessionAuthService = sessionAuthService;
        this.userAccountRepo = userAccountRepo;
        this.companyRepo = companyRepo;
        this.projectRepo = projectRepo;
        this.mediaJsonHelper = mediaJsonHelper;
        this.brandCampaignRepo = brandCampaignRepo;
        this.eventRepo = eventRepo;
        this.artistRepo = artistRepo;
        this.organizerProfileRepo = organizerProfileRepo;
        this.wishlistRepo = wishlistRepo;
        this.bookingRepo = bookingRepo;
        this.notificationRepo = notificationRepo;
        this.razorpayTxRepo = razorpayTxRepo;
        this.movieReelReviewRepo = movieReelReviewRepo;
        this.followRepo = followRepo;
        this.likeRepo = likeRepo;
        this.videoRepo = videoRepo;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview(HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.USER);

        List<Map<String, Object>> movies = loadRealMovies();
        List<Map<String, Object>> promotions = loadRealPromotions();
        List<Map<String, Object>> events = loadRealEvents();
        List<Map<String, Object>> talent = loadRealTalent(user);
        List<Map<String, Object>> managers = loadRealManagers();

        List<SavedWishlistItem> savedItems = wishlistRepo.findByUserOrderByCreatedAtDesc(user);
        List<UserAudienceBooking> bookings = bookingRepo.findByUserAccountOrderByIdDesc(user);
        List<VendorNotification> notifications = notificationRepo.findByRecipientOrderByCreatedAtDesc(user);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("profile", toUserProfileMap(user));
        out.put("movies", movies);
        out.put("promotions", promotions);
        out.put("events", events);
        out.put("talent", talent);
        out.put("managers", managers);
        out.put("savedItems", savedItems.stream().map(this::toSavedItemMap).toList());
        out.put("bookings", bookings.stream().map(this::toBookingMap).toList());
        out.put("notifications", notifications.stream().map(this::toNotificationMap).toList());
        return out;
    }

    @PostMapping("/wishlist/toggle")
    @Transactional
    public Map<String, Object> toggleSavedItem(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.USER);
        String itemType = str(body.get("itemType")).toUpperCase(Locale.ROOT);
        if (itemType.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "itemType is required.");
        }
        Long targetId = parseLong(body.get("targetId"));
        if (targetId == null || targetId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid targetId is required.");
        }
        Optional<SavedWishlistItem> existing = wishlistRepo.findByUserAndItemTypeAndTargetId(user, itemType, targetId);
        if (existing.isPresent()) {
            wishlistRepo.delete(existing.get());
            return Map.of("saved", false, "itemType", itemType, "targetId", targetId);
        }
        SavedWishlistItem item = new SavedWishlistItem();
        item.setUser(user);
        item.setItemType(itemType);
        item.setTargetId(targetId);
        item.setTitle(truncate(nonBlank(str(body.get("title")), "Saved Item"), 150));
        item.setSubtitle(truncate(str(body.get("subtitle")), 255));
        item.setCreatedAt(LocalDateTime.now());
        wishlistRepo.save(item);
        return Map.of("saved", true, "itemType", itemType, "targetId", targetId);
    }

    @PostMapping("/bookings")
    @Transactional
    public ResponseEntity<Map<String, Object>> createBooking(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.USER);
        String bookingType = str(body.get("bookingType")).toUpperCase(Locale.ROOT);
        Long targetId = parseLong(body.get("targetId"));
        String title = str(body.get("title"));
        if (bookingType.isBlank() || targetId == null || title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bookingType, targetId, and title are required.");
        }

        boolean isEnquiry = "MANAGER_ENQUIRY".equals(bookingType);
        BigDecimal amount = parseBigDecimal(body.get("amount"), BigDecimal.ZERO);
        String rzpPayId = str(body.get("razorpayPaymentId"));
        if (!isEnquiry && amount.compareTo(BigDecimal.ZERO) > 0) {
            if (rzpPayId.isBlank()) {
                throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                        "Paid event pass bookings require verified Razorpay checkout.");
            }
            RazorpayPaymentTransaction tx = razorpayTxRepo.findByRazorpayPaymentId(rzpPayId)
                    .filter(t -> "PAID".equalsIgnoreCase(t.getStatus()))
                    .filter(t -> Objects.equals(t.getPayerUserId(), user.getId()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                            "Unverified Razorpay payment reference."));
            if (tx.getAmountInr() == null || tx.getAmountInr().compareTo(amount) < 0) {
                throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                        "Verified payment amount does not cover booking total.");
            }
        }
        UserAudienceBooking booking = new UserAudienceBooking();
        booking.setBookingCode((isEnquiry ? "ENQ-" : "BK-") + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        booking.setUserAccount(user);
        booking.setBookingType(isEnquiry ? "MANAGER_ENQUIRY" : "EVENT_PASS");
        booking.setTargetId(targetId);
        booking.setTitle(truncate(title, 180));
        booking.setVenueOrHost(truncate(str(body.get("venueOrHost")), 180));
        booking.setScheduledSlot(truncate(str(body.get("scheduledSlot")), 120));
        booking.setAmount(amount);
        booking.setStatus(isEnquiry ? "ENQUIRY_SENT" : "CONFIRMED");
        booking.setTicketCode(isEnquiry ? null : "EW-PASS-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        booking.setNotes(truncate(str(body.get("notes")), 500));
        booking.setCreatedAt(LocalDateTime.now());

        UserAudienceBooking saved = bookingRepo.save(booking);

        VendorNotification notif = new VendorNotification(
                user,
                isEnquiry ? "Event Enquiry Sent: " + saved.getBookingCode() : "Booking Confirmed: " + saved.getBookingCode(),
                isEnquiry
                        ? "Your enquiry for " + saved.getTitle() + " was submitted."
                        : "Your pass (" + saved.getTicketCode() + ") for " + saved.getTitle() + " is active.",
                "USER_BOOKING",
                saved.getId()
        );
        notificationRepo.save(notif);

        return ResponseEntity.status(HttpStatus.CREATED).body(toBookingMap(saved));
    }

    @PostMapping("/bookings/{id}/cancel")
    @Transactional
    public Map<String, Object> cancelBooking(@PathVariable Long id, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.USER);
        UserAudienceBooking booking = bookingRepo.findByIdAndUserAccount(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
        booking.setStatus("CANCELLED_REFUNDED");
        booking.setRefundNote("Cancelled by user; refund initiated per organizer terms.");
        return toBookingMap(bookingRepo.save(booking));
    }

    @PutMapping("/profile")
    @Transactional
    public Map<String, Object> updateProfile(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.USER);
        String fullName = str(body.get("fullName"));
        if (!fullName.isBlank()) user.setFullName(truncate(fullName, 120));
        if (body.containsKey("phone")) user.setPhone(truncate(str(body.get("phone")), 30));
        if (body.containsKey("dateOfBirth")) user.setDateOfBirth(truncate(str(body.get("dateOfBirth")), 20));
        if (body.containsKey("gender")) user.setGender(truncate(str(body.get("gender")), 30));
        if (body.containsKey("city")) user.setCity(truncate(str(body.get("city")), 80));
        if (body.containsKey("bio")) user.setPortfolioOrBio(truncate(str(body.get("bio")), 500));
        if (body.containsKey("publicProfile")) user.setPublicProfile(Boolean.TRUE.equals(body.get("publicProfile")));
        if (body.containsKey("emailAlerts")) user.setEmailAlerts(Boolean.TRUE.equals(body.get("emailAlerts")));
        if (body.containsKey("eventReminders")) user.setAuditionReminders(Boolean.TRUE.equals(body.get("eventReminders")));
        userAccountRepo.save(user);
        return toUserProfileMap(user);
    }

    @PostMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public Map<String, Object> uploadPhoto(@RequestParam("photo") MultipartFile file, HttpServletRequest request) throws IOException {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.USER);
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose an image file.");
        }
        Files.createDirectories(RoleAuthService.PHOTO_DIR);
        String original = file.getOriginalFilename() == null ? "avatar.jpg" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String safeName = UUID.randomUUID() + "_" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
        Files.copy(file.getInputStream(), RoleAuthService.PHOTO_DIR.resolve(safeName), StandardCopyOption.REPLACE_EXISTING);
        user.setProfilePhotoFileName(safeName);
        userAccountRepo.save(user);
        return Map.of("profilePhotoUrl", "/api/auth/actors/photo/" + safeName);
    }

    @PostMapping("/notifications/{id}/read")
    @Transactional
    public Map<String, Object> markNotifRead(@PathVariable Long id, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.USER);
        notificationRepo.findById(id)
                .filter(n -> Objects.equals(n.getRecipient().getId(), user.getId()))
                .ifPresent(n -> {
                    n.setReadFlag(true);
                    notificationRepo.save(n);
                });
        return Map.of("read", true);
    }

    @PostMapping("/notifications/read-all")
    @Transactional
    public Map<String, Object> markAllNotifsRead(HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.USER);
        List<VendorNotification> list = notificationRepo.findByRecipientOrderByCreatedAtDesc(user);
        list.forEach(n -> n.setReadFlag(true));
        notificationRepo.saveAll(list);
        return Map.of("readAll", true);
    }

    private List<Map<String, Object>> loadRealMovies() {
        List<CastingCompany> studios = companyRepo.findAll().stream()
                .filter(c -> "Approved".equalsIgnoreCase(c.getAccountStatus())
                        && !"Suspended".equalsIgnoreCase(c.getAccountSuspension()))
                .toList();
        List<Map<String, Object>> items = new ArrayList<>();
        long syntheticSeq = 1;
        Map<String, List<MovieReelReview>> reviewsByKey = movieReelReviewRepo.findAll().stream()
                .collect(Collectors.groupingBy(r -> r.getCompanyId() + "::" + r.getMovieId()));
        for (CastingCompany c : studios) {
            List<Map<String, Object>> reels = mediaJsonHelper.parseVideos(c.getShowreelVideosJson());
            int idx = 0;
            for (Map<String, Object> r : reels) {
                String movieItemId = String.valueOf(r.getOrDefault("id", "idx-" + idx));
                idx++;
                String format = String.valueOf(r.getOrDefault("category", "Showcase"));
                String genreVal = String.valueOf(r.getOrDefault("genre", "")).trim();
                String relLabel = String.valueOf(r.getOrDefault("releaseYear", "")).trim();
                List<MovieReelReview> movieRevs = reviewsByKey.getOrDefault(c.getId() + "::" + movieItemId, List.of());
                Map<String, Object> stats = MovieReelReviewController.computeRatingStats(movieRevs);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", syntheticSeq++);
                m.put("companyId", c.getId());
                m.put("movieId", movieItemId);
                m.put("kind", format.toLowerCase(Locale.ROOT).contains("trailer") ? "trailer" : "movie");
                m.put("format", format);
                m.put("title", r.getOrDefault("title", c.getCompanyName() + " Showcase"));
                m.put("studio", c.getCompanyName());
                m.put("genre", genreVal.isEmpty() ? format : genreVal);
                m.put("language", !relLabel.isEmpty() ? relLabel : "Multi-lingual");
                m.put("releaseLabel", relLabel);
                m.put("avgRating", stats.get("avgRating"));
                m.put("ratingCount", stats.get("ratingCount"));
                m.put("commentCount", stats.get("commentCount"));
                m.put("desc", r.getOrDefault("description", c.getCompanyDescription()));
                m.put("videoUrl", r.getOrDefault("url", ""));
                m.put("thumbUrl", r.getOrDefault("thumb", c.getCompanyLogoPath()));
                items.add(m);
            }
        }
        return items;
    }

    private List<Map<String, Object>> loadRealPromotions() {
        return brandCampaignRepo.findAll().stream()
                .filter(c -> "PUBLISHED".equalsIgnoreCase(c.getStatus()) || "ACTIVE".equalsIgnoreCase(c.getStatus()))
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", c.getId());
                    m.put("brand", c.getBrand() != null ? nonBlank(c.getBrand().getOrganizationName(), c.getBrand().getFullName()) : "Brand");
                    m.put("title", c.getTitle());
                    m.put("type", "featured");
                    m.put("desc", nonBlank(c.getDescription(), c.getBrandObjective()));
                    m.put("targetLocations", nonBlank(c.getTargetLocations(), "Pan-India"));
                    m.put("platforms", nonBlank(c.getTargetPlatforms(), "Multi-channel"));
                    m.put("offerCode", c.getCampaignCode());
                    return m;
                }).toList();
    }

    private List<Map<String, Object>> loadRealEvents() {
        return eventRepo.findAll().stream()
                .filter(e -> !"CANCELLED".equalsIgnoreCase(e.getStatus()) && !"DRAFT".equalsIgnoreCase(e.getStatus()))
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", e.getId());
                    m.put("title", e.getEventName());
                    m.put("eventType", e.getEventType());
                    m.put("city", e.getCity());
                    m.put("venue", nonBlank(e.getAddress(), nonBlank(e.getArea(), e.getCity())));
                    m.put("date", e.getEventDate() != null ? e.getEventDate().toString() : "");
                    m.put("time", nonBlank(e.getStartTime(), "TBA"));
                    m.put("organizer", e.getOrganizer() != null ? nonBlank(e.getOrganizer().getOrganizationName(), e.getOrganizer().getFullName()) : "Organizer");
                    m.put("price", e.getBudget() != null ? e.getBudget() : BigDecimal.ZERO);
                    m.put("desc", nonBlank(e.getDescription(), ""));
                    m.put("status", e.getStatus());
                    m.put("imageUrl", com.example.demo.service.EventManagementService.resolveCoverUrl(e));
                    m.put("photos", com.example.demo.service.EventManagementService.toPhotoUrls(e));
                    m.put("videos", com.example.demo.service.EventManagementService.toVideoUrls(e));
                    m.put("customerUpdateInfo", com.example.demo.service.EventManagementService.extractCustomerUpdateInfo(e));
                    return m;
                }).toList();
    }

    private List<Map<String, Object>> loadRealTalent(UserAccount viewer) {
        Map<String, ArtistProfile> artistsByEmail = artistRepo.findAll().stream()
                .filter(a -> a.getEmail() != null)
                .collect(Collectors.toMap(a -> a.getEmail().toLowerCase(Locale.ROOT), Function.identity(), (a, b) -> a));

        return userAccountRepo.findByRoleInOrderByIdDesc(List.of(UserRole.ACTOR, UserRole.INFLUENCER)).stream()
                .filter(u -> !u.isSuspended())
                .map(u -> {
                    ArtistProfile ap = artistsByEmail.get(u.getEmail().toLowerCase(Locale.ROOT));
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("kind", u.getRole() == UserRole.INFLUENCER || "Influencer".equalsIgnoreCase(u.getProfessionalCategory()) ? "influencer" : "actor");
                    m.put("name", u.getFullName());
                    m.put("role", nonBlank(u.getProfessionalCategory(), u.getRole().getDisplayName()));
                    m.put("city", nonBlank(u.getCity(), ap != null ? nonBlank(ap.getCity(), "India") : "India"));
                    m.put("languages", ap != null ? nonBlank(ap.getLanguages(), "") : "");
                    m.put("skills", ap != null ? nonBlank(ap.getSkills(), "") : "");
                    m.put("experienceCategory", nonBlank(u.getExperienceCategory(), ap != null ? nonBlank(ap.getExpertise(), "") : ""));
                    m.put("availabilityLabel", nonBlank(u.getAvailabilityLabel(), ""));
                    m.put("gender", nonBlank(u.getGender(), ap != null ? nonBlank(ap.getGender(), "") : ""));
                    m.put("bio", nonBlank(u.getPortfolioOrBio(), ap != null ? nonBlank(ap.getSkills(), "") : ""));
                    m.put("photoUrl", u.getProfilePhotoFileName() != null ? "/api/auth/actors/photo/" + u.getProfilePhotoFileName() : "");
                    m.put("verified", u.getVerificationStatus() == VerificationStatus.APPROVED);
                    m.put("followersCount", followRepo.countByFollowing(u));
                    m.put("following", followRepo.findByFollowerAndFollowing(viewer, u).isPresent());
                    m.put("likesCount", likeRepo.countByLikedUser(u));
                    m.put("liked", likeRepo.findByLikerAndLikedUser(viewer, u).isPresent());
                    List<Map<String, Object>> videos = videoRepo.findByUserOrderByUploadedAtDescIdDesc(u).stream()
                            .filter(v -> v.getVideoUrl() != null && !v.getVideoUrl().isBlank())
                            .map(v -> Map.<String, Object>of(
                                    "id", v.getId(),
                                    "title", nonBlank(v.getTitle(), "Showreel"),
                                    "category", nonBlank(v.getCategory(), "Showreel"),
                                    "videoUrl", v.getVideoUrl(),
                                    "durationLabel", nonBlank(v.getDurationLabel(), "")
                            ))
                            .collect(Collectors.toCollection(ArrayList::new));
                    if (videos.isEmpty() && ap != null && ap.getVideoUrl() != null && !ap.getVideoUrl().isBlank()) {
                        videos.add(Map.of(
                                "id", 0L,
                                "title", "Profile Showreel",
                                "category", "Showreel",
                                "videoUrl", ap.getVideoUrl(),
                                "durationLabel", ""
                        ));
                    }
                    m.put("videos", videos);
                    m.put("videosCount", videos.size());
                    return m;
                }).toList();
    }

    private List<Map<String, Object>> loadRealManagers() {
        return userAccountRepo.findByRoleInOrderByIdDesc(List.of(UserRole.EVENT_MANAGEMENT)).stream()
                .filter(u -> !u.isSuspended() && (u.getVerificationStatus() == null || u.getVerificationStatus() == VerificationStatus.APPROVED))
                .map(u -> {
                    OrganizerProfile op = organizerProfileRepo.findByUserAccount(u).orElse(null);
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("name", op != null ? nonBlank(op.getCompanyName(), u.getFullName()) : nonBlank(u.getOrganizationName(), u.getFullName()));
                    m.put("city", op != null ? nonBlank(op.getCity(), nonBlank(u.getCity(), "India")) : nonBlank(u.getCity(), "India"));
                    m.put("specialization", op != null ? nonBlank(op.getSpecialization(), "Event Management") : "Event Management");
                    m.put("desc", op != null ? nonBlank(op.getAboutUs(), nonBlank(op.getBio(), "")) : nonBlank(u.getPortfolioOrBio(), ""));
                    m.put("website", op != null ? nonBlank(op.getWebsite(), "") : "");
                    return m;
                }).toList();
    }

    private Map<String, Object> toUserProfileMap(UserAccount u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("phone", nonBlank(u.getPhone(), ""));
        m.put("dob", nonBlank(u.getDateOfBirth(), ""));
        m.put("gender", nonBlank(u.getGender(), ""));
        m.put("city", nonBlank(u.getCity(), ""));
        m.put("bio", nonBlank(u.getPortfolioOrBio(), ""));
        m.put("photoUrl", u.getProfilePhotoFileName() != null ? "/api/auth/actors/photo/" + u.getProfilePhotoFileName() : "");
        m.put("publicProfile", u.isPublicProfile());
        m.put("emailAlerts", u.isEmailAlerts());
        m.put("eventReminders", u.isAuditionReminders());
        return m;
    }

    private Map<String, Object> toSavedItemMap(SavedWishlistItem s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("itemType", s.getItemType());
        m.put("targetId", s.getTargetId());
        m.put("title", s.getTitle());
        m.put("subtitle", nonBlank(s.getSubtitle(), ""));
        return m;
    }

    private Map<String, Object> toBookingMap(UserAudienceBooking b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("bookingCode", b.getBookingCode());
        m.put("bookingType", b.getBookingType());
        m.put("targetId", b.getTargetId());
        m.put("title", b.getTitle());
        m.put("venueOrHost", nonBlank(b.getVenueOrHost(), ""));
        m.put("scheduledSlot", nonBlank(b.getScheduledSlot(), ""));
        m.put("amount", b.getAmount() != null ? b.getAmount() : BigDecimal.ZERO);
        m.put("status", b.getStatus());
        m.put("ticketCode", nonBlank(b.getTicketCode(), ""));
        m.put("refundNote", nonBlank(b.getRefundNote(), ""));
        return m;
    }

    private Map<String, Object> toNotificationMap(VendorNotification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("body", n.getMessage());
        m.put("category", nonBlank(n.getType(), "general"));
        m.put("read", n.isReadFlag());
        m.put("time", n.getCreatedAt() != null ? n.getCreatedAt().toString() : "");
        return m;
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private static String nonBlank(String v, String fallback) { return (v == null || v.isBlank()) ? fallback : v; }
    private static String truncate(String v, int max) { return v == null || v.length() <= max ? v : v.substring(0, max); }
    private static Long parseLong(Object o) {
        try { return o == null ? null : Long.valueOf(String.valueOf(o).trim()); }
        catch (NumberFormatException ex) { return null; }
    }
    private static BigDecimal parseBigDecimal(Object o, BigDecimal fallback) {
        try { return o == null || String.valueOf(o).isBlank() ? fallback : new BigDecimal(String.valueOf(o).trim()); }
        catch (NumberFormatException ex) { return fallback; }
    }
}
