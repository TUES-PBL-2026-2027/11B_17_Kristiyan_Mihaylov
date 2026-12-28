package com.trustage.auth.service;

import com.trustage.auth.dto.response.AdminResponse;
import com.trustage.auth.entity.User;
import com.trustage.auth.entity.enums.Role;
import com.trustage.auth.exception.AdminAlreadyExistsException;
import com.trustage.auth.exception.UserNotFoundException;
import com.trustage.auth.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminServiceImplementation implements AdminService {
    private final UserRepository userRepository;
    private final EmailNormalizer emailNormalizer;
    private final SystemAdminPolicy systemAdminPolicy;

    AdminServiceImplementation(UserRepository userRepository,
                               EmailNormalizer emailNormalizer,
                               SystemAdminPolicy systemAdminPolicy) {
        this.userRepository = userRepository;
        this.emailNormalizer = emailNormalizer;
        this.systemAdminPolicy = systemAdminPolicy;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminResponse> getAdmins(Long currentUserId) {
        requireSystemAdmin(currentUserId);
        return userRepository.findAllByRoleOrderById(Role.ADMIN).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public AdminResponse addAdmin(Long currentUserId, String email) {
        requireSystemAdmin(currentUserId);
        User user = userRepository.findByEmail(emailNormalizer.normalize(email))
                .filter(found -> found.isEnabled() && found.isEmailVerified())
                .orElseThrow(UserNotFoundException::new);

        if (user.getRole() == Role.ADMIN) {
            throw new AdminAlreadyExistsException(user.getId());
        }

        user.setRole(Role.ADMIN);
        return toResponse(user);
    }

    @Override
    @Transactional
    public void removeAdmin(Long currentUserId, Long userId) {
        requireSystemAdmin(currentUserId);
        User user = userRepository.findById(userId)
                .filter(found -> found.getRole() == Role.ADMIN)
                .orElseThrow(UserNotFoundException::new);

        if (systemAdminPolicy.isSystemAdmin(user)) {
            throw new AccessDeniedException("The system admin cannot be removed");
        }

        user.setRole(Role.USER);
    }

    private void requireSystemAdmin(Long userId) {
        userRepository.findById(userId)
                .filter(User::isEnabled)
                .filter(systemAdminPolicy::isSystemAdmin)
                .orElseThrow(() -> new AccessDeniedException("Only the system admin can manage admins"));
    }

    private AdminResponse toResponse(User user) {
        return AdminResponse.from(user, systemAdminPolicy.isSystemAdmin(user));
    }
}
