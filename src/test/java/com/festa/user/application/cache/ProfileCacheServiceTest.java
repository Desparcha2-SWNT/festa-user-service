package com.festa.user.application.cache;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.festa.user.domain.port.out.CachePort;
import com.festa.user.domain.vo.AccountId;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** El borrado de la caché se repite al confirmar la transacción: si no, una lectura intermedia recachea lo viejo. */
class ProfileCacheServiceTest {

    private final CachePort cache = mock(CachePort.class);
    private final ProfileCacheService service = new ProfileCacheService(cache);
    private final AccountId account = AccountId.of(UUID.randomUUID());

    @AfterEach
    void cleanup() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void cada_eviccion_cambia_la_generacion_del_comercio() {
        // Una lectura que empezó antes de la evicción guardó su resultado bajo la generación vieja y ya no se usa.
        service.evictAllForAccount(account);
        verify(cache).put(eq(ProfileCacheKeys.merchantGeneration(account)), anyString(), any(java.time.Duration.class));
    }

    @Test
    void sin_transaccion_borra_una_vez() {
        service.evictAllForAccount(account);
        verify(cache, times(5)).evict(anyString());
    }

    @Test
    void con_transaccion_vuelve_a_borrar_al_confirmar() {
        TransactionSynchronizationManager.initSynchronization();
        service.evictAllForAccount(account);
        verify(cache, times(5)).evict(anyString());

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(cache, times(10)).evict(anyString());
    }
}
