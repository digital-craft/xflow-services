package map.service.xflow_map_service.services;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.MapVersionDAO.CreateMapVersionRequest;
import map.service.xflow_map_service.dao.MapVersionDAO.PublishMapVersionRequest;
import map.service.xflow_map_service.dao.MapVersionDAO.UpdateMapVersionRequest;
import map.service.xflow_map_service.dto.MapVersionResponse;
import map.service.xflow_map_service.models.GraphEdge;
import map.service.xflow_map_service.models.GraphNode;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Obstacle;
import map.service.xflow_map_service.models.Plan;
import map.service.xflow_map_service.models.Zone;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.models.enums.MapVersionUrgency;
import map.service.xflow_map_service.repositories.GraphEdgeRepository;
import map.service.xflow_map_service.repositories.GraphNodeRepository;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.repositories.ObstacleRepository;
import map.service.xflow_map_service.repositories.PlanRepository;
import map.service.xflow_map_service.repositories.ZoneRepository;
import map.service.xflow_map_service.utils.exceptions.MapConflictException;
import map.service.xflow_map_service.utils.exceptions.ResourceNotFoundException;
import map.service.xflow_map_service.utils.mappers.MapVersionMapper;
import map.service.xflow_map_service.utils.publishers.MapPublicationEventPublisher;

@Service
@RequiredArgsConstructor
public class MapVersionService {

    private final MapVersionRepository mapVersionRepository;
    private final PlanRepository planRepository;
    private final MapVersionMapper mapVersionMapper;
    private final ZoneRepository zoneRepository;
    private final GraphNodeRepository graphNodeRepository;
    private final GraphEdgeRepository graphEdgeRepository;
    private final ObstacleRepository obstacleRepository;
    private final GraphConnectivityService graphConnectivityService;
    private final MapPublicationEventPublisher mapPublicationEventPublisher;

    @Transactional
    public MapVersionResponse createDraft(UUID planId, UUID tenantId, CreateMapVersionRequest request) {
        Plan plan = planRepository.findByIdAndTenantIdForUpdate(planId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("plan-not-found: " + planId));

        if (mapVersionRepository.existsByPlan_IdAndStatus(planId, MapVersionStatus.DRAFT)) {
            throw new MapConflictException("a-draft-map-version-already-exists-for-plan: " + planId);
        }

        var previousVersion = mapVersionRepository.findFirstByPlan_IdAndTenantIdOrderBySequenceNumberDesc(
                planId, tenantId);
        MapVersion mapVersion = mapVersionMapper.toEntity(request);
        Integer lastSequence = mapVersionRepository.findMaxSequenceNumberByTenantId(plan.getTenantId());
        mapVersion.setSequenceNumber(lastSequence + 1);
        mapVersion.setTenantId(plan.getTenantId());
        mapVersion.setPlan(plan);
        MapVersion saved = mapVersionRepository.save(mapVersion);
        previousVersion.ifPresent(previous -> copyGeometry(previous, saved));
        return mapVersionMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public MapVersionResponse getById(UUID id, UUID tenantId) {
        MapVersion mapVersion = mapVersionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("map-version-not-found: " + id));
        return mapVersionMapper.toResponse(mapVersion);
    }

