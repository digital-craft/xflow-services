package map.service.xflow_map_service.services;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.MapVersionDAO.CreateMapVersionRequest;
import map.service.xflow_map_service.dao.MapVersionDAO.PublishMapVersionRequest;
import map.service.xflow_map_service.dao.MapVersionDAO.UpdateMapVersionRequest;
import map.service.xflow_map_service.dto.MapVersionResponse;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Plan;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.models.enums.MapVersionUrgency;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.repositories.PlanRepository;
import map.service.xflow_map_service.utils.exceptions.MapConflictException;
import map.service.xflow_map_service.utils.exceptions.ResourceNotFoundException;
import map.service.xflow_map_service.utils.mappers.MapVersionMapper;

@Service
@RequiredArgsConstructor
public class MapVersionService {

    private final MapVersionRepository mapVersionRepository;
    private final PlanRepository planRepository;
    private final MapVersionMapper mapVersionMapper;

    @Transactional
    public MapVersionResponse createDraft(UUID planId, UUID tenantId, CreateMapVersionRequest request) {
        Plan plan = planRepository.findByIdAndTenantIdForUpdate(planId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("plan-not-found: " + planId));

        if (mapVersionRepository.existsByPlan_IdAndStatus(planId, MapVersionStatus.DRAFT)) {
            throw new MapConflictException("a-draft-map-version-already-exists-for-plan: " + planId);
        }

        MapVersion mapVersion = mapVersionMapper.toEntity(request);
        Integer lastSequence = mapVersionRepository.findMaxSequenceNumberByTenantId(plan.getTenantId());
        mapVersion.setSequenceNumber(lastSequence + 1);
        mapVersion.setTenantId(plan.getTenantId());
        mapVersion.setPlan(plan);
        mapVersion.setStatus(MapVersionStatus.DRAFT);
        if (mapVersion.getUrgency() == null) {
            mapVersion.setUrgency(MapVersionUrgency.NORMAL);
        }
        if (mapVersion.getAffectedLayers() == null) {
            mapVersion.setAffectedLayers(new String[0]);
        }

        MapVersion saved = mapVersionRepository.save(mapVersion);
        return mapVersionMapper.toResponse(saved);
    }

    public MapVersionResponse getById(UUID id) {
        MapVersion mapVersion = mapVersionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("map-version-not-found: " + id));
        return mapVersionMapper.toResponse(mapVersion);
    }

    public Page<MapVersionResponse> getAllByTenant(UUID tenantId, Pageable pageable) {
        return mapVersionRepository.findByTenantId(tenantId, pageable)
                .map(mapVersionMapper::toResponse);
    }

    @Transactional
    public MapVersionResponse update(UUID id, UUID tenantId, UpdateMapVersionRequest request) {
        MapVersion mapVersion = mapVersionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("map-version-not-found: " + id));

        if (!MapVersionStatus.DRAFT.equals(mapVersion.getStatus())) {
            throw new MapConflictException("only-draft-map-versions-can-be-updated: " + id);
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
        if (plan != null) {
            planRepository.findByIdAndTenantIdForUpdate(plan.getId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("plan-not-found: " + plan.getId()));
            markCurrentPublishedUnused(plan.getId(), id);
        }

        mapVersion.setStatus(MapVersionStatus.PUBLISHED);
        mapVersion.setPublishedAt(OffsetDateTime.now());
        mapVersion.setPublishedBy(UUID.fromString("00000000-0000-0000-0000-000000000000"));
        mapVersion.setCoexistenceUntil(request == null ? null : request.coexistenceUntil());

        MapVersion published = mapVersionRepository.save(mapVersion);
        return mapVersionMapper.toResponse(published);
    }

    @Transactional
    public void markCurrentPublishedUnused(UUID planId, UUID exceptMapVersionId) {
        var currentVersions = mapVersionRepository.findByPlan_IdAndStatusAndIdNot(
                planId, MapVersionStatus.PUBLISHED, exceptMapVersionId);
        currentVersions.forEach(version -> version.setStatus(MapVersionStatus.UNUSED));
        mapVersionRepository.saveAll(currentVersions);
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
