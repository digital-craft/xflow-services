package api.gateway.xflow_api_gateway.utils.ws;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class MapUpdatesSinkRegistry {

    private final Map<UUID, Sinks.Many<String>> sinksByTenant = new ConcurrentHashMap<>();

    public Flux<String> streamForTenant(UUID tenantId) {
        Sinks.Many<String> sink = sinksByTenant.computeIfAbsent(
                tenantId,
                id -> Sinks.many().multicast().onBackpressureBuffer(256, false)
        );
        return sink.asFlux();
    }

    public void emitToTenant(UUID tenantId, String jsonPayload) {
        Sinks.Many<String> sink = sinksByTenant.get(tenantId);
        if (sink == null) {
            return;
        }
        Sinks.EmitResult result = sink.tryEmitNext(jsonPayload);
        if (result.isFailure()) {
            log.warn("Failed to emit WS message tenantId={} result={}", tenantId, result);
        }
    }
}