package map.service.xflow_map_service.services;

import lombok.RequiredArgsConstructor;
import map.service.xflow_map_service.dao.ZoneTypeRequest;
import map.service.xflow_map_service.dto.ZoneTypeResponse;
import map.service.xflow_map_service.utils.mappers.ZoneTypeMapper;
import map.service.xflow_map_service.models.ZoneType;
import map.service.xflow_map_service.repositories.ZoneTypeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ZoneTypeService {
    
    private final ZoneTypeRepository zoneTypeRepository;
    private final ZoneTypeMapper zoneTypeMapper;

    @Transactional(readOnly = true)
    public List<ZoneTypeResponse> findAll(UUID tenantId) {
        return zoneTypeMapper.toResponseList(
                zoneTypeRepository.findAllAvailableForTenant(tenantId)
        );
    }

    @Transactional(readOnly = true)
    public ZoneTypeResponse findById(UUID tenantId, UUID id) {
        ZoneType zoneType = zoneTypeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ZoneType introuvable"));

        boolean accessible = tenantId.equals(zoneType.getTenantId()) || Boolean.TRUE.equals(zoneType.getIsSystem());
        if (!accessible) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ZoneType introuvable");
        }
        return zoneTypeMapper.toResponse(zoneType);
    }

    @Transactional
    public ZoneTypeResponse create(UUID tenantId, ZoneTypeRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (zoneTypeRepository.existsByTenantIdAndCodeIgnoreCase(tenantId, normalizedCode)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un type de zone avec ce code existe déjà pour ce tenant");
        }

        ZoneType entity = zoneTypeMapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setCode(normalizedCode);
        entity.setIsSystem(false);

        ZoneType saved = zoneTypeRepository.save(entity);
        return zoneTypeMapper.toResponse(saved);
    }

    @Transactional
    public ZoneTypeResponse update(UUID tenantId, UUID id, ZoneTypeRequest request) {
        ZoneType existing = zoneTypeRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ZoneType introuvable pour ce tenant"));

        if (Boolean.TRUE.equals(existing.getIsSystem())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Les types de zone système ne peuvent pas être modifiés");
        }

        String normalizedCode = request.code().trim().toUpperCase();
        if (zoneTypeRepository.existsByTenantIdAndCodeIgnoreCaseAndIdNot(tenantId, normalizedCode, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un autre type de zone utilise déjà ce code pour ce tenant");
        }

        zoneTypeMapper.updateEntityFromRequest(request, existing);
        existing.setCode(normalizedCode);

        ZoneType saved = zoneTypeRepository.save(existing);
        return zoneTypeMapper.toResponse(saved);
    }

    @Transactional
    public void delete(UUID tenantId, UUID id) {
        ZoneType existing = zoneTypeRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ZoneType introuvable pour ce tenant"));

        if (Boolean.TRUE.equals(existing.getIsSystem())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Les types de zone système ne peuvent pas être supprimés");
        }

        zoneTypeRepository.delete(existing);
    }
}
