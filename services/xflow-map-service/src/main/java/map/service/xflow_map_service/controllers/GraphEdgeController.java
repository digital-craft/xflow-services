package map.service.xflow_map_service.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.GraphEdgeRequest;
import map.service.xflow_map_service.dto.GraphEdgeResponse;
import map.service.xflow_map_service.dto.XflowResponse;
import map.service.xflow_map_service.services.GraphEdgeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/map-version/{mapVersionId}/graph-edge")
@RequiredArgsConstructor
public class GraphEdgeController {

    private final GraphEdgeService graphEdgeService;

    @PostMapping
    public ResponseEntity<XflowResponse<GraphEdgeResponse>> createEdge(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @Valid @RequestBody GraphEdgeRequest request
    ) {
        GraphEdgeResponse response = graphEdgeService.createEdge(tenantId, mapVersionId, request);
        return ResponseEntity.ok(new XflowResponse<>("graph-edge-created-successfully", response));
    }

    @GetMapping
    public ResponseEntity<XflowResponse<List<GraphEdgeResponse>>> listEdges(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId
    ) {
        List<GraphEdgeResponse> edges = graphEdgeService.listEdges(tenantId, mapVersionId);
        return ResponseEntity.ok(new XflowResponse<>("graph-edges-listed-successfully", edges));
    }

    @GetMapping("/{edgeId}")
    public ResponseEntity<XflowResponse<GraphEdgeResponse>> getEdge(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID edgeId
    ) {
        GraphEdgeResponse edge = graphEdgeService.getEdge(tenantId, mapVersionId, edgeId);
        return ResponseEntity.ok(new XflowResponse<>("graph-edge-retrieved-successfully", edge));
    }

    @PutMapping("/{edgeId}")
    public ResponseEntity<XflowResponse<GraphEdgeResponse>> updateEdge(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID edgeId,
            @Valid @RequestBody GraphEdgeRequest request
    ) {
        GraphEdgeResponse updated = graphEdgeService.updateEdge(tenantId, mapVersionId, edgeId, request);
        return ResponseEntity.ok(new XflowResponse<>("graph-edge-updated-successfully", updated));
    }

    @DeleteMapping("/{edgeId}")
    public ResponseEntity<XflowResponse<Void>> deleteEdge(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID edgeId
    ) {
        graphEdgeService.deleteEdge(tenantId, mapVersionId, edgeId);
        return ResponseEntity.ok(new XflowResponse<>("graph-edge-deleted-successfully", null));
    }
}
