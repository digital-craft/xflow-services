package map.service.xflow_map_service.dao;

import map.service.xflow_map_service.models.enums.MapVersionUrgency;

import java.time.OffsetDateTime;
import java.util.UUID;

public class MapVersionDAO {

    public record CreateMapVersionRequest(
        String changeSummary,
        MapVersionUrgency urgency
    ) {}

    public record UpdateMapVersionRequest(
        String changeSummary,
        MapVersionUrgency urgency,
        String[] affectedLayers,
        OffsetDateTime coexistenceUntil,
        UUID planId
    ) {}

    public record PublishMapVersionRequest(
        MapVersionUrgency urgency,
        OffsetDateTime coexistenceUntil
    ) {}
    
}
