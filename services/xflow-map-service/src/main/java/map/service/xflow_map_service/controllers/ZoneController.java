package map.service.xflow_map_service.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.CreateZoneRequest;
import map.service.xflow_map_service.dao.UpdateZoneCapacityRequest;
import map.service.xflow_map_service.dto.ZoneResponse;
import map.service.xflow_map_service.dto.XflowResponse;
import map.service.xflow_map_service.services.ZoneService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/map-version/{mapVersionId}/zone")
@RequiredArgsConstructor
public class ZoneController {

    private final ZoneService zoneService;

    @GetMapping
    public ResponseEntity<XflowResponse<List<ZoneResponse>>> findAll(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId) {
        return ResponseEntity.ok(new XflowResponse<>("zone-list-retrieved", zoneService.findAll(tenantId, mapVersionId)) );
    }

    @GetMapping("/{zoneId}")
    public ResponseEntity<XflowResponse<ZoneResponse>> findById(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID zoneId) {
        return ResponseEntity.ok(new XflowResponse<>("zone-retrieved", zoneService.findById(tenantId, mapVersionId, zoneId)));
    }

    @PostMapping
    public ResponseEntity<XflowResponse<ZoneResponse>> create(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @Valid @RequestBody CreateZoneRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new XflowResponse<>("zone-created", zoneService.create(tenantId, mapVersionId, request)));
    }

    @PutMapping("/{zoneId}")
    public ResponseEntity<XflowResponse<ZoneResponse>> update(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID zoneId,
            @Valid @RequestBody CreateZoneRequest request) {
        return ResponseEntity.ok(new XflowResponse<>("zone-updated", zoneService.update(tenantId, mapVersionId, zoneId, request)));
    }

    @PutMapping("/{id}/capacity")
    public ResponseEntity<XflowResponse<ZoneResponse>> updateCapacity(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateZoneCapacityRequest request
    ) {
        return ResponseEntity.ok(new XflowResponse<>("zone-capacity-updated", zoneService.updateCapacity(tenantId, id, request)));
    }

    @DeleteMapping("/{zoneId}")
    public ResponseEntity<XflowResponse<Void>> delete(
            @RequestHeader("X-Tenant-ID") UUID tenantId,
            @PathVariable UUID mapVersionId,
            @PathVariable UUID zoneId) {
        zoneService.delete(tenantId, mapVersionId, zoneId);
        return ResponseEntity.ok(new XflowResponse<>("zone-deleted", null));
    }
}
