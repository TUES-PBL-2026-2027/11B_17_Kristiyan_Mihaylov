package com.trustage.auth.service;

import com.trustage.auth.config.JwtProperties;
import com.trustage.auth.dto.request.LoginRequest;
import com.trustage.auth.dto.request.RegisterRequest;
import com.trustage.auth.dto.response.AuthResponse;
import com.trustage.auth.dto.response.UserLookupResponse;
import com.trustage.auth.dto.response.UserResponse;
import com.trustage.auth.entity.User;
import com.trustage.auth.exception.AccountDisabledException;
import com.trustage.auth.exception.EmailAlreadyExistsException;
import com.trustage.auth.exception.EmailNotVerifiedException;
import com.trustage.auth.exception.InvalidCredentialsException;
import com.trustage.auth.exception.InvalidRefreshTokenException;
import com.trustage.auth.exception.PhoneAlreadyExistsException;
import com.trustage.auth.exception.UserNotFoundException;
import com.trustage.auth.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuthServiceImplementation implements AuthService{
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PhoneNumberNormalizer phoneNumberNormalizer;
    private final EmailNormalizer emailNormalizer;
    private final EmailVerificationService emailVerificationService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final JwtProperties jwtProperties;
    private final SystemAdminPolicy systemAdminPolicy;
    private final String dummyPasswordHash;

    AuthServiceImplementation(UserRepository userRepository,
                              PasswordEncoder passwordEncoder,
                              PhoneNumberNormalizer phoneNumberNormalizer,
                              EmailNormalizer emailNormalizer,
                              EmailVerificationService emailVerificationService,
                              JwtService jwtService,
                              RefreshTokenService refreshTokenService,
                              JwtProperties jwtProperties,
                              SystemAdminPolicy systemAdminPolicy) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.phoneNumberNormalizer = phoneNumberNormalizer;
        this.emailNormalizer = emailNormalizer;
        this.emailVerificationService = emailVerificationService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.jwtProperties = jwtProperties;
        this.systemAdminPolicy = systemAdminPolicy;
        this.dummyPasswordHash = passwordEncoder.encode("dummy-password");
    }

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = emailNormalizer.normalize(request.email());
        String phoneNumber = phoneNumberNormalizer.normalize(request.phoneNumber());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            throw new PhoneAlreadyExistsException(phoneNumber);
        }

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        user.setPhoneNumber(phoneNumber);
        user.setPasswordHash(passwordEncoder.encode(request.password()));

        User savedUser = userRepository.save(user);
        emailVerificationService.sendVerification(savedUser);
        return toResponse(savedUser);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(emailNormalizer.normalize(request.email())).orElse(null);

        String passwordHash = user != null ? user.getPasswordHash() : dummyPasswordHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), passwordHash);
        if (user == null || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        requireActive(user);

        user.setLastLoginAt(Instant.now());
        return createSession(user);
    }

    @Override
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public AuthResponse refresh(String refreshToken) {
        User user = refreshTokenService.consume(refreshToken);
        requireActive(user);
        return createSession(user);
    }

    @Override
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        return userRepository.findById(userId)
                .map(this::toResponse)
                .orElseThrow(UserNotFoundException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public UserLookupResponse findByEmail(String email) {
        return userRepository.findByEmail(emailNormalizer.normalize(email))
                .filter(user -> user.isEnabled() && user.isEmailVerified())
                .map(UserLookupResponse::from)
                .orElseThrow(UserNotFoundException::new);
    }

    private void requireActive(User user) {
        if (!user.isEnabled()) {
            throw new AccountDisabledException();
        }
        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException();
        }
    }

    private UserResponse toResponse(User user) {
        return UserResponse.from(user, systemAdminPolicy.isSystemAdmin(user));
    }

    private AuthResponse createSession(User user) {
        return AuthResponse.bearer(
                jwtService.createAccessToken(user),
                refreshTokenService.issue(user),
                jwtProperties.accessTokenTtl().toSeconds(),
                toResponse(user));
    }
}
