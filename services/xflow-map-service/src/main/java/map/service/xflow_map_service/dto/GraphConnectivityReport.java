package map.service.xflow_map_service.dto;

import java.util.List;
import java.util.UUID;

public record GraphConnectivityReport(
        UUID mapVersionId,
        boolean connected,
        int totalActiveNodes,
        int totalActiveEdges,
        int componentCount,
        IsolatedSubgraphDto mainComponent,
        List<IsolatedSubgraphDto> isolatedSubgraphs
) {
    public record IsolatedSubgraphDto(
            int componentIndex,
            int nodeCount,
            List<Long> nodeIds,
            List<UUID> nodeUuids
    ) {}
}