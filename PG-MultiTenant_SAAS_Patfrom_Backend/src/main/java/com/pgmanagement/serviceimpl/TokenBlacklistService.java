package com.pgmanagement.serviceimpl;

import java.time.Instant;

import org.springframework.stereotype.Service;

import com.pgmanagement.entity.BlacklistedToken;
import com.pgmanagement.repository.BlacklistedTokenRepository;

@Service
public class TokenBlacklistService {

    private final BlacklistedTokenRepository blacklistedTokenRepository;

    public TokenBlacklistService(BlacklistedTokenRepository blacklistedTokenRepository) {
        this.blacklistedTokenRepository = blacklistedTokenRepository;
    }

    public void blacklist(String tokenId, Instant expiresAt) {

        if (tokenId == null) {
            // Tokens issued before this feature existed have no jti — nothing
            // to blacklist by id, but they'll still expire naturally.
            return;
        }

        if (blacklistedTokenRepository.existsByTokenId(tokenId)) {
            return;
        }

        blacklistedTokenRepository.save(new BlacklistedToken(tokenId, expiresAt));
    }

    public boolean isBlacklisted(String tokenId) {

        if (tokenId == null) {
            return false;
        }

        return blacklistedTokenRepository.existsByTokenId(tokenId);
    }
}
