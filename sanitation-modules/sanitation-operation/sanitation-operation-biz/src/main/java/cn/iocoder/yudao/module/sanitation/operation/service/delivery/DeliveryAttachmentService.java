package cn.iocoder.yudao.module.sanitation.operation.service.delivery;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.device.api.CollectionVehicleApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.delivery.vo.DeliveryVO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryAttachmentDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryAttachmentMapper;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery.DeliveryRecordMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryRules.*;
import static cn.iocoder.yudao.module.sanitation.operation.service.delivery.DeliveryCommandSupport.*;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@RequiredArgsConstructor
public class DeliveryAttachmentService {
    public static final int MAX_BYTES=2*1024*1024;
    private final ProjectAccessApi access;
    private final CollectionVehicleApi vehicles;
    private final DeliveryAttachmentMapper attachments;
    private final DeliveryRecordMapper deliveries;
    private final TransportBatchService transport;
    private final DeliveryCommandSupport commands;

    public record Download(String name,String type,String digest,byte[] content) {}

    @Transactional(isolation=Isolation.READ_COMMITTED,rollbackFor=Exception.class)
    public Result upload(DeliveryVO.Command req,long batchId,int batchVersion,String name,String type,byte[] bytes,
                         boolean adjust) {
        long id=target(req.id(),req.expectedVersion());
        validate(name,type,bytes);
        String hash=hash(bytes);
        return commands.execute(req,1,"ATTACH_UPLOAD",adjust,List.of(batchId,batchVersion,name,type,bytes.length,hash),()->{
            var old=transport.read(req.projectId(),batchId);
            vehicles.lockAssignedTaskVehicle(req.projectId(),old.getVehicleId());
            var batch=transport.lock(req.projectId(),batchId,batchVersion);
            var delivery=deliveries.lock(req.projectId(),id);
            check(delivery!=null && delivery.getBatchId()==batchId && delivery.getVersion().equals(req.expectedVersion())
                    && batch.getStatus()!=CANCELLED && delivery.getStatus()!=VOIDED
                    && (delivery.getStatus()!=ACCEPTED || adjust));
            var prior=attachments.selectOne(Wrappers.<DeliveryAttachmentDO>lambdaQuery()
                    .eq(DeliveryAttachmentDO::getDeliveryId,id).eq(DeliveryAttachmentDO::getSha256,hash).last("FOR UPDATE"));
            if (prior!=null) {
                check(prior.getFileName().equals(name) && prior.getMediaType().equals(type) && prior.getByteLength()==bytes.length);
            } else {
                check(attachments.selectCount(Wrappers.<DeliveryAttachmentDO>lambdaQuery()
                        .eq(DeliveryAttachmentDO::getDeliveryId,id))<12);
                prior=new DeliveryAttachmentDO();
                prior.setProjectId(req.projectId()); prior.setDeliveryId(id); prior.setFileName(name);
                prior.setMediaType(type); prior.setByteLength(bytes.length); prior.setSha256(hash); prior.setFileContent(bytes);
                prior.setActorUserId(SecurityFrameworkUtils.getLoginUserId());
                attachments.insert(prior);
                delivery.setVersion(Math.incrementExact(delivery.getVersion()));
                deliveries.updateById(delivery);
                transport.bump(batch);
            }
            return new Change(new Result(Long.toString(id),delivery.getVersion(),Long.toString(batchId),
                    batch.getVersion(),null,prior.getId().toString()),null,
                    Map.of("id",prior.getId().toString(),"sha256",hash,"name",name,"size",bytes.length,"mediaType",type));
        });
    }

    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public PageResult<DeliveryAttachmentDO> page(long deliveryId,int page,int size) {
        access.requireTenant();
        var record=deliveries.selectById(deliveryId);
        if (record==null) throw exception(FORBIDDEN);
        access.requireProject(record.getProjectId());
        var response=attachments.selectPage(new Page<>(page,size),Wrappers.<DeliveryAttachmentDO>lambdaQuery()
                .eq(DeliveryAttachmentDO::getDeliveryId,deliveryId).orderByAsc(DeliveryAttachmentDO::getId));
        return new PageResult<>(response.getRecords(),response.getTotal());
    }

    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public Download download(long id) {
        long tenant=access.requireTenant();
        var row=attachments.selectById(id);
        if (row==null) throw exception(FORBIDDEN);
        access.requireProject(row.getProjectId());
        var blob=attachments.content(tenant,row.getProjectId(),row.getDeliveryId(),id);
        var bytes=blob==null?null:blob.getFileContent();
        if (bytes==null || bytes.length!=row.getByteLength() || !hash(bytes).equals(row.getSha256()))
            throw new IllegalStateException("Stored delivery attachment integrity mismatch");
        return new Download(row.getFileName(),row.getMediaType(),row.getSha256(),bytes);
    }

    static void validate(String name,String type,byte[] data) {
        check(data.length>=1 && data.length<=MAX_BYTES && name!=null
                && name.matches("[\\p{L}\\p{N} _-]{1,120}\\.(?i:pdf|jpg|jpeg|png)"));
        String extension=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
        check(switch (extension) {
            case "pdf" -> "application/pdf".equals(type) && starts(data,"%PDF-".getBytes(StandardCharsets.US_ASCII));
            case "jpg","jpeg" -> "image/jpeg".equals(type) && starts(data,new byte[]{(byte)255,(byte)216,(byte)255});
            case "png" -> "image/png".equals(type) && starts(data,new byte[]{(byte)137,80,78,71,13,10,26,10});
            default -> false;
        });
    }

    private static boolean starts(byte[] data, byte[] magic) {
        return data.length>=magic.length && Arrays.equals(data,0,magic.length,magic,0,magic.length);
    }
}
