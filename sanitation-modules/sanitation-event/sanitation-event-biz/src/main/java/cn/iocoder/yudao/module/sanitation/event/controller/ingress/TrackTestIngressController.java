package cn.iocoder.yudao.module.sanitation.event.controller.ingress;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.TrackTestIngressService;
import cn.iocoder.yudao.module.sanitation.event.service.ingress.TrackTestEnvelopeParser;
import cn.iocoder.yudao.module.sanitation.event.config.TrackTestIngressProperties;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sanitation/test/ingress")
@Profile(TrackTestIngressProperties.PROFILE)
@ConditionalOnProperty(prefix = "yudao.sanitation.track-test", name = "enabled", havingValue = "true")
public class TrackTestIngressController {
    private final TrackTestIngressService service;

    public TrackTestIngressController(TrackTestIngressService service) {
        this.service = service;
    }

    @PermitAll
    @PostMapping(value = "/track", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_OCTET_STREAM_VALUE})
    public CommonResult<String> ingest(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                                      String authorization, @RequestBody byte[] body) {
        return switch (service.receive(authorization, body)) {
            case COMMITTED -> CommonResult.success("COMMITTED");
            case DUPLICATE_COMMITTED -> CommonResult.success("DUPLICATE_COMMITTED");
            case REJECTED -> CommonResult.error(403, "Isolated report refused");
            case UNAVAILABLE, EXTERNAL_TRANSACTION -> CommonResult.error(503, "Isolated ingestion unavailable");
        };
    }
}
