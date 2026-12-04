package map.service.xflow_map_service.controllers;

import jakarta.validation.Valid;
import map.service.xflow_map_service.dao.ObstacleRequest;
import map.service.xflow_map_service.dto.ObstacleResponse;
import map.service.xflow_map_service.dto.XflowResponse;
import map.service.xflow_map_service.services.ObstacleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@RequestMapping("/map-version/{mapVersionId}/obstacle")
@RestController
public class ObstacleController {
    private final ObstacleService obstacleService;
    
    @PostMapping
    public ResponseEntity<XflowResponse<ObstacleResponse>> create(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @Valid @RequestBody ObstacleRequest request) {
        return ResponseEntity.ok(new XflowResponse<>("obstacle-created",obstacleService.createObstacle(tenantId, mapVersionId, request)));
    }

    @GetMapping
    public ResponseEntity<XflowResponse<List<ObstacleResponse>>> findAll(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId) {
        return ResponseEntity.ok(new XflowResponse<>("obstacles-found", obstacleService.getObstaclesByVersion(tenantId, mapVersionId)));
    }

    @GetMapping("/{obstacleId}")
    public ResponseEntity<XflowResponse<ObstacleResponse>> findById(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID obstacleId) {
        return ResponseEntity.ok(new XflowResponse<>("obstacle-found", obstacleService.getObstacleById(tenantId, mapVersionId, obstacleId)));
    }

    @PutMapping("/{obstacleId}")
    public ResponseEntity<XflowResponse<ObstacleResponse>> update(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID obstacleId,
            @Valid @RequestBody ObstacleRequest request) {
        return ResponseEntity.ok(new XflowResponse<>("obstacle-updated", obstacleService.updateObstacle(tenantId, mapVersionId, obstacleId, request)));
    }

    @DeleteMapping("/{obstacleId}")
    public ResponseEntity<XflowResponse<Void>> delete(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID obstacleId) {
        obstacleService.deleteObstacle(tenantId, mapVersionId, obstacleId);
        return ResponseEntity.ok(new XflowResponse<>("obstacle-deleted", null));
    }
}
