package com.example.demo.controller;

import com.example.demo.model.ContactEnquiry;
import com.example.demo.model.UserRole;
import com.example.demo.repository.ContactEnquiryRepository;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
public class ContactEnquiryController {

    private final ContactEnquiryRepository contactEnquiryRepository;
    private final SessionAuthService sessionAuthService;

    public ContactEnquiryController(ContactEnquiryRepository contactEnquiryRepository,
                                    SessionAuthService sessionAuthService) {
        this.contactEnquiryRepository = contactEnquiryRepository;
        this.sessionAuthService = sessionAuthService;
    }

    @PostMapping("/api/public/contact-enquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> submitEnquiry(@RequestBody Map<String, String> body) {
        String name = body == null ? "" : body.getOrDefault("name", "").trim();
        String email = body == null ? "" : body.getOrDefault("email", "").trim();
        String message = body == null ? "" : body.getOrDefault("message", "").trim();

        if (name.isEmpty() || email.isEmpty() || message.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name, email, and message are required.");
        }

        ContactEnquiry enquiry = new ContactEnquiry();
        enquiry.setName(name);
        enquiry.setEmail(email);
        enquiry.setMessage(message);
        enquiry.setStatus("NEW");
        enquiry.setCreatedAt(LocalDateTime.now());

        ContactEnquiry saved = contactEnquiryRepository.save(enquiry);
        return Map.of(
                "id", saved.getId(),
                "status", saved.getStatus(),
                "message", "Thank you, " + name + "! Your enquiry has been sent directly to the Admin team."
        );
    }

    @GetMapping("/api/admin/contact-enquiries")
    public List<ContactEnquiry> listEnquiries(HttpServletRequest request) {
        sessionAuthService.requireUser(request, UserRole.ADMIN);
        return contactEnquiryRepository.findAllByOrderByCreatedAtDescIdDesc();
    }

    @PostMapping("/api/admin/contact-enquiries/{id}/resolve")
    public ContactEnquiry resolveEnquiry(@PathVariable("id") Long id,
                                         @RequestBody(required = false) Map<String, String> body,
                                         HttpServletRequest request) {
        sessionAuthService.requireUser(request, UserRole.ADMIN);
        ContactEnquiry enquiry = contactEnquiryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found."));
        enquiry.setStatus("RESOLVED");
        enquiry.setAdminNotes(body == null ? "Reviewed by Super Admin" : body.getOrDefault("notes", "Reviewed by Super Admin"));
        enquiry.setResolvedAt(LocalDateTime.now());
        return contactEnquiryRepository.save(enquiry);
    }
}
