package map.service.xflow_map_service.services;

import map.service.xflow_map_service.dao.UpdateObstacleRequest;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Obstacle;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.repositories.ObstacleRepository;
import map.service.xflow_map_service.utils.exceptions.MapConflictException;
import map.service.xflow_map_service.utils.mappers.GeoJsonLineStringMapper;
import map.service.xflow_map_service.utils.mappers.ObstacleMapper;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ObstacleServiceTest {

    private final ObstacleRepository obstacleRepository = mock(ObstacleRepository.class);
    private final MapVersionRepository mapVersionRepository = mock(MapVersionRepository.class);
    private final GeoJsonLineStringMapper lineStringMapper = mock(GeoJsonLineStringMapper.class);
    private final ObstacleMapper obstacleMapper = mock(ObstacleMapper.class);
    private final ObstacleService service = new ObstacleService(
            obstacleRepository, mapVersionRepository, lineStringMapper, obstacleMapper);

    @Test
    void deleteSoftDeletesObstacleInDraftVersion() {
        UUID mapVersionId = UUID.randomUUID();
        UUID obstacleId = UUID.randomUUID();
        MapVersion mapVersion = new MapVersion();
        mapVersion.setStatus(MapVersionStatus.DRAFT);
        Obstacle obstacle = new Obstacle();
        obstacle.setActive(true);
        when(mapVersionRepository.findById(mapVersionId)).thenReturn(Optional.of(mapVersion));
        when(obstacleRepository.findByIdAndMapVersion_IdAndActiveTrue(obstacleId, mapVersionId))
                .thenReturn(Optional.of(obstacle));

        service.deleteObstacle(mapVersionId, obstacleId);

        assertFalse(obstacle.getActive());
        verify(obstacleRepository).save(obstacle);
    }

    @Test
    void updateRejectsPublishedMapVersion() {
        UUID mapVersionId = UUID.randomUUID();
        UUID obstacleId = UUID.randomUUID();
        MapVersion mapVersion = new MapVersion();
        mapVersion.setStatus(MapVersionStatus.PUBLISHED);
        when(mapVersionRepository.findById(mapVersionId)).thenReturn(Optional.of(mapVersion));

        assertThrows(MapConflictException.class,
                () -> service.updateObstacle(mapVersionId, obstacleId, new UpdateObstacleRequest(null)));

        verify(obstacleRepository, never())
                .findByIdAndMapVersion_IdAndActiveTrue(obstacleId, mapVersionId);
    }
}
