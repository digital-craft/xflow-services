package map.service.xflow_map_service.services;

import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.models.GraphNode;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.repositories.GraphEdgeRepository;
import map.service.xflow_map_service.repositories.GraphNodeRepository;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.utils.exceptions.MapConflictException;
import map.service.xflow_map_service.utils.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GraphNodeService {

    private final GraphNodeRepository graphNodeRepository;
    private final GraphEdgeRepository graphEdgeRepository;
    private final MapVersionRepository mapVersionRepository;

    @Transactional
    public void deleteNode(UUID tenantId, UUID mapVersionId, UUID nodeId) {
        MapVersion mapVersion = mapVersionRepository.findByIdAndTenantId(mapVersionId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("map-version-not-found: " + mapVersionId));
        if (!MapVersionStatus.DRAFT.equals(mapVersion.getStatus())) {
            throw new MapConflictException("graph-nodes-can-only-be-deleted-on-draft-map-versions: " + mapVersionId);
        }

        GraphNode node = graphNodeRepository.findByIdAndMapVersion_Id(nodeId, mapVersionId)
                .orElseThrow(() -> new ResourceNotFoundException("graph-node-not-found: " + nodeId));

        graphEdgeRepository.deleteBySourceNodeIdOrTargetNodeId(nodeId, nodeId);
        graphNodeRepository.delete(node);
    }
}
