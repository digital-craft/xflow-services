package map.service.xflow_map_service.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.SuperBuilder;
import map.service.xflow_map_service.models.bases.DateBaseModel;
import org.locationtech.jts.geom.Point;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.util.UUID;

@Entity
@Table(name = "graph_nodes")
@Getter @Setter @SuperBuilder
@NoArgsConstructor @AllArgsConstructor
public class GraphNode extends DateBaseModel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "map_version_id", nullable = false)
    private MapVersion mapVersion;

    @NotNull
    @Column(name = "geom", nullable = false, columnDefinition = "geometry(Point,4326)")
    private Point geom;

    @NotNull
    @Builder.Default
    @Column(name = "active", nullable = false)
    private Boolean active = true;

    @Generated(event = EventType.INSERT)
    @Column(name = "node_id", nullable = false, insertable = false, updatable = false)
    private Long nodeId;
}
