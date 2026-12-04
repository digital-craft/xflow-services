package map.service.xflow_map_service.utils.mappers;

import map.service.xflow_map_service.dao.GraphEdgeRequest;
import map.service.xflow_map_service.dto.GraphEdgeResponse;
import map.service.xflow_map_service.models.GraphEdge;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class GraphEdgeMapper {

    @Value("${spatial.srid:4326}")
    private int SRID;
    
    private final GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), SRID);

    public LineString toLineString(GraphEdgeRequest request) {
        if (!"Feature".equalsIgnoreCase(request.type())) {
            throw new IllegalArgumentException("The request type must be 'Feature'");
        }

        GraphEdgeRequest.LineStringGeometryDto geomDto = request.geometry();
        if (!"LineString".equalsIgnoreCase(geomDto.type())) {
            throw new IllegalArgumentException("The geometry type must be 'LineString'");
        }

        List<List<Double>> coords = geomDto.coordinates();
        if (coords == null || coords.size() < 2) {
            throw new IllegalArgumentException("A LineString must contain at least 2 coordinates [lon, lat]");
        }

        Coordinate[] jtsCoords = coords.stream()
                .map(this::toCoordinate)
                .toArray(Coordinate[]::new);

        LineString lineString = geometryFactory.createLineString(jtsCoords);
        lineString.setSRID(SRID);

        if (lineString.isEmpty() || lineString.getLength() == 0.0) {
            throw new IllegalArgumentException("The LineString geometry cannot be empty or degenerate");
        }

        return lineString;
    }

    public List<List<Double>> toCoordinatesList(LineString lineString) {
        if (lineString == null) {
            return List.of();
        }
        return Arrays.stream(lineString.getCoordinates())
                .map(c -> List.of(c.x, c.y))
                .toList();
    }

    public GraphEdgeResponse toResponse(GraphEdge edge) {
        return new GraphEdgeResponse(
                edge.getId(),
                edge.getMapVersion().getId(),
                edge.getEdgeId(),
                edge.getSourceNodeId(),
                edge.getTargetNodeId(),
                edge.getSource(),
                edge.getTarget(),
                edge.getWeightBase(),
                edge.getActive(),
                toCoordinatesList(edge.getGeom()),
                edge.getCreatedAt(),
                edge.getUpdatedAt()
        );
    }

    private Coordinate toCoordinate(List<Double> pair) {
        if (pair == null || pair.size() < 2 || pair.get(0) == null || pair.get(1) == null) {
            throw new IllegalArgumentException("Each coordinate must contain [longitude, latitude]");
        }
        double lon = pair.get(0);
        double lat = pair.get(1);

        if (Double.isNaN(lon) || Double.isInfinite(lon) || lon < -180.0 || lon > 180.0) {
            throw new IllegalArgumentException("Longitude invalid : " + lon);
        }
        if (Double.isNaN(lat) || Double.isInfinite(lat) || lat < -90.0 || lat > 90.0) {
            throw new IllegalArgumentException("Latitude invalid : " + lat);
        }

        return new Coordinate(lon, lat);
    }
}