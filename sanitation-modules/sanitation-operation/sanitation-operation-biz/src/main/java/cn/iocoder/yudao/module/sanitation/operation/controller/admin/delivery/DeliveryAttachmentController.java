package cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.OffsetDateTime;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryAttachmentService;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryAttachmentDO;
import cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryCommandSupport;

import org.springframework.http.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import java.io.IOException;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@RestController
@RequestMapping("/sanitation/delivery/attachment")
@RequiredArgsConstructor
@Validated
public class DeliveryAttachmentController {
    private final DeliveryAttachmentService attachments;
    private static final String ATTACH = TransportBatchController.READ + " && @ss.hasPermission('sanitation:delivery:attachment')";

    @GetMapping("/page")
    @PreAuthorize(ATTACH)
    public CommonResult<PageResult<DeliveryAttachmentDO>> page(@RequestParam @Positive long deliveryId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return success(attachments.page(deliveryId,page,size));
    }

    @PostMapping("/upload")
    @PreAuthorize(ATTACH + " && (!#adjust || @ss.hasPermission('sanitation:delivery:adjust'))")
    public CommonResult<DeliveryCommandSupport.Result> upload(@Valid DeliveryVO.Command command,
            @RequestParam @Positive long batchId,@RequestParam @Positive int batchVersion,
            @RequestParam(defaultValue = "false") boolean adjust,@RequestPart MultipartFile file) throws IOException {
        if (file.getSize()<1 || file.getSize()>DeliveryAttachmentService.MAX_BYTES) throw exception(BAD_REQUEST);
        try (var input=file.getInputStream()) {
            return success(attachments.upload(command,batchId,batchVersion,file.getOriginalFilename(),
                    file.getContentType(),input.readNBytes(DeliveryAttachmentService.MAX_BYTES+1),adjust));
        }
    }

    @GetMapping("/download")
    @PreAuthorize(ATTACH)
    public ResponseEntity<byte[]> download(@RequestParam @Positive long id) {
        var file=attachments.download(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment()
                        .filename(file.name(),StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options","nosniff")
                .header(HttpHeaders.CACHE_CONTROL,"private, no-store")
                .contentType(MediaType.parseMediaType(file.type())).contentLength(file.content().length).body(file.content());
    }

}
