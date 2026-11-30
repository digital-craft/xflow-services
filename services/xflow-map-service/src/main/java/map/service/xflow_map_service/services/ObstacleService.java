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

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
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
    private double snapDistanceMeters;

    private final ObstacleRepository obstacleRepository;
    private final MapVersionRepository mapVersionRepository;
    private final GeoJsonLineStringMapper lineStringMapper;
    private final ObstacleMapper obstacleMapper;

    @Transactional
    public ObstacleResponse createObstacle(UUID mapVersionId, CreateObstacleRequest request) {
        MapVersion mapVersion = getDraftMapVersion(mapVersionId);
        LineString rawLineString = lineStringMapper.toLineString(request.geometry());
        LineString snappedLineString = snapEndpoints(mapVersion.getId(), rawLineString, snapDistanceMeters);

        Obstacle obstacle = new Obstacle();
        obstacle.setMapVersion(mapVersion);
        obstacle.setGeom(snappedLineString);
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
    
    public Optional<Coordinate> findClosestEndpoint(UUID mapVersionId, Coordinate target, double maxDistance) {
        System.out.println("Finding closest endpoint for mapVersionId: " + mapVersionId + ", target: " + target + ", maxDistance: " + maxDistance);
        if (target == null) {
            return Optional.empty();
        }

        List<Obstacle> existingObstacles = obstacleRepository.findAllByMapVersion_IdAndActiveTrue(mapVersionId);

        Coordinate closest = null;
        double minDistance = Double.MAX_VALUE;

        for (Obstacle existing : existingObstacles) {
            LineString geom = existing.getGeom();
            if (geom == null || geom.isEmpty()) {
                continue;
            }

            Point startPt = geom.getStartPoint();
            Point endPt = geom.getEndPoint();

            for (Point candidatePt : List.of(startPt, endPt)) {
                if (candidatePt == null) {
                    continue;
                }
                Coordinate candidateCoord = candidatePt.getCoordinate();
                double distance = target.distance(candidateCoord);

                if (distance < maxDistance && distance < minDistance) {
                    minDistance = distance;
                    closest = candidateCoord.copy();
                }
            }
        }

        return Optional.ofNullable(closest);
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
