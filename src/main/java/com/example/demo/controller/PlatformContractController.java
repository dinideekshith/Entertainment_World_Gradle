package com.example.demo.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.service.PlatformContractService;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/platform/contracts")
public class PlatformContractController {

    private final PlatformContractService contractService;
    private final SessionAuthService sessionAuthService;

    public PlatformContractController(PlatformContractService contractService, SessionAuthService sessionAuthService) {
        this.contractService = contractService;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping
    public List<Map<String, Object>> list(
            @RequestParam(required = false) String relatedModule,
            @RequestParam(required = false) Long relatedRecordId,
            HttpServletRequest request
    ) {
        UserAccount actor = sessionAuthService.requireUser(request);
        return contractService.listForUser(actor, relatedModule, relatedRecordId);
    }

    @GetMapping("/{id}")
    public Map<String, Object> getOne(@PathVariable("id") Long id, HttpServletRequest request) {
        return contractService.getContract(sessionAuthService.requireUser(request), id);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(contractService.createContract(sessionAuthService.requireUser(request), body));
    }

    @PatchMapping("/{id}/status")
    public Map<String, Object> updateStatus(
            @PathVariable("id") Long id,
            @RequestBody Map<String, String> body,
            HttpServletRequest request
    ) {
        return contractService.updateStatus(sessionAuthService.requireUser(request), id, body.get("status"));
    }
}
