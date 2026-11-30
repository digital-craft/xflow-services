package map.service.xflow_map_service.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import map.service.xflow_map_service.dao.CalibratePlanRequest;
import map.service.xflow_map_service.dao.ControlPointRequest;
import map.service.xflow_map_service.dto.CalibrationPointResponse;
import map.service.xflow_map_service.dto.PlanResponse;
import map.service.xflow_map_service.models.Plan;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.CalibrationPoint;
import map.service.xflow_map_service.models.enums.FileType;
import map.service.xflow_map_service.models.enums.CalibrationStatus;
import map.service.xflow_map_service.models.enums.MapVersionStatus;
import map.service.xflow_map_service.repositories.CalibrationPointRepository;
import map.service.xflow_map_service.repositories.PlanRepository;
import map.service.xflow_map_service.repositories.MapVersionRepository;
import map.service.xflow_map_service.utils.exceptions.MapConflictException;
import map.service.xflow_map_service.utils.exceptions.ResourceNotFoundException;
import map.service.xflow_map_service.utils.mappers.CalibrationPointMapper;
import map.service.xflow_map_service.utils.mappers.PlanMapper;
import map.service.xflow_map_service.utils.storage.IFileStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanService {

    private final IFileStorage fileStorageService;
    private final PlanMapper planMapper;
    private final CalibrationPointMapper calibrationPointMapper;
    private final PlanRepository planRepository;
    private final CalibrationPointRepository calibrationPointRepository;
    private final AffineCalibrationService affineCalibrationService;
    private final MapVersionRepository mapVersionRepository;
    private final MapVersionService mapVersionService;

    public PlanResponse uploadPlan(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("The file cannot be empty.");
        }
        String relativePath = "";
        try {
            String contentType = file.getContentType();
            FileType fileType = FileType.fromMimeType(contentType)
            .orElseThrow(() -> new IllegalArgumentException("Unsupported file format. Only PNG, JPG and PDF are accepted."));

            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            relativePath = "plans/" + extension.replace(".", "") + "/" + UUID.randomUUID() + extension;
            String fileUrl = fileStorageService.uploadFile(relativePath, file.getBytes());
            Plan plan = Plan.builder()
                .originalFileName(originalFilename)
                .fileUrl(fileUrl)
                .fileType(fileType.name())
                .fileSize(file.getSize())
                .tenantId(UUID.fromString("00000000-0000-0000-0000-000000000000"))
                .build();
            Plan savedPlan = planRepository.save(plan);
            return planMapper.toResponse(savedPlan);
        } catch (Exception e) {
            if (relativePath != null) {
                try {
                    log.warn("An error occurred during plan processing. Cleaning up uploaded file: {}", relativePath);
                    fileStorageService.deleteFile(relativePath);
                } catch (Exception cleanupException) {
                    log.error("Failed to delete file during rollback: {}", relativePath, cleanupException);
                }
            }
            throw new RuntimeException("Error occurred while reading the uploaded file", e);
        }
    }

    @Transactional
    public PlanResponse updateOpacity(UUID planId, UUID tenantId, int opacity) {
        Plan plan = planRepository.findByIdAndTenantId(planId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + planId));
        plan.setOpacityDefault((short) opacity);
        return planMapper.toResponse(planRepository.save(plan));
    }

    @Transactional
    public List<CalibrationPointResponse> calibratePlan(UUID planId, UUID tenantId, CalibratePlanRequest request) {
        Plan plan = planRepository.findByIdAndTenantId(planId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan d'imposition non trouvé : " + planId));

        calibrationPointRepository.deleteByPlanId(planId);

        var calibrationResult = affineCalibrationService.calculateResiduals(request.controlPoints());

        List<CalibrationPointResponse> pointResponses = new ArrayList<>();

        for (int i = 0; i < request.controlPoints().size(); i++) {
            ControlPointRequest reqPoint = request.controlPoints().get(i);
            Double error = calibrationResult.residualErrors().get(i);

            CalibrationPoint entity = new CalibrationPoint();
            entity.setPlan(plan);
            entity.setPixelX(reqPoint.pixelX());
            entity.setPixelY(reqPoint.pixelY());
            entity.setLatitude(reqPoint.latitude());
            entity.setLongitude(reqPoint.longitude());
            entity.setResidualError(error);

            CalibrationPoint saved = calibrationPointRepository.save(entity);

            pointResponses.add(calibrationPointMapper.toResponse(saved));
        }

        plan.setCalibrationStatus(CalibrationStatus.CALIBRATED);
        planRepository.save(plan);

        return pointResponses;
    }

    @Transactional
    public PlanResponse associateMapVersion(UUID planId, UUID mapVersionId, UUID tenantId) {
        Plan plan = planRepository.findByIdAndTenantIdForUpdate(planId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + planId));
        MapVersion mapVersion = mapVersionRepository.findByIdAndTenantId(mapVersionId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Map version not found: " + mapVersionId));

        if (MapVersionStatus.DRAFT.equals(mapVersion.getStatus())
                && mapVersionRepository.existsByPlan_IdAndStatusAndIdNot(
                        planId, MapVersionStatus.DRAFT, mapVersionId)) {
            throw new MapConflictException("a-draft-map-version-already-exists-for-plan: " + planId);
        }

        mapVersionService.markCurrentPublishedUnused(planId, mapVersionId);

        mapVersion.setPlan(plan);
        mapVersionRepository.save(mapVersion);
        if (plan.getMapVersions().stream().noneMatch(version -> version.getId().equals(mapVersionId))) {
            plan.getMapVersions().add(mapVersion);
        }
        return planMapper.toResponse(plan);
    }
}