package com.trustage.auth.service;

import com.trustage.auth.config.JwtProperties;
import com.trustage.auth.entity.RefreshToken;
import com.trustage.auth.entity.User;
import com.trustage.auth.exception.InvalidRefreshTokenException;
import com.trustage.auth.repository.RefreshTokenRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
public class RefreshTokenServiceImplementation implements RefreshTokenService {
    private final RefreshTokenRepository tokenRepository;
    private final TokenGenerator tokenGenerator;
    private final JwtProperties jwtProperties;

    RefreshTokenServiceImplementation(RefreshTokenRepository tokenRepository,
                                      TokenGenerator tokenGenerator,
                                      JwtProperties jwtProperties) {
        this.tokenRepository = tokenRepository;
        this.tokenGenerator = tokenGenerator;
        this.jwtProperties = jwtProperties;
    }

    @Override
    @Transactional
    public String issue(User user) {
        Instant now = Instant.now();
        tokenRepository.deleteExpiredByUser(user, now);

        String rawToken = tokenGenerator.generate();
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(tokenGenerator.hash(rawToken));
        token.setExpiresAt(now.plus(jwtProperties.refreshTokenTtl()));
        tokenRepository.save(token);
        return rawToken;
    }

    // noRollbackFor: the revocation below must be saved even though we throw.
    @Override
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public User consume(String rawToken) {
        Instant now = Instant.now();
        RefreshToken token = tokenRepository.findByTokenHashForUpdate(tokenGenerator.hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);

        if (token.getUsedAt() != null) {
            log.warn("Refresh token reuse detected for user {}", token.getUser().getId());
            tokenRepository.deleteAllByUser(token.getUser());
            throw new InvalidRefreshTokenException();
        }
        if (!token.isUsable(now)) {
            throw new InvalidRefreshTokenException();
        }

        token.setUsedAt(now);
        return token.getUser();
    }

    @Override
    @Transactional
    public void revoke(String rawToken) {
        tokenRepository.deleteByTokenHash(tokenGenerator.hash(rawToken));
    }

    @Override
    @Transactional
    public void revokeAll(User user) {
        tokenRepository.deleteAllByUser(user);
    }
}
