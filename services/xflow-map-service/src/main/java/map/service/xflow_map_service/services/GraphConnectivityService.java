package map.service.xflow_map_service.services;

import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dto.GraphConnectivityReport;
import map.service.xflow_map_service.dto.GraphConnectivityReport.IsolatedSubgraphDto;
import map.service.xflow_map_service.models.GraphEdge;
import map.service.xflow_map_service.models.GraphNode;
import map.service.xflow_map_service.repositories.GraphEdgeRepository;
import map.service.xflow_map_service.repositories.GraphNodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class GraphConnectivityService {

    private final GraphNodeRepository graphNodeRepository;
    private final GraphEdgeRepository graphEdgeRepository;
    private final MapVersionService mapversionService;

    @Transactional(readOnly = true)
    public GraphConnectivityReport analyzeConnectivity(UUID tenantId, UUID mapVersionId) {
        mapversionService.validateMapVersionForTenant(mapVersionId, tenantId);

        List<GraphNode> activeNodes = graphNodeRepository
                .findAllByMapVersion_IdAndActiveTrueOrderByNodeIdAsc(mapVersionId);
        List<GraphEdge> activeEdges = graphEdgeRepository
                .findAllByMapVersion_IdAndActiveTrueOrderByEdgeIdAsc(mapVersionId);

        Map<Long, GraphNode> nodeByNodeId = new LinkedHashMap<>();
        Map<Long, List<Long>> adjacency = new HashMap<>();

        for (GraphNode node : activeNodes) {
            if (node.getNodeId() != null) {
                nodeByNodeId.put(node.getNodeId(), node);
                adjacency.put(node.getNodeId(), new ArrayList<>());
            }
        }

        int validActiveEdgesCount = 0;
        for (GraphEdge edge : activeEdges) {
            Long source = edge.getSource();
            Long target = edge.getTarget();

            if (source != null
                    && target != null
                    && !source.equals(target)
                    && nodeByNodeId.containsKey(source)
                    && nodeByNodeId.containsKey(target)) {
                adjacency.get(source).add(target);
                adjacency.get(target).add(source);
                validActiveEdgesCount++;
            }
        }

        Set<Long> visited = new HashSet<>();
        List<List<Long>> rawComponents = new ArrayList<>();

        for (Long startNodeId : nodeByNodeId.keySet()) {
            if (!visited.contains(startNodeId)) {
                List<Long> component = bfs(startNodeId, adjacency, visited);
                Collections.sort(component);
                rawComponents.add(component);
            }
        }

        if (rawComponents.isEmpty()) {
            return new GraphConnectivityReport(
                    mapVersionId,
                    true,
                    0,
                    0,
                    0,
                    null,
                    List.of()
            );
        }

        // Trie les composantes par taille décroissante pour identifier le réseau principal
        rawComponents.sort((a, b) -> Integer.compare(b.size(), a.size()));

        List<IsolatedSubgraphDto> allComponents = new ArrayList<>();
        for (int i = 0; i < rawComponents.size(); i++) {
            List<Long> compNodeIds = rawComponents.get(i);
            List<UUID> compUuids = compNodeIds.stream()
                    .map(id -> nodeByNodeId.get(id).getId())
                    .toList();

            allComponents.add(new IsolatedSubgraphDto(
                    i + 1,
                    compNodeIds.size(),
                    compNodeIds,
                    compUuids
            ));
        }

        IsolatedSubgraphDto mainComponent = allComponents.get(0);
        List<IsolatedSubgraphDto> isolatedSubgraphs = allComponents.size() > 1
                ? allComponents.subList(1, allComponents.size())
                : List.of();

        boolean isConnected = isolatedSubgraphs.isEmpty();

        return new GraphConnectivityReport(
                mapVersionId,
                isConnected,
                nodeByNodeId.size(),
                validActiveEdgesCount,
                allComponents.size(),
                mainComponent,
                isolatedSubgraphs
        );
    }

    @Transactional(readOnly = true)
    public void assertGraphConnectedForPublication(UUID tenantId, UUID mapVersionId) {
        GraphConnectivityReport report = analyzeConnectivity(tenantId, mapVersionId);
        if (!report.connected()) {
            throw new IllegalStateException(
                    "Publication bloquée : la version " + mapVersionId + " contient "
                            + report.isolatedSubgraphs().size() + " sous-graphe(s) isolé(s) sur "
                            + report.totalActiveNodes() + " nœud(s) actif(s)."
            );
        }
    }

    private List<Long> bfs(Long startNodeId, Map<Long, List<Long>> adjacency, Set<Long> visited) {
        List<Long> component = new ArrayList<>();
        Queue<Long> queue = new ArrayDeque<>();

        visited.add(startNodeId);
        queue.add(startNodeId);

        while (!queue.isEmpty()) {
            Long current = queue.poll();
            component.add(current);

            for (Long neighbor : adjacency.getOrDefault(current, List.of())) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    queue.add(neighbor);
                }
            }
        }
        return component;
    }
}