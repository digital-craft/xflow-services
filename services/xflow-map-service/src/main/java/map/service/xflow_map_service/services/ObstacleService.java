package map.service.xflow_map_service.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import map.service.xflow_map_service.dao.CreateObstacleRequest;
import map.service.xflow_map_service.dao.UpdateObstacleRequest;
import map.service.xflow_map_service.dto.ObstacleResponse;
import map.service.xflow_map_service.utils.mappers.GeoJsonLineStringMapper;
import map.service.xflow_map_service.utils.mappers.ObstacleMapper;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Obstacle;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.repositories.ObstacleRepository;
import map.service.xflow_map_service.utils.exceptions.MapConflictException;
import map.service.xflow_map_service.utils.exceptions.ResourceNotFoundException;
import org.locationtech.jts.geom.LineString;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ObstacleService {
    private final ObstacleRepository obstacleRepository;
    private final MapVersionRepository mapVersionRepository;
    private final GeoJsonLineStringMapper lineStringMapper;
    private final ObstacleMapper obstacleMapper;

    @Transactional
    public ObstacleResponse createObstacle(UUID mapVersionId, CreateObstacleRequest request) {
        MapVersion mapVersion = getDraftMapVersion(mapVersionId);
        LineString lineString = lineStringMapper.toLineString(request.geometry());

        Obstacle obstacle = new Obstacle();
        obstacle.setMapVersion(mapVersion);
        obstacle.setGeom(lineString);
        obstacle.setActive(true);

        Obstacle saved = obstacleRepository.save(obstacle);
        return obstacleMapper.toResponse(saved);
    }

    @Transactional
    public ObstacleResponse updateObstacle(UUID mapVersionId, UUID obstacleId, UpdateObstacleRequest request) {
        getDraftMapVersion(mapVersionId);
        Obstacle obstacle = obstacleRepository.findByIdAndMapVersion_IdAndActiveTrue(obstacleId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("obstacle-not-found: " + obstacleId));

        obstacle.setGeom(lineStringMapper.toLineString(request.geometry()));
        return obstacleMapper.toResponse(obstacleRepository.save(obstacle));
    }

    @Transactional
    public void deleteObstacle(UUID mapVersionId, UUID obstacleId) {
        getDraftMapVersion(mapVersionId);
        Obstacle obstacle = obstacleRepository.findByIdAndMapVersion_IdAndActiveTrue(obstacleId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("obstacle-not-found: " + obstacleId));

        obstacle.setActive(false);
        obstacleRepository.save(obstacle);
    }

    @Transactional(readOnly = true)
    public List<ObstacleResponse> getObstaclesByVersion(UUID mapVersionId) {
        return obstacleRepository.findByMapVersion_IdAndActiveTrue(mapVersionId)
                .stream()
                .map(obstacleMapper::toResponse)
                .toList();
    }

    private MapVersion getDraftMapVersion(UUID mapVersionId) {
        MapVersion mapVersion = mapVersionRepository.findById(mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("map-version-not-found: " + mapVersionId));
        if (!MapVersionStatus.DRAFT.equals(mapVersion.getStatus())) {
            throw new MapConflictException("obstacles-can-only-be-modified-on-draft-map-versions: " + mapVersionId);
        }
        return mapVersion;
    }
}
