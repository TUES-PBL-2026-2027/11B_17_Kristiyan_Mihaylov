package com.trustage.auth.service;

import com.trustage.auth.config.AppProperties;
import com.trustage.auth.entity.EmailVerificationToken;
import com.trustage.auth.entity.User;
import com.trustage.auth.event.EmailVerificationRequestedEvent;
import com.trustage.auth.exception.InvalidTokenException;
import com.trustage.auth.repository.EmailVerificationTokenRepository;
import com.trustage.auth.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class EmailVerificationServiceImplementation implements EmailVerificationService {
    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final TokenGenerator tokenGenerator;
    private final EmailNormalizer emailNormalizer;
    private final ApplicationEventPublisher eventPublisher;
    private final AppProperties appProperties;

    EmailVerificationServiceImplementation(EmailVerificationTokenRepository tokenRepository,
                                           UserRepository userRepository,
                                           TokenGenerator tokenGenerator,
                                           EmailNormalizer emailNormalizer,
                                           ApplicationEventPublisher eventPublisher,
                                           AppProperties appProperties) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.tokenGenerator = tokenGenerator;
        this.emailNormalizer = emailNormalizer;
        this.eventPublisher = eventPublisher;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void sendVerification(User user) {
        tokenRepository.deleteUnusedByUser(user);

        String rawToken = tokenGenerator.generate();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(user);
        token.setTokenHash(tokenGenerator.hash(rawToken));
        token.setExpiresAt(Instant.now().plus(appProperties.emailVerification().tokenTtl()));
        tokenRepository.save(token);

        eventPublisher.publishEvent(
                new EmailVerificationRequestedEvent(user.getEmail(), user.getFirstName(), rawToken));
    }

    @Override
    @Transactional
    public void verify(String rawToken) {
        Instant now = Instant.now();
        EmailVerificationToken token = tokenRepository.findByTokenHash(tokenGenerator.hash(rawToken))
                .filter(found -> found.isUsable(now))
                .orElseThrow(InvalidTokenException::new);

        token.setUsedAt(now);
        token.getUser().setEmailVerified(true);
    }

    @Override
    @Transactional
    public void resend(String email) {
        userRepository.findByEmail(emailNormalizer.normalize(email))
                .filter(user -> user.isEnabled() && !user.isEmailVerified())
                .ifPresent(this::sendVerification);
    }
}
