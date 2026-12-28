package com.trustage.auth.service;

import com.trustage.auth.dto.response.AdminResponse;

import java.util.List;

public interface AdminService {
    List<AdminResponse> getAdmins(Long currentUserId);

    AdminResponse addAdmin(Long currentUserId, String email);

    void removeAdmin(Long currentUserId, Long userId);
}
