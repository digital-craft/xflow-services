package map.service.xflow_map_service.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record GraphEdgeResponse(
        UUID id,
        UUID mapVersionId,
        Long edgeId,
        UUID sourceNodeId,
        UUID targetNodeId,
        Long source,
        Long target,
        Double weightBase,
        Boolean active,
        List<List<Double>> coordinates,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}