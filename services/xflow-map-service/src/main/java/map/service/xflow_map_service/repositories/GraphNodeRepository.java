package map.service.xflow_map_service.repositories;

import map.service.xflow_map_service.models.GraphNode;
import org.locationtech.jts.geom.Point;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface GraphNodeRepository extends JpaRepository<GraphNode, UUID> {
    @Query(value = """
        SELECT *
        FROM graph_nodes gn
        WHERE gn.map_version_id = :mapVersionId
          AND gn.active = true
          AND ST_DWithin(
                gn.geom::geography,
                CAST(:point AS geography),
                :maxDistanceMeters
              )
        ORDER BY ST_Distance(gn.geom::geography, CAST(:point AS geography)) ASC
        LIMIT 1
        """, nativeQuery = true)
    Optional<GraphNode> findClosestActiveNodeWithinDistance(
        @Param("mapVersionId") UUID mapVersionId,
        @Param("point") Point point,
        @Param("maxDistanceMeters") double maxDistanceMeters);

    Optional<GraphNode> findByIdAndMapVersion_Id(UUID id, UUID mapVersionId);

    List<GraphNode> findAllByMapVersion_Id(UUID mapVersionId);

    List<GraphNode> findAllByMapVersion_IdAndActiveTrueOrderByNodeIdAsc(UUID mapVersionId);
}
