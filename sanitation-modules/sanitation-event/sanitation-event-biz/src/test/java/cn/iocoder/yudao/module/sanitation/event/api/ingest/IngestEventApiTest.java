package cn.iocoder.yudao.module.sanitation.event.api.ingest;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class IngestEventApiTest {
    @Test
    void rejectsAbsentForeignAndBypassedTenantBeforeReading() {
        var api = new IngestEventApiImpl(null, null);
        assertTrue(api.findCommitted(1301, 1).isEmpty());
        TenantContextHolder.setTenantId(1302L);
        try {
            assertTrue(api.findCommitted(1301, 1).isEmpty());
            TenantContextHolder.setIgnore(true);
            assertTrue(api.findCommitted(1302, 1).isEmpty());
        } finally {
            TenantContextHolder.clear();
        }
    }
}
