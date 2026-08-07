package com.pgmanagement.serviceimpl;

import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.pgmanagement.repository.BlacklistedTokenRepository;

@Component
public class BlacklistCleanupTask {

    private final BlacklistedTokenRepository blacklistedTokenRepository;

    public BlacklistCleanupTask(BlacklistedTokenRepository blacklistedTokenRepository) {
        this.blacklistedTokenRepository = blacklistedTokenRepository;
    }

    // Runs once an hour; only ever deletes rows whose token has already
    // expired naturally, so this is purely housekeeping — it never affects
    // whether a still-valid logged-out token stays rejected.
    @Scheduled(fixedRate = 60 * 60 * 1000)
    public void purgeExpiredEntries() {

        blacklistedTokenRepository.deleteAllExpiredBefore(Instant.now());
    }
}
