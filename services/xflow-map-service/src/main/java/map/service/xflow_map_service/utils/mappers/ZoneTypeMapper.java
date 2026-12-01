package map.service.xflow_map_service.utils.mappers;

import map.service.xflow_map_service.dao.ZoneTypeRequest;
import map.service.xflow_map_service.dto.ZoneTypeResponse;
import map.service.xflow_map_service.models.ZoneType;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ZoneTypeMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", ignore = true)
    @Mapping(target = "isSystem", constant = "false")
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    ZoneType toEntity(ZoneTypeRequest request);

    ZoneTypeResponse toResponse(ZoneType entity);

    List<ZoneTypeResponse> toResponseList(List<ZoneType> entities);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", ignore = true)
    @Mapping(target = "isSystem", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(ZoneTypeRequest request, @MappingTarget ZoneType entity);
}