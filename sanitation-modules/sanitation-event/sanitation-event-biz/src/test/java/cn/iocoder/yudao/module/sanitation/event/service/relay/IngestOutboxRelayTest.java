package cn.iocoder.yudao.module.sanitation.event.service.relay;

import cn.iocoder.yudao.module.sanitation.event.config.IngestRelayProperties;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IngestOutboxRelayTest {
    @Test
    void excludesUnlistedTenantsAndRefusesAmbientTransactions() {
        var props = new IngestRelayProperties(true, List.of(1301L), 1,
                Duration.ofSeconds(1), Duration.ofSeconds(10), Duration.ofSeconds(1), 3);
        var relay = new IngestOutboxRelay(new DataSourceTransactionManager(), null, null, null, props, Clock.systemUTC());
        assertEquals(0, relay.runOnce(1302));
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertThrows(IllegalStateException.class, () -> relay.runOnce(1301));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
