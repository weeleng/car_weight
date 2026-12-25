package cn.iocoder.yudao.module.sanitation.event.controller.admin.exceptioncase.vo;

import lombok.Data;

import java.util.Map;

public final class OperationExceptionVO {
    private OperationExceptionVO() {}

    public record CandidateRow(String projectId, String sourceType, String sourceId, String exceptionType,
                               String sourceVersion, String sourceBusinessTime, String observedBasis,
                               String canonicalDigest, Map<String, Object> sourceSnapshot,
                               String activeEventId) {}

    public record EventRow(String id, String projectId, String sourceType, String sourceId,
                           String exceptionType, String sourceVersion, String observedAt,
                           String title, String description, int severity, int status, int version,
                           String createdByUserId) {}

    public record EventDetail(String id, String projectId, String sourceType, String sourceId,
                              String exceptionType, String sourceVersion, String observedAt,
                              String title, String description, int severity, int status, int version,
                              String createdByUserId, String sourceSha256,
                              Map<String, Object> sourceSnapshot) {}

    public record LogRow(String id, String projectId, String exceptionId, String requestId,
                         String actionType, Integer fromStatus, int toStatus, int resultVersion,
                         String actorUserId, String actedAt, String reason) {}

    public record Result(String id, int status, int version) {}

    @Data
    public static class CreateReq {
        private String projectId;
        private String sourceType;
        private String sourceId;
        private String exceptionType;
        private String expectedDigest;
        private String requestId;
        private String title;
        private String description;
        private Integer severity;
    }

    @Data
    public static class TransitionReq {
        private String projectId;
        private String id;
        private Integer expectedVersion;
        private String action;
        private String requestId;
        private String reason;
    }
}
