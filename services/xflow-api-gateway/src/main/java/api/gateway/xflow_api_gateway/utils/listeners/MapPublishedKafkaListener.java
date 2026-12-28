package api.gateway.xflow_api_gateway.utils.listeners;

import com.fasterxml.jackson.databind.ObjectMapper;
import api.gateway.xflow_api_gateway.dto.MapVersionResponse;
import api.gateway.xflow_api_gateway.utils.ws.MapUpdatesSinkRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class MapPublishedKafkaListener {

    private final MapUpdatesSinkRegistry sinkRegistry;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "map.version.published",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onMapPublished(MapVersionResponse event, Acknowledgment ack) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("type", "MAP_VERSION_PUBLISHED");
            payload.put("id", event.id());
            payload.put("tenantId", event.tenantId());
            payload.put("status", event.status());
            payload.put("sequenceNumber", event.sequenceNumber());
            payload.put("publishedAt", event.publishedAt());
            payload.put("publishedBy", event.publishedBy());
            payload.put("changeSummary", event.changeSummary());
            payload.put("urgency", event.urgency());
            payload.put("affectedLayers", event.affectedLayers());
            payload.put("coexistenceUntil", event.coexistenceUntil());
            payload.put("createdAt", event.createdAt());
            payload.put("updatedAt", event.updatedAt());
            payload.put("createdBy", event.createdBy());
            payload.put("updatedBy", event.updatedBy());
            payload.put("planId", event.planId());

            sinkRegistry.emitToTenant(event.tenantId(), objectMapper.writeValueAsString(payload));
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("Failed to process Kafka event versionId={} tenantId={}", event.id(), event.tenantId(), ex);
            throw new RuntimeException(ex);
        }
    }
}