package map.service.xflow_map_service.services;

import map.service.xflow_map_service.dao.CreateZoneRequest;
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
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ZoneServiceTest {

    private final ZoneRepository zoneRepository = mock(ZoneRepository.class);
    private final MapVersionRepository mapVersionRepository = mock(MapVersionRepository.class);
    private final ZoneTypeRepository zoneTypeRepository = mock(ZoneTypeRepository.class);
    private final ZoneMapper zoneMapper = mock(ZoneMapper.class);
    private final ZoneService service = new ZoneService(
            zoneRepository, mapVersionRepository, zoneTypeRepository, zoneMapper);

    @Test
    void createAssociatesTenantDraftAndZoneType() {
        UUID tenantId = UUID.randomUUID();
        UUID mapVersionId = UUID.randomUUID();
        UUID zoneTypeId = UUID.randomUUID();
        MapVersion mapVersion = new MapVersion();
        mapVersion.setId(mapVersionId);
        mapVersion.setTenantId(tenantId);
        mapVersion.setStatus(MapVersionStatus.DRAFT);
        ZoneType zoneType = new ZoneType();
        zoneType.setId(zoneTypeId);
        zoneType.setTenantId(tenantId);
        CreateZoneRequest request = new CreateZoneRequest(zoneTypeId, "Loading", 12, new org.geojson.Polygon());
        Zone zone = new Zone();
        when(mapVersionRepository.findByIdAndTenantId(mapVersionId, tenantId)).thenReturn(Optional.of(mapVersion));
        when(zoneTypeRepository.findById(zoneTypeId)).thenReturn(Optional.of(zoneType));
        when(zoneMapper.toEntity(request)).thenReturn(zone);
        when(zoneRepository.save(zone)).thenReturn(zone);

        service.create(tenantId, mapVersionId, request);

        assertEquals(mapVersion, zone.getMapVersion());
        assertEquals(zoneType, zone.getZoneType());
        verify(zoneRepository).save(zone);
    }

    @Test
    void modifyingPublishedMapVersionIsRejected() {
        UUID tenantId = UUID.randomUUID();
        UUID mapVersionId = UUID.randomUUID();
        MapVersion mapVersion = new MapVersion();
        mapVersion.setStatus(MapVersionStatus.PUBLISHED);
        when(mapVersionRepository.findByIdAndTenantId(mapVersionId, tenantId)).thenReturn(Optional.of(mapVersion));

        assertThrows(MapConflictException.class,
                () -> service.validateDraftMapVersionForTenant(mapVersionId, tenantId));
    }

    @Test
    void zoneTypeFromAnotherTenantIsNotFound() {
        UUID tenantId = UUID.randomUUID();
        ZoneType zoneType = new ZoneType();
        zoneType.setTenantId(UUID.randomUUID());
        when(zoneTypeRepository.findById(any())).thenReturn(Optional.of(zoneType));

        assertThrows(ResourceNotFoundException.class,
                () -> service.validateZoneTypeForTenant(UUID.randomUUID(), tenantId));
    }

    @Test
    void invalidCapacityIsRejected() {
        assertThrows(ResponseStatusException.class, () -> service.validateCapacity(0));
    }

    @Test
    void deleteSoftDeletesZone() {
        UUID tenantId = UUID.randomUUID();
        UUID mapVersionId = UUID.randomUUID();
        UUID zoneId = UUID.randomUUID();
        MapVersion mapVersion = new MapVersion();
        mapVersion.setStatus(MapVersionStatus.DRAFT);
        Zone zone = new Zone();
        zone.setActive(true);
        when(mapVersionRepository.findByIdAndTenantId(mapVersionId, tenantId)).thenReturn(Optional.of(mapVersion));
        when(zoneRepository.findByIdAndMapVersion_IdAndActiveTrue(zoneId, mapVersionId)).thenReturn(Optional.of(zone));
        when(zoneRepository.save(zone)).thenReturn(zone);

        service.delete(tenantId, mapVersionId, zoneId);

        assertFalse(zone.getActive());
        verify(zoneRepository).save(zone);
    }
}
