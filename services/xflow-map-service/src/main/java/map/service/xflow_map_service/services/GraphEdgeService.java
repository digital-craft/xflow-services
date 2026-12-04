package map.service.xflow_map_service.services;

import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.GraphEdgeRequest;
import map.service.xflow_map_service.dto.GraphEdgeResponse;
import map.service.xflow_map_service.utils.mappers.GraphEdgeMapper;
import map.service.xflow_map_service.models.GraphEdge;
import map.service.xflow_map_service.models.GraphNode;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.repositories.GraphEdgeRepository;
import map.service.xflow_map_service.repositories.GraphNodeRepository;
import org.locationtech.jts.geom.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GraphEdgeService {

    @Value("${spatial.snap-distance-meters:2.0}")
    private double SNAP_DISTANCE_METERS;

    @Value("${spatial.srid:4326}")
    private int SRID;
    
    @Value("${spatial.earth-radius-meters:6371008.8}")
    private double EARTH_RADIUS_METERS;

    private final MapVersionService mapVersionService;
    private final GraphEdgeRepository graphEdgeRepository;
    private final GraphNodeRepository graphNodeRepository;
    private final GraphEdgeMapper graphEdgeMapper;

    private final GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), SRID);

    @Transactional
    public GraphEdgeResponse createEdge(UUID tenantId, UUID mapVersionId, GraphEdgeRequest request) {
        MapVersion mapVersion = mapVersionService.validateDraftMapVersionForTenant(mapVersionId, tenantId);

        LineString rawLineString = graphEdgeMapper.toLineString(request);
        Coordinate[] coordinates = rawLineString.getCoordinates();

        Point startPoint = createPoint4326(coordinates[0]);
        Point endPoint = createPoint4326(coordinates[coordinates.length - 1]);

        GraphNode sourceNode = findOrCreateNode(mapVersion, startPoint);
        GraphNode targetNode = findOrCreateNode(mapVersion, endPoint);

        if (sourceNode.getNodeId().equals(targetNode.getNodeId())) {
            throw new IllegalArgumentException(
                "An edge cannot have the same source and target nodes (nodeId = " + sourceNode.getNodeId() + ")"
            );
        }

        coordinates[0] = new Coordinate(sourceNode.getGeom().getCoordinate());
        coordinates[coordinates.length - 1] = new Coordinate(targetNode.getGeom().getCoordinate());

        LineString snappedLineString = geometryFactory.createLineString(coordinates);
        snappedLineString.setSRID(SRID);

        if (snappedLineString.getLength() == 0.0) {
            throw new IllegalArgumentException("The resulting geometry after snapping is degenerate");
        }

        Double weightBase = resolveWeightBase(request, snappedLineString);
        GraphEdge edge = GraphEdge.builder()
                .mapVersion(mapVersion)
                .sourceNodeId(sourceNode.getId())
                .targetNodeId(targetNode.getId())
                .source(sourceNode.getNodeId())
                .target(targetNode.getNodeId())
                .geom(snappedLineString)
                .weightBase(weightBase)
                .active(true)
                .build();

        GraphEdge saved = graphEdgeRepository.saveAndFlush(edge);
        return graphEdgeMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<GraphEdgeResponse> listEdges(UUID tenantId, UUID mapVersionId) {
        mapVersionService.validateMapVersionForTenant(mapVersionId, tenantId);
        return graphEdgeRepository.findAllByMapVersion_IdOrderByEdgeIdAsc(mapVersionId)
                .stream()
                .map(graphEdgeMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GraphEdgeResponse getEdge(UUID tenantId, UUID mapVersionId, UUID edgeId) {
        mapVersionService.validateMapVersionForTenant(mapVersionId, tenantId);
        GraphEdge edge = graphEdgeRepository.findByIdAndMapVersion_Id(edgeId, mapVersionId)
                .orElseThrow(() -> new IllegalArgumentException("Edge not found : " + edgeId));
        return graphEdgeMapper.toResponse(edge);
    }

    @Transactional
    public GraphEdgeResponse updateEdge(
            UUID tenantId,
            UUID mapVersionId,
            UUID edgeId,
            GraphEdgeRequest request
    ) {
        MapVersion mapVersion = mapVersionService.validateDraftMapVersionForTenant(mapVersionId, tenantId);

        GraphEdge edge = graphEdgeRepository.findByIdAndMapVersion_Id(edgeId, mapVersionId)
                .orElseThrow(() -> new IllegalArgumentException("Edge not found : " + edgeId));

        LineString lineStringToSave = edge.getGeom();
        boolean geometryChanged = false;

        if (request.geometry() != null) {
            GraphEdgeRequest dummyFeature = new GraphEdgeRequest(
                    "Feature",
                    request.geometry(),
                    null
            );
            LineString rawLineString = graphEdgeMapper.toLineString(dummyFeature);
            Coordinate[] coordinates = rawLineString.getCoordinates();

            Point startPoint = createPoint4326(coordinates[0]);
            Point endPoint = createPoint4326(coordinates[coordinates.length - 1]);

            GraphNode sourceNode = findOrCreateNode(mapVersion, startPoint);
            GraphNode targetNode = findOrCreateNode(mapVersion, endPoint);

            if (sourceNode.getNodeId().equals(targetNode.getNodeId())) {
                throw new IllegalArgumentException(
                        "An edge cannot have the same source and target nodes (nodeId = " + sourceNode.getNodeId() + ")"
                );
            }

            coordinates[0] = new Coordinate(sourceNode.getGeom().getCoordinate());
            coordinates[coordinates.length - 1] = new Coordinate(targetNode.getGeom().getCoordinate());

            LineString snappedLineString = geometryFactory.createLineString(coordinates);
            snappedLineString.setSRID(SRID);

            if (snappedLineString.getLength() == 0.0) {
                throw new IllegalArgumentException("The resulting geometry after snapping is degenerate");
            }

            edge.setSourceNodeId(sourceNode.getId());
            edge.setTargetNodeId(targetNode.getId());
            edge.setSource(sourceNode.getNodeId());
            edge.setTarget(targetNode.getNodeId());
            lineStringToSave = snappedLineString;
            geometryChanged = true;
        }

        edge.setGeom(lineStringToSave);

        if (request.properties() != null) {
            if (request.properties().weightBase() != null) {
                edge.setWeightBase(request.properties().weightBase());
            } else if (geometryChanged) {
                edge.setWeightBase(Math.max(computeLineStringLengthMeters(lineStringToSave), 0.01));
            }

            if (request.properties().active() != null) {
                edge.setActive(request.properties().active());
            }
        } else if (geometryChanged) {
            edge.setWeightBase(Math.max(computeLineStringLengthMeters(lineStringToSave), 0.01));
        }

        GraphEdge updated = graphEdgeRepository.save(edge);
        return graphEdgeMapper.toResponse(updated);
    }

    @Transactional
    public void deleteEdge(UUID tenantId, UUID mapVersionId, UUID edgeId) {
        mapVersionService.validateDraftMapVersionForTenant(mapVersionId, tenantId);

        GraphEdge edge = graphEdgeRepository.findByIdAndMapVersion_Id(edgeId, mapVersionId)
                .orElseThrow(() -> new IllegalArgumentException("Edge not found : " + edgeId));
        graphEdgeRepository.delete(edge);
    }

    private GraphNode findOrCreateNode(MapVersion mapVersion, Point point) {
        return graphNodeRepository
                .findClosestActiveNodeWithinDistance(mapVersion.getId(), point, SNAP_DISTANCE_METERS)
                .orElseGet(() -> createNode(mapVersion, point));
    }

    private GraphNode createNode(MapVersion mapVersion, Point point) {
        GraphNode node = GraphNode.builder()
                .mapVersion(mapVersion)
                .geom(point)
                .active(true)
                .build();

        return graphNodeRepository.saveAndFlush(node);
    }

    private Double resolveWeightBase(GraphEdgeRequest request, LineString lineString) {
        if (request.properties() != null && request.properties().weightBase() != null) {
            return request.properties().weightBase();
        }
        double lengthMeters = computeLineStringLengthMeters(lineString);
        return Math.max(lengthMeters, 0.01);
    }

    private double computeLineStringLengthMeters(LineString lineString) {
        Coordinate[] coords = lineString.getCoordinates();
        double totalMeters = 0.0;
        for (int i = 0; i < coords.length - 1; i++) {
            totalMeters += haversineMeters(coords[i].y, coords[i].x, coords[i + 1].y, coords[i + 1].x);
        }
        return totalMeters;
    }

    private double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double rLat1 = Math.toRadians(lat1);
        double rLat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(rLat1) * Math.cos(rLat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }

    private Point createPoint4326(Coordinate coordinate) {
        Point point = geometryFactory.createPoint(new Coordinate(coordinate.x, coordinate.y));
        point.setSRID(SRID);
        return point;
    }

}