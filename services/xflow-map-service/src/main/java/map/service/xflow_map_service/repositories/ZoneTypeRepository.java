package map.service.xflow_map_service.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import map.service.xflow_map_service.models.ZoneType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ZoneTypeRepository extends JpaRepository<ZoneType, UUID> {
    @Query("""
        SELECT zt FROM ZoneType zt
        WHERE zt.tenantId = :tenantId OR zt.isSystem = true
        ORDER BY zt.isSystem DESC, zt.label ASC
        """)
    List<ZoneType> findAllAvailableForTenant(@Param("tenantId") UUID tenantId);

    Optional<ZoneType> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndCodeIgnoreCase(UUID tenantId, String code);

    boolean existsByTenantIdAndCodeIgnoreCaseAndIdNot(UUID tenantId, String code, UUID id);
}
