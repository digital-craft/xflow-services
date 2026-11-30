package map.service.xflow_map_service.services;

import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Plan;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.repositories.PlanRepository;
import map.service.xflow_map_service.utils.mappers.MapVersionMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MapVersionServiceTest {

    private final MapVersionRepository mapVersionRepository = mock(MapVersionRepository.class);
    private final PlanRepository planRepository = mock(PlanRepository.class);
    private final MapVersionMapper mapVersionMapper = mock(MapVersionMapper.class);
    private final MapVersionService service =
            new MapVersionService(mapVersionRepository, planRepository, mapVersionMapper);

    @Test
    void publishMarksPreviousPublishedVersionUnused() {
        UUID tenantId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        UUID draftId = UUID.randomUUID();
        Plan plan = Plan.builder().id(planId).tenantId(tenantId).build();
        MapVersion draft = new MapVersion();
        draft.setId(draftId);
        draft.setPlan(plan);
        draft.setStatus(MapVersionStatus.DRAFT);
        MapVersion current = new MapVersion();
        current.setStatus(MapVersionStatus.PUBLISHED);

        when(mapVersionRepository.findByIdAndTenantId(draftId, tenantId)).thenReturn(Optional.of(draft));
        when(planRepository.findByIdAndTenantIdForUpdate(planId, tenantId)).thenReturn(Optional.of(plan));
        when(mapVersionRepository.findByPlan_IdAndStatusAndIdNot(
                planId, MapVersionStatus.PUBLISHED, draftId)).thenReturn(List.of(current));
        when(mapVersionRepository.save(draft)).thenReturn(draft);

        service.publish(draftId, tenantId, null);

        assertEquals(MapVersionStatus.UNUSED, current.getStatus());
        assertEquals(MapVersionStatus.PUBLISHED, draft.getStatus());
        assertNotNull(draft.getPublishedAt());
        verify(mapVersionRepository).saveAll(List.of(current));
    }
}
