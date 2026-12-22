package map.service.xflow_map_service.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import java.util.List;
import java.util.Optional;

import java.util.UUID;

public interface MapVersionRepository extends JpaRepository<MapVersion, UUID> {
    Optional<MapVersion> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<MapVersion> findFirstByPlan_IdAndTenantIdOrderBySequenceNumberDesc(UUID planId, UUID tenantId);

    boolean existsByPlan_IdAndStatus(UUID planId, MapVersionStatus status);

    boolean existsByPlan_IdAndStatusAndIdNot(UUID planId, MapVersionStatus status, UUID id);

    List<MapVersion> findByPlan_IdAndStatusAndIdNot(UUID planId, MapVersionStatus status, UUID id);

    List<MapVersion> findAllByPlan_IdAndTenantIdOrderBySequenceNumberDesc(UUID planId, UUID tenantId);

    Page<MapVersion> findByTenantId(UUID tenantId, Pageable pageable);

    @Query("SELECT COALESCE(MAX(m.sequenceNumber), 0) FROM MapVersion m WHERE m.tenantId = :tenantId")
    Integer findMaxSequenceNumberByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT COALESCE(MAX(m.sequenceNumber), 0) FROM MapVersion m WHERE m.plan.id = :planId")
    Integer findMaxSequenceNumberByPlanId(@Param("planId") UUID planId);

    Optional<MapVersion> findFirstByPlan_IdAndPlan_TenantIdAndStatusOrderBySequenceNumberDesc(
        UUID mapId,
        UUID tenantId,
        MapVersionStatus status
    );
}
