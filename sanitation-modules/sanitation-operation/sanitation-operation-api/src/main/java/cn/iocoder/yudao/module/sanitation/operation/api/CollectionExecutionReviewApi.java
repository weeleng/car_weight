package cn.iocoder.yudao.module.sanitation.operation.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface CollectionExecutionReviewApi {
    record TaskPoint(long pointId, long producerId, Long servicePointId, String producerName,
                     String pointName, int sequenceNo, Integer result, LocalDateTime resultAt) {}

    record RoutePoint(long producerId, Long servicePointId, String producerName,
                      String pointName, int sequenceNo) {}

    record Generation(long generationId, LocalDateTime generatedAt, long planId, long taskId) {}

    record Route(long routeId, long routeVersionId, int version, String name,
                 List<RoutePoint> points) {
        public Route {
            points = List.copyOf(points);
        }
    }

    record Schedule(long scheduleId, long scheduleVersionId, int version, String name) {}

    record Origin(String state, Generation generation, Route route, Schedule schedule) {}

    record TaskContext(long taskId, int taskVersion, long projectId, long vehicleId,
                       String planId, String name, int status, LocalDate workDate,
                       LocalDateTime plannedStart, LocalDateTime plannedEnd,
                       LocalDateTime actualStart, LocalDateTime actualEnd,
                       List<TaskPoint> currentPoints, Origin origin) {
        public TaskContext {
            currentPoints = List.copyOf(currentPoints);
        }
    }

    TaskContext read(long projectId, long taskId, long vehicleId, int taskVersion);
}
