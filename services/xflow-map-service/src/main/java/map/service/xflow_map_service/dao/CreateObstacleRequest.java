package map.service.xflow_map_service.dao;

import jakarta.validation.constraints.NotNull;
import org.geojson.GeoJsonObject;

public record CreateObstacleRequest(
        @NotNull GeoJsonObject geometry
) {}