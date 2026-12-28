package map.service.xflow_map_service.utils.publishers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import map.service.xflow_map_service.dto.MapVersionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class MapPublicationEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private String topic = "map.version.published";

    public void publish(MapVersionResponse response) {
        String key = response.planId() != null
                ? response.planId().toString()
                : response.id().toString();

        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(topic, key, response);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error(
                    "Failed to publish event to Kafka topic={} versionId={} seq={} error={}",
                    response.id(), response.tenantId(), response.sequenceNumber(), ex
                );
                return;
            }
            var metadata = result.getRecordMetadata();
            log.info(
                "Event published to Kafka topic={} partition={} offset={} versionId={} seq={}",
                metadata.topic(), metadata.partition(), metadata.offset(),
                response.id(), response.sequenceNumber()
            );
        });
    }
}