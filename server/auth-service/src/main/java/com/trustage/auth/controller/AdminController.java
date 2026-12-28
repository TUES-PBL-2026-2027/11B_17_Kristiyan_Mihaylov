package com.trustage.auth.controller;

import com.trustage.auth.dto.request.AddAdminRequest;
import com.trustage.auth.dto.response.AdminResponse;
import com.trustage.auth.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth/admins")
public class AdminController {
    private final AdminService adminService;

    AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public ResponseEntity<List<AdminResponse>> getAdmins(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(adminService.getAdmins(userId(jwt)));
    }

    @PostMapping
    public ResponseEntity<AdminResponse> addAdmin(@AuthenticationPrincipal Jwt jwt,
                                                  @Valid @RequestBody AddAdminRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.addAdmin(userId(jwt), request.email()));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> removeAdmin(@AuthenticationPrincipal Jwt jwt, @PathVariable Long userId) {
        adminService.removeAdmin(userId(jwt), userId);
        return ResponseEntity.noContent().build();
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
