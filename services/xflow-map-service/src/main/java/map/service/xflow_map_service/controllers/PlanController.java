package map.service.xflow_map_service.controllers;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;
// import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.AssociateMapVersionRequest;
import map.service.xflow_map_service.dao.CalibratePlanRequest;
import map.service.xflow_map_service.dao.UpdateOpacityRequest;
import map.service.xflow_map_service.dto.CalibrationPointResponse;
import map.service.xflow_map_service.dto.PlanResponse;
import map.service.xflow_map_service.dto.XflowResponse;
import map.service.xflow_map_service.services.PlanService;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@RequestMapping("/plans")
@RestController
public class PlanController {
    
    private final PlanService planService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    // @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<XflowResponse<PlanResponse>> uploadPlan(
        @RequestParam("file") MultipartFile file
    ) {
        PlanResponse response = planService.uploadPlan(file);
        return ResponseEntity.ok(new XflowResponse<>("plan-imported-successfully", response));
    }

    @PutMapping("/{planId}/map-version")
    public ResponseEntity<XflowResponse<PlanResponse>> associateMapVersion(
        @PathVariable("planId") UUID planId,
        @RequestHeader("X-Tenant-ID") UUID tenantId,
        @Valid @RequestBody AssociateMapVersionRequest request
    ) {
        PlanResponse response = planService.associateMapVersion(planId, request.mapVersionId(), tenantId);
        return ResponseEntity.ok(new XflowResponse<>("map-version-associated-with-plan-successfully", response));
    }
    
    @PatchMapping("/{id}/opacity")
    // @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<XflowResponse<PlanResponse>> updateOpacity(
        @PathVariable("id") UUID planId,
        @RequestHeader("X-Tenant-ID") UUID tenantId,
        @Valid @RequestBody UpdateOpacityRequest request
    ) {
        PlanResponse response = planService.updateOpacity(planId, tenantId, request.opacity());
        return ResponseEntity.ok(new XflowResponse<>("plan-opacity-updated-successfully", response));
    }
    
    @PostMapping("/{id}/calibrate")
    // @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<XflowResponse<List<CalibrationPointResponse>>> calibratePlan(
        @PathVariable("id") UUID planId,
        @RequestHeader("X-Tenant-ID") UUID tenantId,
        @Valid @RequestBody CalibratePlanRequest request
    ) {
        List<CalibrationPointResponse> response = planService.calibratePlan(planId, tenantId, request);
        return ResponseEntity.ok(new XflowResponse<>("plan-calibrated-successfully", response));
    }
}
