package cn.iocoder.yudao.module.sanitation.operation.service.weighing;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import static org.junit.jupiter.api.Assertions.assertThrows;

class WeighingPersistenceServiceTest {
    @Test
    void rejectsUnestablishedOrMismatchedTenantBeforeTheTransaction() {
        var service = new WeighingPersistenceService(new DataSourceTransactionManager(), null, null, null, null);
        assertThrows(IllegalStateException.class, () -> service.rejectInvalidProjection(1301, 13));
        TenantContextHolder.setTenantId(1302L);
        try {
            assertThrows(IllegalStateException.class, () -> service.rejectInvalidProjection(1301, 13));
        } finally {
            TenantContextHolder.clear();
        }
    }
}
