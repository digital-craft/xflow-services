package map.service.xflow_map_service.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.MapVersionDAO.CreateMapVersionRequest;
import map.service.xflow_map_service.dao.MapVersionDAO.PublishMapVersionRequest;
import map.service.xflow_map_service.dao.MapVersionDAO.UpdateMapVersionRequest;
import map.service.xflow_map_service.dto.MapVersionResponse;
import map.service.xflow_map_service.dto.XflowResponse;
import map.service.xflow_map_service.services.MapVersionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class MapVersionController {

    private final MapVersionService mapVersionService;

    @GetMapping("/map-versions")
    public ResponseEntity<XflowResponse<Page<MapVersionResponse>>> getAllByTenant(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            Pageable pageable) {
        Page<MapVersionResponse> response = mapVersionService.getAllByTenant(tenantId, pageable);
        return ResponseEntity.ok(new XflowResponse<>("map-version-list-retrieved-successfully", response));
    }

    @GetMapping("/plans/{planId}/map-versions")
    public ResponseEntity<XflowResponse<List<MapVersionResponse>>> getAllByPlan(
            @PathVariable UUID planId,
            @RequestHeader("X-Tenant-ID") UUID tenantId) {
        List<MapVersionResponse> response = mapVersionService.getAllByPlan(planId, tenantId);
        return ResponseEntity.ok(new XflowResponse<>("map-version-list-retrieved-successfully", response));
    }

    @PostMapping("/plans/{planId}/map-version")
    public ResponseEntity<XflowResponse<MapVersionResponse>> createDraft(
            @PathVariable UUID planId,
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @Valid @RequestBody CreateMapVersionRequest request) {
        MapVersionResponse response = mapVersionService.createDraft(planId, tenantId, request);
        return ResponseEntity.ok(new XflowResponse<>("map-version-draft-created-successfully", response));
    }
    
    @GetMapping("/plans/{planId}/map-version/current")
    public ResponseEntity<XflowResponse<MapVersionResponse>> getCurrentVersion(
            @PathVariable UUID planId,
            @RequestHeader("X-Tenant-ID") UUID tenantId) {
        MapVersionResponse response = mapVersionService.getCurrentMapVersion(tenantId, planId);
        return ResponseEntity.ok(new XflowResponse<>("current-map-version-retrieved-successfully", response));
    }

    @GetMapping("/map-version/{mapVersionId}")
    public ResponseEntity<XflowResponse<MapVersionResponse>> getById(
            @PathVariable UUID mapVersionId,
            @RequestHeader("X-Tenant-ID") UUID tenantId) {
        MapVersionResponse response = mapVersionService.getById(mapVersionId, tenantId);
        return ResponseEntity.ok(new XflowResponse<>("map-version-retrieved-successfully", response));
    }

    @PutMapping("/map-version/{mapVersionId}")
    public ResponseEntity<XflowResponse<MapVersionResponse>> update(
            @PathVariable UUID mapVersionId,
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @Valid @RequestBody UpdateMapVersionRequest request) {
        MapVersionResponse response = mapVersionService.update(mapVersionId, tenantId, request);
        return ResponseEntity.ok(new XflowResponse<>("map-version-updated-successfully", response));
    }

    @PutMapping("/map-version/{mapVersionId}/publish")
    public ResponseEntity<XflowResponse<MapVersionResponse>> publish(
            @PathVariable UUID mapVersionId,
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @RequestBody(required = false) PublishMapVersionRequest request) {
        MapVersionResponse response = mapVersionService.publish(mapVersionId, tenantId, request);
        return ResponseEntity.ok(new XflowResponse<>("map-version-published-successfully", response));
    }

    @DeleteMapping("/map-version/{mapVersionId}")
    public ResponseEntity<XflowResponse<Void>> delete(
            @PathVariable UUID mapVersionId,
            @RequestHeader("X-Tenant-ID") UUID tenantId) {
        mapVersionService.delete(mapVersionId, tenantId);
        return ResponseEntity.ok(new XflowResponse<>("map-version-deleted-successfully", null));
    }
}
