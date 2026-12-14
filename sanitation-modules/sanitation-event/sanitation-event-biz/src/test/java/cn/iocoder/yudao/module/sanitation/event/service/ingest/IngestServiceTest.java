package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.device.api.ingress.TerminalIngressApi;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestEventMapper;
import cn.iocoder.yudao.module.sanitation.event.dal.mysql.ingest.IngestOutboxMapper;
import cn.iocoder.yudao.module.sanitation.ingress.core.IngressOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class IngestServiceTest {
    @Test
    void rejectsAmbientTransactionBeforeAuthenticationOrDatabaseWork() {
        var manager = mock(PlatformTransactionManager.class);
        var orchestrator = mock(IngressOrchestrator.class);
        var device = mock(TerminalIngressApi.class);
        var event = mock(IngestEventMapper.class);
        var outbox = mock(IngestOutboxMapper.class);
        var service = new IngestServiceImpl(manager, orchestrator, device, event, outbox);
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertEquals(IngestResult.EXTERNAL_TRANSACTION, service.persist(null));
            verifyNoInteractions(manager, orchestrator, device, event, outbox);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
