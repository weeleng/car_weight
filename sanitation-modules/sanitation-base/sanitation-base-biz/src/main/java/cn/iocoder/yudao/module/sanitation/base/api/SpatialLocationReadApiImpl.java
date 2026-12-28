package cn.iocoder.yudao.module.sanitation.base.api;

import cn.iocoder.yudao.module.sanitation.base.controller.admin.location.vo.SpatialLocationVO.LocationView;
import cn.iocoder.yudao.module.sanitation.base.service.location.SpatialLocationRules;
import cn.iocoder.yudao.module.sanitation.base.service.location.SpatialLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class SpatialLocationReadApiImpl implements SpatialLocationReadApi {
    private final SpatialLocationService locations;

    @Override
    public Current current(long projectId, ObjectType type, long producerId, Long servicePointId) {
        if (type == null) throw new IllegalArgumentException("Missing spatial object type");
        SpatialLocationRules.ObjectType sourceType = SpatialLocationRules.ObjectType.valueOf(type.name());
        LocationView view = locations.get(new SpatialLocationRules.KeyArgs(
                projectId, sourceType, producerId, servicePointId));
        Long versionId = view.latest() == null ? null : Long.parseLong(view.latest().versionId());
        String coordinateSystem = null, longitude = null, latitude = null, accuracyM = null;
        if (view.latest() != null && view.latest().position() != null) {
            coordinateSystem = view.latest().position().coordinateSystem();
            longitude = view.latest().position().longitude();
            latitude = view.latest().position().latitude();
            accuracyM = view.latest().position().accuracyM();
        }
        boolean effective = view.archiveStatus() == 0
                && (view.parentStatus() == null || view.parentStatus() == 0);
        return new Current(Long.parseLong(view.projectId()), ObjectType.valueOf(view.type()),
                Long.parseLong(view.producerId()),
                view.servicePointId() == null ? null : Long.parseLong(view.servicePointId()),
                effective, view.state(), view.version(), versionId,
                view.latest() == null ? null : view.latest().actedAt(), coordinateSystem,
                longitude, latitude, accuracyM);
    }
}
