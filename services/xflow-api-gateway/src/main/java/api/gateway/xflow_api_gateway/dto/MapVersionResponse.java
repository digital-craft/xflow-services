package api.gateway.xflow_api_gateway.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record MapVersionResponse(
    UUID id,
    UUID tenantId,
    String status,
    Integer sequenceNumber,
    OffsetDateTime publishedAt,
    UUID publishedBy,
    String changeSummary,
    String urgency,
    String[] affectedLayers,
    OffsetDateTime coexistenceUntil,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt,
    UUID createdBy,
    UUID updatedBy,
    UUID planId
) {}