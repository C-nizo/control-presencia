package software.ulpgc.presence.infrastructure.adapters.out;

import jakarta.jms.JMSContext;
import org.apache.activemq.ActiveMQConnectionFactory;
import software.ulpgc.presence.architecture.model.TrackingEvent;
import software.ulpgc.presence.architecture.ports.out.EventPublisher;
import software.ulpgc.presence.architecture.ports.out.EventSerializer;

public class ActiveMqEventPublisher implements EventPublisher {
    private static final String QUEUE = "tracking.events";
    private static final int TIMEOUT_MILLIS = 5_000;
    private final ActiveMQConnectionFactory connections;
    private final EventSerializer serializer;

    public ActiveMqEventPublisher(String brokerUrl, String user, String password, EventSerializer serializer) {
        this.connections = new ActiveMQConnectionFactory(user, password, brokerUrl);
        this.connections.setConnectResponseTimeout(TIMEOUT_MILLIS);
        this.connections.setSendTimeout(TIMEOUT_MILLIS);
        this.serializer = serializer;
    }

    @Override
    public void publish(TrackingEvent event) {
        try (JMSContext context = connections.createContext()) {
            context.createProducer().send(context.createQueue(QUEUE), serializer.serialize(event));
        }
    }
}