    @Transactional(readOnly = true)
    public Page<MapVersionResponse> getAllByTenant(UUID tenantId, Pageable pageable) {
        return mapVersionRepository.findByTenantId(tenantId, pageable)
                .map(mapVersionMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<MapVersionResponse> getAllByPlan(UUID planId, UUID tenantId) {
        planRepository.findByIdAndTenantId(planId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("plan-not-found: " + planId));

        return mapVersionRepository.findAllByPlan_IdAndTenantIdOrderBySequenceNumberDesc(planId, tenantId)
                .stream()
                .map(mapVersionMapper::toResponse)
                .toList();
    }

    @Transactional
    public MapVersionResponse update(UUID id, UUID tenantId, UpdateMapVersionRequest request) {
        MapVersion mapVersion = mapVersionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("map-version-not-found: " + id));

        if (!MapVersionStatus.DRAFT.equals(mapVersion.getStatus())) {
            throw new MapConflictException("only-draft-map-versions-can-be-updated: " + id);
        }

        if (request.planId() != null
                && (mapVersion.getPlan() == null || !request.planId().equals(mapVersion.getPlan().getId()))) {
            Plan plan = planRepository.findByIdAndTenantIdForUpdate(request.planId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("plan-not-found: " + request.planId()));
            if (mapVersionRepository.existsByPlan_IdAndStatusAndIdNot(
                    plan.getId(), MapVersionStatus.DRAFT, id)) {
                throw new MapConflictException("a-draft-map-version-already-exists-for-plan: " + plan.getId());
            }
            mapVersion.setPlan(plan);
        }

        mapVersionMapper.updateEntityFromDto(request, mapVersion);
        MapVersion updated = mapVersionRepository.save(mapVersion);
        return mapVersionMapper.toResponse(updated);
    }

    @Transactional
    public MapVersionResponse publish(UUID id, UUID tenantId, PublishMapVersionRequest request) {
        MapVersion mapVersion = mapVersionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("map-version-not-found: " + id));

        if (!MapVersionStatus.DRAFT.equals(mapVersion.getStatus())) {
            throw new MapConflictException("only-draft-map-versions-can-be-published: " + id);
        }

        Plan plan = mapVersion.getPlan();
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime coexistance = now;
        MapVersionUrgency urgency = MapVersionUrgency.NORMAL;
        if (plan != null) {
            planRepository.findByIdAndTenantIdForUpdate(plan.getId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("plan-not-found: " + plan.getId()));
            markCurrentPublishedUnused(plan.getId(), id);
        }
        if (request != null) {
            coexistance = request.coexistenceUntil() == null ? now.plusSeconds(60) : request.coexistenceUntil();
            urgency = request.urgency() == null ? MapVersionUrgency.NORMAL : request.urgency();
        }

        if (urgency == MapVersionUrgency.IMMEDIATE) {
            coexistance = now;
        }

        graphConnectivityService.assertGraphConnectedForPublication(mapVersion.getId());
        Integer nextSequenceNumber = mapVersionRepository.findMaxSequenceNumberByPlanId(plan.getId()) + 1;

        mapVersion.setStatus(MapVersionStatus.PUBLISHED);
        mapVersion.setUrgency(urgency);
        mapVersion.setPublishedAt(now);
        mapVersion.setPublishedBy(tenantId);
        mapVersion.setSequenceNumber(nextSequenceNumber.intValue());
        mapVersion.setCoexistenceUntil(coexistance);

        MapVersion published = mapVersionRepository.save(mapVersion);
        MapVersionResponse response = mapVersionMapper.toResponse(published);
        mapPublicationEventPublisher.publish(response);
        return response;
    }

    @Transactional(readOnly = true)
    public MapVersionResponse getCurrentMapVersion(UUID tenantId, UUID planId) {
        MapVersion currentVersion = mapVersionRepository
            .findFirstByPlan_IdAndPlan_TenantIdAndStatusOrderBySequenceNumberDesc(
                    planId, tenantId, MapVersionStatus.PUBLISHED
            )
            .orElseThrow(() -> new IllegalArgumentException(
                    "No published map version found for map " + planId
            ));
        return mapVersionMapper.toResponse(currentVersion);
    }

    @Transactional
    public void delete(UUID id, UUID tenantId) {
        MapVersion mapVersion = mapVersionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("map-version-not-found: " + id));

