package com.example.demo.controller;

import com.example.demo.model.SavedWishlistItem;
import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.repository.SavedWishlistItemRepository;
import com.example.demo.service.CategoryVendorService;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/professional/vendors")
public class ProfessionalVendorController {

    private final CategoryVendorService categoryVendorService;
    private final SavedWishlistItemRepository wishlistRepository;
    private final SessionAuthService sessionAuthService;

    public ProfessionalVendorController(
            CategoryVendorService categoryVendorService,
            SavedWishlistItemRepository wishlistRepository,
            SessionAuthService sessionAuthService
    ) {
        this.categoryVendorService = categoryVendorService;
        this.wishlistRepository = wishlistRepository;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String q,
            HttpServletRequest request
    ) {
        sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        return categoryVendorService.searchServiceVendorsForOrganizer(category, city, maxPrice, q);
    }

    @PostMapping("/{vendorId}/enquiry")
    public ResponseEntity<Map<String, Object>> sendEnquiry(
            @PathVariable("vendorId") Long vendorId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount actor = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        Map<String, Object> safeBody = new java.util.LinkedHashMap<>(body);
        safeBody.remove("eventId"); // Professionals do not link Event Organizer events
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoryVendorService.sendServiceVendorEnquiry(actor, vendorId, safeBody));
    }

    @GetMapping("/enquiries")
    public List<Map<String, Object>> myEnquiries(HttpServletRequest request) {
        UserAccount actor = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        return categoryVendorService.listOrganizerServiceBookings(actor);
    }

    @GetMapping("/quotations")
    public List<Map<String, Object>> myQuotations(HttpServletRequest request) {
        UserAccount actor = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        return categoryVendorService.listOrganizerServiceQuotations(actor);
    }

    @PostMapping("/quotations/{id}/respond")
    public Map<String, Object> respondQuotation(
            @PathVariable("id") Long id,
            @RequestBody Map<String, String> body,
            HttpServletRequest request
    ) {
        UserAccount actor = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        return categoryVendorService.respondToServiceQuotation(actor, id, body.get("action"), body.get("note"));
    }

    @PostMapping("/wishlist")
    public ResponseEntity<SavedWishlistItem> shortlistVendor(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        UserAccount actor = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        Long targetId = Long.valueOf(String.valueOf(body.get("targetId")));
        if (wishlistRepository.existsByUserAndItemTypeAndTargetId(actor, "SERVICE_VENDOR", targetId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vendor already shortlisted.");
        }
        SavedWishlistItem item = new SavedWishlistItem();
        item.setUser(actor);
        item.setItemType("SERVICE_VENDOR");
        item.setTargetId(targetId);
        item.setTitle(String.valueOf(body.getOrDefault("title", "Service Vendor")));
        item.setSubtitle(String.valueOf(body.getOrDefault("subtitle", "")));
        item.setCreatedAt(LocalDateTime.now());
        return ResponseEntity.status(HttpStatus.CREATED).body(wishlistRepository.save(item));
    }
}
