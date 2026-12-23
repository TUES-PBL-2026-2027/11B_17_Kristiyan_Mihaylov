package com.trustage.auth.service;

import com.trustage.auth.config.AppProperties;
import com.trustage.auth.dto.request.ResetPasswordRequest;
import com.trustage.auth.entity.PasswordResetToken;
import com.trustage.auth.entity.User;
import com.trustage.auth.event.PasswordResetRequestedEvent;
import com.trustage.auth.exception.InvalidTokenException;
import com.trustage.auth.repository.PasswordResetTokenRepository;
import com.trustage.auth.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class PasswordResetServiceImplementation implements PasswordResetService {
    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final TokenGenerator tokenGenerator;
    private final EmailNormalizer emailNormalizer;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final AppProperties appProperties;

    PasswordResetServiceImplementation(PasswordResetTokenRepository tokenRepository,
                                       UserRepository userRepository,
                                       RefreshTokenService refreshTokenService,
                                       TokenGenerator tokenGenerator,
                                       EmailNormalizer emailNormalizer,
                                       PasswordEncoder passwordEncoder,
                                       ApplicationEventPublisher eventPublisher,
                                       AppProperties appProperties) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
        this.tokenGenerator = tokenGenerator;
        this.emailNormalizer = emailNormalizer;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void requestReset(String email) {
        userRepository.findByEmail(emailNormalizer.normalize(email))
                .filter(User::isEnabled)
                .ifPresent(this::issueToken);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        Instant now = Instant.now();
        PasswordResetToken token = tokenRepository.findByTokenHash(tokenGenerator.hash(request.token()))
                .filter(found -> found.isUsable(now))
                .orElseThrow(InvalidTokenException::new);

        User user = token.getUser();
        token.setUsedAt(now);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        refreshTokenService.revokeAll(user);
    }

    private void issueToken(User user) {
        tokenRepository.deleteUnusedByUser(user);

        String rawToken = tokenGenerator.generate();
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(tokenGenerator.hash(rawToken));
        token.setExpiresAt(Instant.now().plus(appProperties.passwordReset().tokenTtl()));
        tokenRepository.save(token);

        eventPublisher.publishEvent(
                new PasswordResetRequestedEvent(user.getEmail(), user.getFirstName(), rawToken));
    }
}
