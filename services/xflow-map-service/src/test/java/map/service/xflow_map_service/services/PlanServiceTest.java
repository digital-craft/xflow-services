package map.service.xflow_map_service.services;

import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Plan;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.repositories.CalibrationPointRepository;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.repositories.PlanRepository;
import map.service.xflow_map_service.utils.mappers.CalibrationPointMapper;
import map.service.xflow_map_service.utils.mappers.MapVersionMapper;
import map.service.xflow_map_service.utils.mappers.PlanMapper;
import map.service.xflow_map_service.utils.storage.IFileStorage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlanServiceTest {

    private final PlanRepository planRepository = mock(PlanRepository.class);
    private final MapVersionRepository mapVersionRepository = mock(MapVersionRepository.class);
    private final MapVersionService mapVersionService = new MapVersionService(
            mapVersionRepository, planRepository, mock(MapVersionMapper.class));
    private final PlanService service = new PlanService(
            mock(IFileStorage.class),
            mock(PlanMapper.class),
            mock(CalibrationPointMapper.class),
            planRepository,
            mock(CalibrationPointRepository.class),
            mock(AffineCalibrationService.class),
            mapVersionRepository,
            mapVersionService);

    @Test
    void associatingVersionMarksPreviousPublishedVersionUnused() {
        UUID planId = UUID.randomUUID();
        UUID mapVersionId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        Plan plan = Plan.builder().id(planId).tenantId(tenantId).build();
        MapVersion existingPublishedVersion = new MapVersion();
        existingPublishedVersion.setStatus(MapVersionStatus.PUBLISHED);
        MapVersion associatedVersion = new MapVersion();
        associatedVersion.setId(mapVersionId);
        associatedVersion.setStatus(MapVersionStatus.PUBLISHED);

        when(planRepository.findByIdAndTenantIdForUpdate(planId, tenantId)).thenReturn(Optional.of(plan));
        when(mapVersionRepository.findByIdAndTenantId(mapVersionId, tenantId))
                .thenReturn(Optional.of(associatedVersion));
        when(mapVersionRepository.findByPlan_IdAndStatusAndIdNot(
                planId, MapVersionStatus.PUBLISHED, mapVersionId))
                .thenReturn(List.of(existingPublishedVersion));
        when(mapVersionRepository.save(associatedVersion)).thenReturn(associatedVersion);

        service.associateMapVersion(planId, mapVersionId, tenantId);

        assertEquals(MapVersionStatus.UNUSED, existingPublishedVersion.getStatus());
        assertEquals(plan, associatedVersion.getPlan());
        assertEquals(List.of(associatedVersion), plan.getMapVersions());
    }
}
