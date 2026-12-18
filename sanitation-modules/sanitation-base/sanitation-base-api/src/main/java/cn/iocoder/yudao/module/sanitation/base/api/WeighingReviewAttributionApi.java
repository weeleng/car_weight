package cn.iocoder.yudao.module.sanitation.base.api;

/** Called within a review transaction that already holds the project row lock. */
public interface WeighingReviewAttributionApi {
    Names resolve(long tenantId, long projectId, long producerId, Long servicePointId);

    record Names(String producer, String servicePoint) {}
}
