package map.service.xflow_map_service.repositories;

import map.service.xflow_map_service.models.Zone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ZoneRepository extends JpaRepository<Zone, UUID> {

    List<Zone> findByMapVersion_IdAndActiveTrue(UUID mapVersionId);

    Optional<Zone> findByIdAndMapVersion_IdAndActiveTrue(UUID id, UUID mapVersionId);
}
