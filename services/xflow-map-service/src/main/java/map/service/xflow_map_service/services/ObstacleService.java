package map.service.xflow_map_service.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import map.service.xflow_map_service.dao.ObstacleRequest;
import map.service.xflow_map_service.dto.ObstacleResponse;
import map.service.xflow_map_service.utils.mappers.GeoJsonLineStringMapper;
import map.service.xflow_map_service.utils.mappers.ObstacleMapper;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Obstacle;
import map.service.xflow_map_service.repositories.ObstacleRepository;
import map.service.xflow_map_service.utils.exceptions.ResourceNotFoundException;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ObstacleService {
    
    @Value("${spatial.snap-distance-meters:2.0}")
    private double SNAP_DISTANCE_METERS;

    private final MapVersionService mapVersionService;
    private final ObstacleRepository obstacleRepository;
    private final GeoJsonLineStringMapper lineStringMapper;
    private final ObstacleMapper obstacleMapper;

    @Transactional
    public ObstacleResponse createObstacle(UUID tenantId, UUID mapVersionId, ObstacleRequest request) {
        if (request.geometry() == null) {
            throw new IllegalArgumentException("Geometry is required");
        }
        MapVersion mapVersion = mapVersionService.validateDraftMapVersionForTenant(mapVersionId, tenantId);
        LineString rawLineString = lineStringMapper.toLineString(request.geometry());
        LineString snappedLineString = snapEndpoints(mapVersion.getId(), rawLineString, SNAP_DISTANCE_METERS);

        Obstacle obstacle = new Obstacle();
        obstacle.setMapVersion(mapVersion);
        obstacle.setGeom(snappedLineString);
        obstacle.setActive(false);

        Obstacle saved = obstacleRepository.save(obstacle);
        return obstacleMapper.toResponse(saved);
    }

    @Transactional
    public ObstacleResponse updateObstacle(UUID tenantId, UUID mapVersionId, UUID obstacleId, ObstacleRequest request) {
        mapVersionService.validateDraftMapVersionForTenant(tenantId, mapVersionId);
        Obstacle obstacle = obstacleRepository.findByIdAndMapVersion_IdAndActiveFalse(obstacleId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("obstacle-not-found: " + obstacleId));

        if (request.geometry() != null) {
            LineString rawLineString = lineStringMapper.toLineString(request.geometry());
            LineString snappedLineString = snapEndpoints(mapVersionId, rawLineString, SNAP_DISTANCE_METERS);
            obstacle.setGeom(snappedLineString);
        }
        if (request.properties() != null && request.properties().active() != null) {
            obstacle.setActive(request.properties().active());
        }
        return obstacleMapper.toResponse(obstacleRepository.save(obstacle));
    }

    @Transactional
    public void deleteObstacle(UUID tenantId, UUID mapVersionId, UUID obstacleId) {
        mapVersionService.validateDraftMapVersionForTenant(mapVersionId, tenantId);
        Obstacle obstacle = obstacleRepository.findByIdAndMapVersion_Id(obstacleId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("obstacle-not-found: " + obstacleId));

        obstacleRepository.delete(obstacle);
    }

    @Transactional(readOnly = true)
    public List<ObstacleResponse> getObstaclesByVersion(UUID tenantId, UUID mapVersionId) {
        mapVersionService.validateMapVersionForTenant(mapVersionId, tenantId);
        return obstacleRepository.findAllByMapVersion_Id(mapVersionId)
                .stream()
                .map(obstacleMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ObstacleResponse getObstacleById(UUID tenantId, UUID mapVersionId, UUID obstacleId) {
        mapVersionService.validateMapVersionForTenant(mapVersionId, tenantId);
        Obstacle obstacle = obstacleRepository.findByIdAndMapVersion_Id(obstacleId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("obstacle-not-found: " + obstacleId));
        return obstacleMapper.toResponse(obstacle);
    }
    
    public Optional<Coordinate> findClosestEndpoint(UUID mapVersionId, Coordinate target, double maxDistance) {
        if (target == null) {
            return Optional.empty();
        }

        return obstacleRepository.findClosestEndpoint(
            mapVersionId,
            target.x,
            target.y,
            maxDistance
        )
        .map(endpoint -> new Coordinate(endpoint.getLongitude(), endpoint.getLatitude()));
    }

    public LineString snapEndpoints(UUID mapVersionId, LineString lineString, double maxDistance) {
        if (lineString == null || lineString.getNumPoints() < 2) {
            return lineString;
        }

        Coordinate[] coords = lineString.getCoordinates();
        Coordinate[] updatedCoords = new Coordinate[coords.length];
        for (int i = 0; i < coords.length; i++) {
            updatedCoords[i] = coords[i].copy();
        }

        boolean modified = false;

        Optional<Coordinate> snappedStart = findClosestEndpoint(mapVersionId, updatedCoords[0], maxDistance);
        if (snappedStart.isPresent()) {
            updatedCoords[0] = snappedStart.get().copy();
            modified = true;
        }

        int lastIndex = updatedCoords.length - 1;
        Optional<Coordinate> snappedEnd = findClosestEndpoint(mapVersionId, updatedCoords[lastIndex], maxDistance);
        if (snappedEnd.isPresent()) {
            updatedCoords[lastIndex] = snappedEnd.get().copy();
            modified = true;
        }

        if (!modified) {
            return lineString;
        }

        GeometryFactory factory = new GeometryFactory(
                new PrecisionModel(),
                lineString.getSRID()
        );
        return factory.createLineString(updatedCoords);
    }
}
