package map.service.xflow_map_service.utils.mappers;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.geojson.GeoJsonObject;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.MultiPolygon;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;
import org.locationtech.jts.io.geojson.GeoJsonReader;
import org.locationtech.jts.io.geojson.GeoJsonWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GeoJsonGeometryMapper {

    @Value("${spatial.srid:4326}")
    private int SRID;

    private final GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), SRID);
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Geometry toGeometry(GeoJsonObject geoJsonObject) {
        if (geoJsonObject == null) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(geoJsonObject);
            Geometry geometry = new GeoJsonReader(geometryFactory).read(json);
            if (geometry instanceof Polygon polygon) {
                geometry = geometryFactory.createMultiPolygon(new Polygon[]{polygon});
            } else if (!(geometry instanceof MultiPolygon)) {
                throw new IllegalArgumentException("Zone geometry must be a Polygon or MultiPolygon.");
            }
            geometry.setSRID(SRID);
            return geometry;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid GeoJSON zone geometry.", e);
        }
    }

    public GeoJsonObject toGeoJson(Geometry geometry) {
        if (geometry == null) {
            return null;
        }
        try {
            return objectMapper.readValue(new GeoJsonWriter().write(geometry), GeoJsonObject.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("Unable to convert zone geometry to GeoJSON.", e);
        }
    }
}
