package com.festa.user.application.handler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.festa.user.application.cache.ProfileCacheService;
import com.festa.user.domain.event.inbound.AccountDeletedEvent;
import com.festa.user.domain.port.out.ConsentRepositoryPort;
import com.festa.user.domain.port.out.InterestRepositoryPort;
import com.festa.user.domain.port.out.MerchantRepositoryPort;
import com.festa.user.domain.port.out.MerchantVerificationEventRepositoryPort;
import com.festa.user.domain.port.out.PreferencesRepositoryPort;
import com.festa.user.domain.port.out.ProfileRepositoryPort;
import com.festa.user.domain.port.out.ReportRepositoryPort;
import com.festa.user.domain.vo.AccountId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Ley 1581: tras account.deleted no se sigue sirviendo el perfil ni la ficha pública desde la caché. */
class AccountDeletedCacheTest {

    @Test
    void el_borrado_de_la_cuenta_vacia_su_cache() {
        InboxSupport inbox = mock(InboxSupport.class);
        when(inbox.runOnce(any(), anyString(), any())).thenAnswer(inv -> {
            inv.getArgument(2, Runnable.class).run();
            return true;
        });
        ProfileCacheService cache = mock(ProfileCacheService.class);
        AccountDeletedHandler handler = new AccountDeletedHandler(
                inbox, mock(ProfileRepositoryPort.class), mock(InterestRepositoryPort.class),
                mock(PreferencesRepositoryPort.class), mock(ConsentRepositoryPort.class), mock(MerchantRepositoryPort.class),
                mock(MerchantVerificationEventRepositoryPort.class), mock(ReportRepositoryPort.class), cache);
        UUID account = UUID.randomUUID();

        handler.handle(new AccountDeletedEvent(UUID.randomUUID(), Instant.now(), "account.deleted", account));

        verify(cache).evictAllForAccount(AccountId.of(account));
    }
}
