package map.service.xflow_map_service.services;

import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.ZoneRequest;
import map.service.xflow_map_service.dto.ZoneResponse;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Zone;
import map.service.xflow_map_service.models.ZoneType;
import map.service.xflow_map_service.repositories.ZoneRepository;
import map.service.xflow_map_service.repositories.ZoneTypeRepository;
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

    private final MapVersionService mapVersionService;
    private final ZoneRepository zoneRepository;
    private final ZoneTypeRepository zoneTypeRepository;
    private final ZoneMapper zoneMapper;

    @Transactional(readOnly = true)
    public List<ZoneResponse> findAll(UUID tenantId, UUID mapVersionId) {
        mapVersionService.validateMapVersionForTenant(mapVersionId, tenantId);
        return zoneMapper.toResponseList(zoneRepository.findByMapVersion_Id(mapVersionId));
    }

    @Transactional(readOnly = true)
    public ZoneResponse findById(UUID tenantId, UUID mapVersionId, UUID zoneId) {
        mapVersionService.validateMapVersionForTenant(mapVersionId, tenantId);
        Zone zone = zoneRepository.findByIdAndMapVersion_Id(zoneId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("zone-not-found: " + zoneId));
        return zoneMapper.toResponse(zone);
    }

    @Transactional
    public ZoneResponse create(UUID tenantId, UUID mapVersionId, ZoneRequest request) {
        MapVersion mapVersion = mapVersionService.validateDraftMapVersionForTenant(mapVersionId, tenantId);
        validateZoneDetails(request);
        validateCapacity(request.capacityMax());
        ZoneType zoneType = validateZoneTypeForTenant(request.zoneType(), tenantId);

        Zone zone = zoneMapper.toEntity(request);
        zone.setMapVersion(mapVersion);
        zone.setZoneType(zoneType);

        return zoneMapper.toResponse(zoneRepository.save(zone));
    }

    @Transactional
    public ZoneResponse update(UUID tenantId, UUID mapVersionId, UUID zoneId, ZoneRequest request) {
        MapVersion mapVersion = mapVersionService.validateDraftMapVersionForTenant(mapVersionId, tenantId);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone request is required.");
        }

        if (request.capacityMax() != null) {
            validateCapacity(request.capacityMax());
        }
        if (request.name() != null && request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone name cannot be blank.");
        }
        if (request.geometry() != null) {
            validateZoneGeometry(request.geometry());
        }
        ZoneType zoneType = request.zoneType() == null
                ? null
                : validateZoneTypeForTenant(request.zoneType(), tenantId);

        Zone zone = zoneRepository.findByIdAndMapVersion_Id(zoneId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("zone-not-found: " + zoneId));
        zoneMapper.updateEntityFromRequest(request, zone);
        zone.setMapVersion(mapVersion);
        if (zoneType != null) {
            zone.setZoneType(zoneType);
        }

        return zoneMapper.toResponse(zoneRepository.save(zone));
    }

    @Transactional
    public void delete(UUID tenantId, UUID mapVersionId, UUID zoneId) {
        Zone zone = zoneRepository.findByIdAndMapVersion_Id(zoneId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("zone-not-found: " + zoneId));
        zoneRepository.delete(zone);
    }

    public void validateCapacity(Integer capacityMax) {
        if (capacityMax == null || capacityMax < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone capacity must be greater than zero.");
        }
    }

    public ZoneType validateZoneTypeForTenant(UUID zoneTypeId, UUID tenantId) {
        ZoneType zoneType = zoneTypeRepository.findById(zoneTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("zone-type-not-found: " + zoneTypeId));
        if (!tenantId.equals(zoneType.getTenantId()) && !Boolean.TRUE.equals(zoneType.getIsSystem())) {
            throw new ResourceNotFoundException("zone-type-not-found: " + zoneTypeId);
        }
        return zoneType;
    }

    private void validateZoneDetails(ZoneRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone request is required.");
        }
        if (request.zoneType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone type is required.");
        }
        if (request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone name is required.");
        }
        validateZoneGeometry(request.geometry());
    }

    private void validateZoneGeometry(org.geojson.GeoJsonObject geometry) {
        if (!(geometry instanceof org.geojson.Polygon)
                && !(geometry instanceof org.geojson.MultiPolygon)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zone geometry must be a Polygon or MultiPolygon.");
        }
    }
}
