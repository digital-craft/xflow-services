package map.service.xflow_map_service.repositories;

import map.service.xflow_map_service.models.Obstacle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ObstacleRepository extends JpaRepository<Obstacle, UUID> {
    
    List<Obstacle> findAllByMapVersion_Id(UUID mapVersionId);

    Optional<Obstacle> findByIdAndMapVersion_Id(UUID id, UUID mapVersionId);

    Optional<Obstacle> findByIdAndMapVersion_IdAndActiveFalse(UUID id, UUID mapVersionId);

    void deleteByMapVersion_Id(UUID mapVersionId);

    @Query(value = """
            SELECT ST_X(endpoints.geom) AS longitude,
                   ST_Y(endpoints.geom) AS latitude
            FROM obstacles o
            CROSS JOIN LATERAL (
                VALUES (ST_StartPoint(o.geom)), (ST_EndPoint(o.geom))
            ) AS endpoints(geom)
            WHERE o.map_version_id = :mapVersionId
              AND ST_DWithin(
                    CAST(endpoints.geom AS geography),
                    CAST(ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326) AS geography),
                    :maxDistanceMeters
                  )
              AND ST_Distance(
                    CAST(endpoints.geom AS geography),
                    CAST(ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326) AS geography)
                  ) < :maxDistanceMeters
            ORDER BY ST_Distance(
                CAST(endpoints.geom AS geography),
                CAST(ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326) AS geography)
            ) ASC
            LIMIT 1
            """, nativeQuery = true)
    Optional<ClosestEndpoint> findClosestEndpoint(
            @Param("mapVersionId") UUID mapVersionId,
            @Param("longitude") double longitude,
            @Param("latitude") double latitude,
            @Param("maxDistanceMeters") double maxDistanceMeters
    );

    interface ClosestEndpoint {
        Double getLongitude();

        Double getLatitude();
    }
}
