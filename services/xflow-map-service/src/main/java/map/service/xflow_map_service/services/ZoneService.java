package map.service.xflow_map_service.services;

import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.CreateZoneRequest;
import map.service.xflow_map_service.dao.UpdateZoneCapacityRequest;
import map.service.xflow_map_service.dto.ZoneResponse;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Zone;
import map.service.xflow_map_service.models.ZoneType;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.repositories.ZoneRepository;
import map.service.xflow_map_service.repositories.ZoneTypeRepository;
import map.service.xflow_map_service.utils.exceptions.MapConflictException;
import map.service.xflow_map_service.utils.exceptions.ResourceNotFoundException;
import map.service.xflow_map_service.utils.mappers.ZoneMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ZoneService {

    private final ZoneRepository zoneRepository;
    private final MapVersionRepository mapVersionRepository;
    private final ZoneTypeRepository zoneTypeRepository;
    private final ZoneMapper zoneMapper;

    @Transactional(readOnly = true)
    public List<ZoneResponse> findAll(UUID tenantId, UUID mapVersionId) {
        validateMapVersionForTenant(mapVersionId, tenantId);
        return zoneMapper.toResponseList(zoneRepository.findByMapVersion_IdAndActiveTrue(mapVersionId));
    }

    @Transactional(readOnly = true)
    public ZoneResponse findById(UUID tenantId, UUID mapVersionId, UUID zoneId) {
        validateMapVersionForTenant(mapVersionId, tenantId);
        Zone zone = findActiveZone(mapVersionId, zoneId);
        return zoneMapper.toResponse(zone);
    }

    @Transactional
    public ZoneResponse create(UUID tenantId, UUID mapVersionId, CreateZoneRequest request) {
        MapVersion mapVersion = validateDraftMapVersionForTenant(mapVersionId, tenantId);
        validateCapacity(request.capacityMax());
        ZoneType zoneType = validateZoneTypeForTenant(request.zoneType(), tenantId);
        validateGeometry(request);

        Zone zone = zoneMapper.toEntity(request);
        zone.setMapVersion(mapVersion);
        zone.setZoneType(zoneType);

        return zoneMapper.toResponse(zoneRepository.save(zone));
    }

    @Transactional
    public ZoneResponse update(UUID tenantId, UUID mapVersionId, UUID zoneId, CreateZoneRequest request) {
        MapVersion mapVersion = validateDraftMapVersionForTenant(mapVersionId, tenantId);
        validateCapacity(request.capacityMax());
        ZoneType zoneType = validateZoneTypeForTenant(request.zoneType(), tenantId);
        validateGeometry(request);

        Zone zone = findActiveZone(mapVersionId, zoneId);
        zoneMapper.updateEntityFromRequest(request, zone);
        zone.setMapVersion(mapVersion);
        zone.setZoneType(zoneType);

        return zoneMapper.toResponse(zoneRepository.save(zone));
    }

    @Transactional
    public ZoneResponse updateCapacity(UUID tenantId, UUID zoneId, UpdateZoneCapacityRequest request) {
        if (request == null || request.capacityMax() == null || request.capacityMax() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Zone capacity must be greater than zero."
            );
        }

        Zone zone = zoneRepository.findById(zoneId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Zone not found"));

        UUID zoneTenantId = zone.getMapVersion().getTenantId();
        if (!tenantId.equals(zoneTenantId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this zone");
        }

        zone.setCapacityMax(request.capacityMax());
        Zone saved = zoneRepository.save(zone);
        return zoneMapper.toResponse(saved);
    }

    @Transactional
    public void delete(UUID tenantId, UUID mapVersionId, UUID zoneId) {
        validateDraftMapVersionForTenant(mapVersionId, tenantId);
        Zone zone = findActiveZone(mapVersionId, zoneId);
        zone.setActive(false);
        zoneRepository.save(zone);
    }

    public void validateCapacity(Integer capacityMax) {
        if (capacityMax == null || capacityMax < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone capacity must be greater than zero.");
        }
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

    public ZoneType validateZoneTypeForTenant(UUID zoneTypeId, UUID tenantId) {
        ZoneType zoneType = zoneTypeRepository.findById(zoneTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("zone-type-not-found: " + zoneTypeId));
        if (!tenantId.equals(zoneType.getTenantId()) && !Boolean.TRUE.equals(zoneType.getIsSystem())) {
            throw new ResourceNotFoundException("zone-type-not-found: " + zoneTypeId);
        }
        return zoneType;
    }

    private Zone findActiveZone(UUID mapVersionId, UUID zoneId) {
        return zoneRepository.findByIdAndMapVersion_IdAndActiveTrue(zoneId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("zone-not-found: " + zoneId));
    }

    private void validateGeometry(CreateZoneRequest request) {
        if (!(request.geometry() instanceof org.geojson.Polygon)
                && !(request.geometry() instanceof org.geojson.MultiPolygon)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone geometry must be a Polygon or MultiPolygon.");
        }
    }
}
