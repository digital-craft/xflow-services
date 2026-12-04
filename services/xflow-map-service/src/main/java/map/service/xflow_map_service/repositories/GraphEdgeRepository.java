package map.service.xflow_map_service.repositories;

import map.service.xflow_map_service.models.GraphEdge;
import org.locationtech.jts.geom.LineString;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GraphEdgeRepository extends JpaRepository<GraphEdge, UUID> {

    List<GraphEdge> findAllByMapVersion_IdOrderByEdgeIdAsc(UUID mapVersionId);

    Optional<GraphEdge> findByIdAndMapVersion_Id(UUID id, UUID mapVersionId);

    void deleteBySourceNodeIdOrTargetNodeId(UUID sourceNodeId, UUID targetNodeId);

    @Query(value = """
            SELECT ST_Length(CAST(:lineString AS geography))
            """, nativeQuery = true)
    Double computeGeodesicLengthMeters(@Param("lineString") LineString lineString);

    List<GraphEdge> findAllByMapVersion_IdAndActiveTrueOrderByEdgeIdAsc(UUID mapVersionId);
}
