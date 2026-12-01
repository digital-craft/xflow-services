package map.service.xflow_map_service.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.ZoneTypeRequest;
import map.service.xflow_map_service.dto.ZoneTypeResponse;
import map.service.xflow_map_service.dto.XflowResponse;
import map.service.xflow_map_service.services.ZoneTypeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/zone-type")
@RequiredArgsConstructor
public class ZoneTypeController {

    private final ZoneTypeService zoneTypeService;

    @GetMapping
    public ResponseEntity<XflowResponse<List<ZoneTypeResponse>>> getAll(@RequestHeader("X-Tenant-ID") UUID tenantId) {
        return ResponseEntity.ok(new XflowResponse<>("zone-type-list-retrieved", zoneTypeService.findAll(tenantId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<XflowResponse<ZoneTypeResponse>> getById(@RequestHeader("X-Tenant-ID") UUID tenantId, @PathVariable UUID id) {
        return ResponseEntity.ok(new XflowResponse<>("zone-type-found", zoneTypeService.findById(tenantId, id)));
    }

    @PostMapping
    public ResponseEntity<XflowResponse<ZoneTypeResponse>> create(@RequestHeader("X-Tenant-ID") UUID tenantId, @Valid @RequestBody ZoneTypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new XflowResponse<>("zone-type-created", zoneTypeService.create(tenantId, request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<XflowResponse<ZoneTypeResponse>> update( @RequestHeader("X-Tenant-ID") UUID tenantId, @PathVariable UUID id, @Valid @RequestBody ZoneTypeRequest request ) {
        return ResponseEntity.ok(new XflowResponse<>("zone-type-updated", zoneTypeService.update(tenantId, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<XflowResponse<Void>> delete(@RequestHeader("X-Tenant-ID") UUID tenantId, @PathVariable UUID id) {
        zoneTypeService.delete(tenantId, id);
        return ResponseEntity.ok(new XflowResponse<>("zone-type-deleted", null));
    }
}
