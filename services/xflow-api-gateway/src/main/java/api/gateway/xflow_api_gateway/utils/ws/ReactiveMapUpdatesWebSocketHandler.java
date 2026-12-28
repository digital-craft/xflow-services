package api.gateway.xflow_api_gateway.utils.ws;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketSession;

import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReactiveMapUpdatesWebSocketHandler implements WebSocketHandler {

    private final MapUpdatesSinkRegistry sinkRegistry;

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        UUID tenantId = extractTenantId(session.getHandshakeInfo().getUri());
        if (tenantId == null) {
            log.warn("Connexion WS refusée (tenantId manquant ou invalide) sessionId={}", session.getId());
            return session.close();
        }

        log.info("WS connected sessionId={} tenantId={}", session.getId(), tenantId);

        Mono<Void> outbound = session.send(
                sinkRegistry.streamForTenant(tenantId)
                        .map(session::textMessage)
                        .doFinally(signal -> log.info(
                                "WS connected terminated sessionId={} tenantId={} signal={}",
                                session.getId(), tenantId, signal
                        ))
        );

        Mono<Void> inbound = session.receive().then();

        return Mono.zip(outbound, inbound).then();
    }

    private UUID extractTenantId(URI uri) {
        if (uri == null || uri.getQuery() == null) {
            return null;
        }
        for (String param : uri.getQuery().split("&")) {
            if (param.startsWith("tenantId=")) {
                try {
                    return UUID.fromString(param.substring("tenantId=".length()));
                } catch (IllegalArgumentException ignored) {
                    return null;
                }
            }
        }
        return null;
    }
}