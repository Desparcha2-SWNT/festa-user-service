package com.festa.user.application.cache;

import com.festa.user.domain.port.out.CachePort;
import com.festa.user.domain.vo.AccountId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;

/**
 * Envoltorio delgado sobre CachePort con claves y TTLs fijos.
 * Los servicios de aplicación lo usan; los controllers nunca.
 */
@Component
public class ProfileCacheService {

    private static final Duration TTL = Duration.ofSeconds(60);

    private final CachePort cache;

    public ProfileCacheService(CachePort cache) {
        this.cache = cache;
    }

    public <T> T get(String key, Class<T> type) {
        return cache.get(key, type).orElse(null);
    }

    public void put(String key, Object value) {
        cache.put(key, value, TTL);
    }

    public void evict(String key) {
        cache.evict(key);
    }

    /**
     * Borra lo cacheado de la cuenta ya y, si hay una transacción en curso, otra vez al confirmarla: una lectura
     * que llegue entre el primer borrado y el commit todavía ve los datos viejos en la base y los volvería a
     * cachear (un comercio recién rechazado seguiría visible hasta 60 s).
     */
    public void evictAllForAccount(AccountId accountId) {
        evictNow(accountId);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evictNow(accountId);
                }
            });
        }
    }

    private void evictNow(AccountId accountId) {
        cache.evict(ProfileCacheKeys.profile(accountId));
        cache.evict(ProfileCacheKeys.interests(accountId));
        cache.evict(ProfileCacheKeys.preferences(accountId));
        cache.evict(ProfileCacheKeys.consents(accountId));
        cache.evict(ProfileCacheKeys.publicMerchant(accountId));
    }
}