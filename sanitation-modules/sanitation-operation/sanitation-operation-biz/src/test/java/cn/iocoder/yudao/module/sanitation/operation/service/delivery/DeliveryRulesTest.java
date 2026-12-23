package cn.iocoder.yudao.module.sanitation.operation.service.delivery;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class DeliveryRulesTest {
    @Test
    void exactDecimalDifferentiatesMissingAndZero() {
        assertEquals(new BigDecimal("0.000"),DeliveryRules.weight("0"));
        assertEquals(new BigDecimal("999999999.999"),DeliveryRules.weight("999999999.999"));
        for (var invalid : new String[]{"-1","1.2345","1e2","1000000000","NaN"})
            assertThrows(ServiceException.class,()->DeliveryRules.weight(invalid));
        var zero=DeliveryRules.weight("0");
        var two=DeliveryRules.weight("2");
        assertNull(DeliveryRules.difference(null,zero,0));
        assertNull(DeliveryRules.difference(two,zero,1));
        assertEquals(two,DeliveryRules.difference(two,zero,0));
        assertNull(DeliveryRules.rate(two,zero));
        assertEquals(new BigDecimal("33.333333"),DeliveryRules.rate(DeliveryRules.weight("1"),DeliveryRules.weight("3")));
        assertTrue(DeliveryRules.exceeds(DeliveryRules.weight("1"),DeliveryRules.weight("3"),DeliveryRules.threshold("33.333")));
        assertFalse(DeliveryRules.exceeds(DeliveryRules.weight("1"),DeliveryRules.weight("3"),DeliveryRules.threshold("33.334")));
    }

    @Test
    void validatesAttachmentTypeNameAndSize() {
        var pdf="%PDF-1.4".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        assertDoesNotThrow(()->DeliveryAttachmentService.validate("隔离凭证.pdf","application/pdf",pdf));
        assertThrows(ServiceException.class,()->DeliveryAttachmentService.validate("../ticket.pdf","application/pdf",pdf));
        assertThrows(ServiceException.class,()->DeliveryAttachmentService.validate("ticket.html.pdf","application/pdf",pdf));
        assertThrows(ServiceException.class,()->DeliveryAttachmentService.validate("ticket.jpg","image/jpeg",pdf));
        assertThrows(ServiceException.class,()->DeliveryAttachmentService.validate("ticket.pdf","application/pdf",new byte[2*1024*1024+1]));
    }
}
