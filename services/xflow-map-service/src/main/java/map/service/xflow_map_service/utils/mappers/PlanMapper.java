package map.service.xflow_map_service.utils.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.Mapping;

import map.service.xflow_map_service.dto.PlanResponse;
import map.service.xflow_map_service.models.MapVersion;
import map.service.xflow_map_service.models.Plan;

import java.util.UUID;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING) 
public interface PlanMapper {

    @Mapping(target = "mapVersionIds", source = "mapVersions")
    PlanResponse toResponse(Plan plan);

    default UUID map(MapVersion mapVersion) {
        return mapVersion == null ? null : mapVersion.getId();
    }
}
