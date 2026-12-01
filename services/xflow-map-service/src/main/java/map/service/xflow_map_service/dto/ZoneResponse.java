package map.service.xflow_map_service.dto;

import org.geojson.GeoJsonObject;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ZoneResponse(
    UUID id,
    UUID mapVersion,
    UUID zoneType,
    String name,
    Integer capacityMax,
    GeoJsonObject geom,
    Boolean active,
    UUID createdBy,
    UUID updatedBy,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    
}
