package cn.iocoder.yudao.module.sanitation.operation.service.weighing;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewSubmitReqVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class WeighingReviewRulesTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void acceptsOnlyExactScaleBoundedDecimals() {
        assertEquals("0.000", WeighingReviewSubmitReqVO.weight("0").toPlainString());
        assertEquals("0.001", WeighingReviewSubmitReqVO.weight("0.001").toPlainString());
        assertEquals("999999999.999", WeighingReviewSubmitReqVO.weight("999999999.999").toPlainString());
        for (String invalid : new String[]{"-0.001", "1e0", "0.0000", "1,000", "01", "1000000000"}) {
            assertThrows(ServiceException.class, () -> WeighingReviewSubmitReqVO.weight(invalid));
        }
    }

    @Test
    void canonicalHashIsLengthFramedAndUsesSortedDetails() throws Exception {
        var body = json.readTree("""
                {"weighingId":"9223372036854775807","expectedRevision":3,"requestId":"fedcba98-1234-4321-8123-fedcba987654",
                 "decision":"CORRECTED","reason":" 责任归属复核 ","evidenceRef":" 票据 甲 ","reviewedNetWeight":"4",
                 "details":[{"weighingDetailId":"10","reviewedNetWeight":"1.5","attributionAction":"KEEP"},
                            {"weighingDetailId":"2","reviewedNetWeight":"2.5","attributionAction":"UNRESOLVED"}]}
                """);
        var parsed = WeighingReviewSubmitReqVO.parse(body);
        String actual = WeighingReviewRules.digest(1301, 13201, 13401, parsed);
        var stream = new java.io.ByteArrayOutputStream();
        var frames = new java.io.DataOutputStream(stream);
        String[] fields = {"1301", "13201", "9223372036854775807", "13401", "3", "CORRECTED",
                "责任归属复核", "票据 甲", "4.000", "2", "2", "2.500", "UNRESOLVED", null, null,
                "10", "1.500", "KEEP", null, null};
        for (var field : fields) {
            if (field == null) frames.writeInt(-1);
            else {
                byte[] bytes = field.getBytes(StandardCharsets.UTF_8);
                frames.writeInt(bytes.length);
                frames.write(bytes);
            }
        }
        assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(stream.toByteArray())), actual);
        assertNotEquals(actual, WeighingReviewRules.digest(1301, 13201, 13402, parsed));
    }
}
