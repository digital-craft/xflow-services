package map.service.xflow_map_service.utils.exceptions;

public class GraphNotConnectedException extends MapDomainException {
    public GraphNotConnectedException(String message) {
        super(message);
    }

    public GraphNotConnectedException() {
        super("The graph is not connected. Please ensure that all nodes are reachable from the starting node.");
    }
}