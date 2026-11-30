package map.service.xflow_map_service.controllers;

import jakarta.validation.Valid;
import map.service.xflow_map_service.dao.CreateObstacleRequest;
import map.service.xflow_map_service.dao.UpdateObstacleRequest;
import map.service.xflow_map_service.dto.ObstacleResponse;
import map.service.xflow_map_service.services.ObstacleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@RequestMapping("/map-version/{mapVersionId}/obstacles")
@RestController
public class ObstacleController {
    private final ObstacleService obstacleService;
    
    @PostMapping
    public ResponseEntity<ObstacleResponse> createObstacle(
            @PathVariable("mapVersionId") UUID mapVersionId,
            @Valid @RequestBody CreateObstacleRequest request) {
        return ResponseEntity.ok(obstacleService.createObstacle(mapVersionId, request));
    }

    @GetMapping
    public ResponseEntity<List<ObstacleResponse>> getObstaclesByVersion(
            @PathVariable("mapVersionId") UUID mapVersionId) {
        return ResponseEntity.ok(obstacleService.getObstaclesByVersion(mapVersionId));
    }

    @PutMapping("/{obstacleId}")
    public ResponseEntity<ObstacleResponse> updateObstacle(
            @PathVariable("mapVersionId") UUID mapVersionId,
            @PathVariable("obstacleId") UUID obstacleId,
            @Valid @RequestBody UpdateObstacleRequest request) {
        return ResponseEntity.ok(obstacleService.updateObstacle(mapVersionId, obstacleId, request));
    }

    @DeleteMapping("/{obstacleId}")
    public ResponseEntity<Void> deleteObstacle(
            @PathVariable("mapVersionId") UUID mapVersionId,
            @PathVariable("obstacleId") UUID obstacleId) {
        obstacleService.deleteObstacle(mapVersionId, obstacleId);
        return ResponseEntity.noContent().build();
    }
}
