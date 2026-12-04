package map.service.xflow_map_service.dao;

import org.geojson.GeoJsonObject;

import java.util.UUID;

public record ZoneRequest(
        UUID zoneType,
        String name,
        Integer capacityMax,
        GeoJsonObject geometry
) {
}
