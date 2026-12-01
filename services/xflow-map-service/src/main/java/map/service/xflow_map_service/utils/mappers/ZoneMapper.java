package map.service.xflow_map_service.utils.mappers;

import map.service.xflow_map_service.dao.CreateZoneRequest;
import map.service.xflow_map_service.dto.ZoneResponse;
import map.service.xflow_map_service.models.Zone;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(
    componentModel = MappingConstants.ComponentModel.SPRING,
    uses = GeoJsonGeometryMapper.class
)
public interface ZoneMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "mapVersion", ignore = true)
    @Mapping(target = "zoneType", ignore = true)
    @Mapping(target = "geom", source = "geometry")
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Zone toEntity(CreateZoneRequest request);

    @Mapping(target = "mapVersion", source = "mapVersion.id")
    @Mapping(target = "zoneType", source = "zoneType.id")
    ZoneResponse toResponse(Zone zone);

    List<ZoneResponse> toResponseList(List<Zone> zones);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "mapVersion", ignore = true)
    @Mapping(target = "zoneType", ignore = true)
    @Mapping(target = "geom", source = "geometry")
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(CreateZoneRequest request, @MappingTarget Zone zone);
}
