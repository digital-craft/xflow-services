package map.service.xflow_map_service.dao;

import org.geojson.GeoJsonObject;

public record ObstacleRequest(
        GeoJsonObject geometry,

        ObstaclePropertiesDto properties
) {
    public record ObstaclePropertiesDto(
            Boolean active
    ) {}
}