package map.service.xflow_map_service.dao;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssociateMapVersionRequest(
        @NotNull UUID mapVersionId
) {}