        if (MapVersionStatus.PUBLISHED.equals(mapVersion.getStatus())) {
            throw new MapConflictException("published-map-versions-cannot-be-deleted: " + id);
        }
        mapVersionRepository.delete(mapVersion);
    }

    @Transactional
    public void markCurrentPublishedUnused(UUID planId, UUID exceptMapVersionId) {
        var currentVersions = mapVersionRepository.findByPlan_IdAndStatusAndIdNot(
                planId, MapVersionStatus.PUBLISHED, exceptMapVersionId);
        currentVersions.forEach(version -> version.setStatus(MapVersionStatus.UNUSED));
        mapVersionRepository.saveAll(currentVersions);
    }

    private void copyGeometry(MapVersion source, MapVersion target) {
        List<Zone> zones = (List<Zone>) zoneRepository.findByMapVersion_Id(source.getId()).stream()
                .map(zone -> Zone.builder()
                        .mapVersion(target)
                        .zoneType(zone.getZoneType())
                        .name(zone.getName())
                        .capacityMax(zone.getCapacityMax())
                        .geom(zone.getGeom().copy())
                        .active(zone.getActive())
                        .build())
                .toList();
        zoneRepository.saveAll(zones);

        List<GraphNode> sourceNodes = graphNodeRepository.findAllByMapVersion_Id(source.getId());
        List<GraphNode> copiedNodes = (List<GraphNode>) sourceNodes.stream()
                .map(node -> GraphNode.builder()
                        .mapVersion(target)
                        .geom((Point) node.getGeom().copy())
                        .active(node.getActive())
                        .build())
                .toList();
        List<GraphNode> savedNodes = graphNodeRepository.saveAllAndFlush(copiedNodes);
        Map<UUID, GraphNode> copiedNodesBySourceId = new HashMap<>();
        for (int i = 0; i < sourceNodes.size(); i++) {
            copiedNodesBySourceId.put(sourceNodes.get(i).getId(), savedNodes.get(i));
        }

        List<GraphEdge> edges = (List<GraphEdge>) graphEdgeRepository.findAllByMapVersion_IdOrderByEdgeIdAsc(source.getId()).stream()
                .map(edge -> {
                    GraphNode sourceNode = copiedNodesBySourceId.get(edge.getSourceNodeId());
                    GraphNode targetNode = copiedNodesBySourceId.get(edge.getTargetNodeId());
                    if (sourceNode == null || targetNode == null) {
                        throw new IllegalStateException(
                                "graph-edge-references-node-outside-map-version: " + edge.getId());
                    }
                    return GraphEdge.builder()
                            .mapVersion(target)
                            .sourceNodeId(sourceNode.getId())
                            .targetNodeId(targetNode.getId())
                            .geom((LineString) edge.getGeom().copy())
                            .weightBase(edge.getWeightBase())
                            .active(edge.getActive())
                            .source(sourceNode.getNodeId())
                            .target(targetNode.getNodeId())
                            .build();
                })
                .toList();
        graphEdgeRepository.saveAll(edges);

        List<Obstacle> obstacles = (List<Obstacle>) obstacleRepository.findAllByMapVersion_Id(source.getId()).stream()
                .map(obstacle -> Obstacle.builder()
                        .mapVersion(target)
                        .geom((LineString) obstacle.getGeom().copy())
                        .active(obstacle.getActive())
                        .build())
                .toList();
        obstacleRepository.saveAll(obstacles);
    }

    public MapVersion validateMapVersionForTenant(UUID mapVersionId, UUID tenantId) {
        return mapVersionRepository.findByIdAndTenantId(mapVersionId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("map-version-not-found: " + mapVersionId));
    }

    public MapVersion validateDraftMapVersionForTenant(UUID mapVersionId, UUID tenantId) {
        MapVersion mapVersion = validateMapVersionForTenant(mapVersionId, tenantId);
        if (!MapVersionStatus.DRAFT.equals(mapVersion.getStatus())) {
            throw new MapConflictException("zones-can-only-be-modified-on-draft-map-versions: " + mapVersionId);
        }
        return mapVersion;
    }

}
