package map.service.xflow_map_service.dao;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UpdateZoneCapacityRequest(
    @NotNull(message = "Maximum capacity is required")
    @Positive(message = "Maximum capacity must be a positive value")
    Integer capacityMax
) {}