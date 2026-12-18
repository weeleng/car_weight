package cn.iocoder.yudao.module.sanitation.operation.service.weighing;

import cn.iocoder.yudao.module.sanitation.base.api.WeighingReviewAttributionApi;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewSubmitReqVO;
import cn.iocoder.yudao.module.sanitation.operation.controller.admin.weighing.vo.WeighingReviewSubmitReqVO.Decision;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingDetailDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingRecordDO;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.weighing.WeighingReviewDetailDO;
import cn.iocoder.yudao.module.sanitation.operation.model.weighing.WeighingMode;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

final class WeighingReviewRules {
    private WeighingReviewRules() {}

    static boolean keepAllowed(WeighingRecordDO source, WeighingDetailDO detail) {
        return trustedHistory(source) && "RESOLVED".equals(detail.getAttributionStatus())
                && detail.getProducerId() != null && present(detail.getProducerNameSnapshot())
                && (detail.getServicePointId() == null || present(detail.getServicePointNameSnapshot()));
    }

    static boolean manualAllowed(WeighingRecordDO source, WeighingDetailDO detail) {
        return trustedHistory(source) && !"PROJECT_MISMATCH".equals(detail.getAttributionStatus());
    }

    private static boolean trustedHistory(WeighingRecordDO source) {
        return source.getOccurredAt() != null && "VERIFIED_DEVICE_TIME".equals(source.getTimeQuality())
                && source.getVehicleHistoryId() != null;
    }

    private static boolean present(String text) {
        return text != null && !text.isBlank();
    }

    static List<WeighingReviewDetailDO> validate(WeighingRecordDO source, List<WeighingDetailDO> details,
                                                WeighingReviewSubmitReqVO input, WeighingReviewAttributionApi attribution) {
        if (!input.decision().accepted()) return List.of();

        WeighingMode mode;
        try {
            mode = WeighingMode.valueOf(source.getWeighingMode());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw exception(BAD_REQUEST);
        }
        boolean allocated = mode == WeighingMode.SINGLE_BIN || mode == WeighingMode.DOUBLE_BIN_INDEPENDENT;
        if (details.size() > 2 || details.size() != input.details().size()
                || mode == WeighingMode.SINGLE_BIN && details.size() != 1
                || mode == WeighingMode.DOUBLE_BIN_INDEPENDENT && details.size() != 2) throw exception(BAD_REQUEST);

        var byId = new HashMap<Long, WeighingReviewSubmitReqVO.Detail>();
        for (var item : input.details()) {
            if (byId.put(item.weighingDetailId(), item) != null) throw exception(BAD_REQUEST);
        }

        boolean changed = !sameWeight(source.getNetWeight(), input.reviewedNetWeight());
        BigDecimal sum = BigDecimal.ZERO;
        var validated = new ArrayList<WeighingReviewDetailDO>();
        for (var original : details) {
            var item = byId.get(original.getId());
            if (item == null || !Objects.equals(original.getWeighingId(), source.getId())
                    || !Objects.equals(original.getTenantId(), source.getTenantId())
                    || allocated != (item.reviewedNetWeight() != null)) throw exception(BAD_REQUEST);
            if (allocated) {
                changed |= !sameWeight(original.getNetWeight(), item.reviewedNetWeight());
                sum = sum.add(item.reviewedNetWeight());
            }
            var row = new WeighingReviewDetailDO();
            row.setTenantId(source.getTenantId());
            row.setProjectId(source.getProjectId());
            row.setWeighingId(source.getId());
            row.setWeighingDetailId(original.getId());
            row.setDetailNo(original.getDetailNo());
            row.setReviewedNetWeight(item.reviewedNetWeight());
            changed |= resolve(source, original, input.decision(), item, row, attribution);
            validated.add(row);
        }
        if (allocated && sum.compareTo(input.reviewedNetWeight()) != 0
                || changed != (input.decision() == Decision.CORRECTED)) throw exception(BAD_REQUEST);
        return validated;
    }

    private static boolean resolve(WeighingRecordDO source, WeighingDetailDO origin, Decision decision,
                                   WeighingReviewSubmitReqVO.Detail input, WeighingReviewDetailDO row,
                                   WeighingReviewAttributionApi attribution) {
        boolean trustedOrigin = keepAllowed(source, origin);
        if (input.attributionAction() != WeighingReviewSubmitReqVO.Action.MANUAL
                && (input.producerId() != null || input.servicePointId() != null)) throw exception(BAD_REQUEST);
        switch (input.attributionAction()) {
            case KEEP -> {
                if (!trustedOrigin) throw exception(BAD_REQUEST);
                setAttribution(row, "SOURCE_SNAPSHOT", origin.getProducerId(), origin.getServicePointId(),
                        origin.getProducerNameSnapshot(), origin.getServicePointId() == null ? null : origin.getServicePointNameSnapshot());
                return false;
            }
            case UNRESOLVED -> {
                row.setAttributionState("UNRESOLVED");
                row.setAttributionOrigin("NONE");
                return trustedOrigin;
            }
            case MANUAL -> {
                if (decision != Decision.CORRECTED || !manualAllowed(source, origin) || input.producerId() == null
                        || trustedOrigin && Objects.equals(origin.getProducerId(), input.producerId())
                        && Objects.equals(origin.getServicePointId(), input.servicePointId())) throw exception(BAD_REQUEST);
                var names = attribution.resolve(source.getTenantId(), source.getProjectId(), input.producerId(), input.servicePointId());
                setAttribution(row, "MANUAL_EVIDENCE", input.producerId(), input.servicePointId(),
                        names.producer(), names.servicePoint());
                return true;
            }
        }
        throw exception(BAD_REQUEST);
    }

    private static void setAttribution(WeighingReviewDetailDO row, String origin, Long producer, Long point,
                                       String producerName, String pointName) {
        row.setAttributionState("CONFIRMED");
        row.setAttributionOrigin(origin);
        row.setProducerId(producer);
        row.setServicePointId(point);
        row.setProducerNameSnapshot(producerName);
        row.setServicePointNameSnapshot(pointName);
    }

    private static boolean sameWeight(BigDecimal original, BigDecimal requested) {
        return original != null && original.compareTo(requested) == 0;
    }

    static String digest(long tenant, long project, long actor, WeighingReviewSubmitReqVO input) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        add(digest, tenant, project, input.weighingId(), actor, input.expectedRevision(), input.decision(),
                input.reason(), input.evidenceRef(), input.reviewedNetWeight(), input.details().size());
        input.details().stream().sorted(Comparator.comparingLong(WeighingReviewSubmitReqVO.Detail::weighingDetailId))
                .forEach(item -> add(digest, item.weighingDetailId(), item.reviewedNetWeight(), item.attributionAction(),
                        item.producerId(), item.servicePointId()));
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void add(MessageDigest digest, Object... fields) {
        for (Object value : fields) {
            byte[] bytes = value == null ? null : value.toString().getBytes(StandardCharsets.UTF_8);
            digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes == null ? -1 : bytes.length).array());
            if (bytes != null) digest.update(bytes);
        }
    }
}
