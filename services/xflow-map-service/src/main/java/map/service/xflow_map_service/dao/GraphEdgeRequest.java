package map.service.xflow_map_service.dao;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record GraphEdgeRequest(
        @NotNull(message = "Geometry type is required")
        String type,

        @NotNull(message = "Geometry is required")
        LineStringGeometryDto geometry,

        EdgePropertiesDto properties
) {
    public record LineStringGeometryDto(
            @NotNull(message = "Geometry type is required")
            String type,

            @NotEmpty(message = "Coordinates are required")
            List<List<Double>> coordinates
    ) {}

    public record EdgePropertiesDto(
            @Positive(message = "Base weight must be strictly positive")
            Double weightBase,

            Boolean bidirectional,

            @Positive(message = "Width must be strictly positive")
            Double widthMeters,

            Boolean active
    ) {}
}