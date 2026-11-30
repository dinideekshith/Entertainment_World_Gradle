package com.example.demo.service;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Set;

@Service
public class PlatformValidationService {

    private static final Map<String, Map<String, Set<String>>> TRANSITIONS = Map.of(
            "ENQUIRY", Map.of(
                    "NEW", Set.of("VIEWED", "RESPONDED", "QUOTATION_SENT", "REJECTED", "CANCELLED", "EXPIRED"),
                    "ENQUIRY", Set.of("VIEWED", "RESPONDED", "QUOTATION_SENT", "REJECTED", "CANCELLED", "EXPIRED"),
                    "VIEWED", Set.of("RESPONDED", "QUOTATION_SENT", "REJECTED", "CANCELLED", "EXPIRED"),
                    "RESPONDED", Set.of("QUOTATION_SENT", "ACCEPTED", "REJECTED", "CANCELLED", "EXPIRED"),
                    "QUOTATION_SENT", Set.of("ACCEPTED", "REJECTED", "CANCELLED", "EXPIRED")
            ),
            "QUOTATION", Map.of(
                    "DRAFT", Set.of("SENT", "CANCELLED"),
                    "SENT", Set.of("VIEWED", "NEGOTIATION", "REVISION_REQUESTED", "ACCEPTED", "REJECTED", "EXPIRED", "CANCELLED"),
                    "VIEWED", Set.of("NEGOTIATION", "REVISION_REQUESTED", "ACCEPTED", "REJECTED", "EXPIRED", "CANCELLED"),
                    "NEGOTIATION", Set.of("SENT", "ACCEPTED", "REJECTED", "EXPIRED", "CANCELLED"),
                    "REVISION_REQUESTED", Set.of("SENT", "ACCEPTED", "REJECTED", "CANCELLED")
            ),
            "BOOKING", Map.ofEntries(
                    Map.entry("REQUESTED", Set.of("PENDING_RESPONSE", "ACCEPTED", "CONFIRMED", "REJECTED", "CANCELLED")),
                    Map.entry("PENDING", Set.of("PENDING_RESPONSE", "ACCEPTED", "CONFIRMED", "REJECTED", "CANCELLED")),
                    Map.entry("PENDING_RESPONSE", Set.of("ACCEPTED", "CONFIRMED", "REJECTED", "CANCELLED")),
                    Map.entry("ACCEPTED", Set.of("CONFIRMED", "ADVANCE_PENDING", "IN_PROGRESS", "CANCELLED")),
                    Map.entry("CONFIRMED", Set.of("ADVANCE_PENDING", "PARTIALLY_PAID", "PAID", "IN_PROGRESS", "COMPLETED", "CANCELLED")),
                    Map.entry("ADVANCE_PENDING", Set.of("PARTIALLY_PAID", "PAID", "IN_PROGRESS", "CANCELLED")),
                    Map.entry("PARTIALLY_PAID", Set.of("PAID", "IN_PROGRESS", "COMPLETED", "CANCELLED", "REFUND_PENDING")),
                    Map.entry("PAID", Set.of("IN_PROGRESS", "COMPLETED", "CANCELLED", "REFUND_PENDING")),
                    Map.entry("IN_PROGRESS", Set.of("COMPLETED", "CANCELLED", "REFUND_PENDING")),
                    Map.entry("REFUND_PENDING", Set.of("REFUNDED"))
            ),
            "CONTRACT", Map.of(
                    "DRAFT", Set.of("SENT", "CANCELLED"),
                    "SENT", Set.of("ACCEPTED", "CANCELLED"),
                    "ACCEPTED", Set.of("ACTIVE", "COMPLETED", "CANCELLED"),
                    "ACTIVE", Set.of("COMPLETED", "CANCELLED")
            ),
            "PAYMENT", Map.of(
                    "NOT_DUE", Set.of("PENDING", "ADVANCE_PAID", "PARTIALLY_PAID", "PAID", "FAILED"),
                    "PENDING", Set.of("ADVANCE_PAID", "PARTIALLY_PAID", "PAID", "FAILED"),
                    "ADVANCE_PAID", Set.of("PARTIALLY_PAID", "PAID", "REFUND_PENDING"),
                    "PARTIALLY_PAID", Set.of("PAID", "REFUND_PENDING"),
                    "PAID", Set.of("REFUND_PENDING"),
                    "FAILED", Set.of("PENDING", "ADVANCE_PAID", "PARTIALLY_PAID", "PAID"),
                    "REFUND_PENDING", Set.of("REFUNDED")
            )
    );

    public void requireOwnershipOrAdmin(UserAccount actor, Long ownerId, String resourceName) {
        if (actor == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        if (actor.getRole() == UserRole.ADMIN) return;
        if (ownerId == null || !ownerId.equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have permission to access this " + resourceName + ".");
        }
    }

    public void requireParticipantOrAdmin(UserAccount actor, Long firstPartyId, Long secondPartyId, String resourceName) {
        if (actor == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        if (actor.getRole() == UserRole.ADMIN) return;
        boolean isFirst = firstPartyId != null && firstPartyId.equals(actor.getId());
        boolean isSecond = secondPartyId != null && secondPartyId.equals(actor.getId());
        if (!isFirst && !isSecond) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied for " + resourceName + ".");
        }
    }

    public String validateTransition(String domain, String currentStatus, String nextStatus) {
        if (domain == null || nextStatus == null || nextStatus.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Domain and target status are required.");
        }
        String dom = domain.trim().toUpperCase();
        String next = nextStatus.trim().toUpperCase();
        String curr = currentStatus == null ? "" : currentStatus.trim().toUpperCase();
        if (curr.equals(next)) return next;

        Map<String, Set<String>> domainMap = TRANSITIONS.get(dom);
        if (domainMap == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported status domain: " + dom);
        }
        Set<String> allowed = domainMap.get(curr);
        if (allowed == null || !allowed.contains(next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Invalid " + dom + " status transition from " + curr + " to " + next + ".");
        }
        return next;
    }

    public Map<String, Map<String, Set<String>>> getAllTransitions() {
        return TRANSITIONS;
    }
}
