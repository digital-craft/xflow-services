package map.service.xflow_map_service.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;
import lombok.experimental.SuperBuilder;
import map.service.xflow_map_service.models.bases.DateBaseModel;
import org.locationtech.jts.geom.LineString;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.util.UUID;

@Entity
@Table(name = "graph_edges")
@Getter @Setter @SuperBuilder
@NoArgsConstructor @AllArgsConstructor
public class GraphEdge extends DateBaseModel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "map_version_id", nullable = false)
    private MapVersion mapVersion;

    @Column(name = "source_node_id")
    private UUID sourceNodeId;

    @Column(name = "target_node_id")
    private UUID targetNodeId;

    @NotNull
    @Column(name = "geom", nullable = false)
    private LineString geom;

    @NotNull
    @Positive
    @Column(name = "weight_base", nullable = false)
    private Double weightBase;

    @NotNull
    @Builder.Default
    @Column(name = "active", nullable = false)
    private Boolean active = true;

    @Generated(event = EventType.INSERT)
    @Column(name = "edge_id", nullable = false, insertable = false, updatable = false)
    private Long edgeId;

    @NotNull
    @Column(name = "source", nullable = false)
    private Long source;

    @NotNull
    @Column(name = "target", nullable = false)
    private Long target;
}