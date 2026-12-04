package map.service.xflow_map_service.controllers;

import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dto.XflowResponse;
import map.service.xflow_map_service.services.GraphNodeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/map-version/{mapVersionId}/graph-node")
@RequiredArgsConstructor
public class GraphNodeController {

    private final GraphNodeService graphNodeService;

    @DeleteMapping("/{nodeId}")
    public ResponseEntity<XflowResponse<Void>> deleteNode(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID nodeId) {
        graphNodeService.deleteNode(tenantId, mapVersionId, nodeId);
        return ResponseEntity.ok(new XflowResponse<>("graph-node-deleted-successfully", null));
    }
}
