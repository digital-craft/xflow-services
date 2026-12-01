package map.service.xflow_map_service.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ZoneTypeResponse(
        UUID id,
        UUID tenantId,
        String code,
        String label,
        String color,
        Boolean isSystem,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}