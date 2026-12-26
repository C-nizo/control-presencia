package software.ulpgc.presence.infrastructure;

import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.JMSRuntimeException;
import jakarta.jms.Queue;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@EnabledIfEnvironmentVariable(named = "BROKER_URL", matches = ".+")
class ExternalBrokerTest {
    private static final String QUEUE = "connection.check";
    private static final long ARRIVAL_TIMEOUT = 5_000;

    @Test
    void deliversMessagesBetweenIndependentConnections() throws JMSException {
        String text = UUID.randomUUID().toString();
        try (JMSContext publisher = connect(System.getenv("BROKER_PASSWORD"))) {
            publisher.createProducer().send(publisher.createQueue(QUEUE), text);
        }
        try (JMSContext subscriber = connect(System.getenv("BROKER_PASSWORD"))) {
            Queue queue = subscriber.createQueue(QUEUE);
            assertEquals(text, subscriber.createConsumer(queue).receive(ARRIVAL_TIMEOUT).getBody(String.class));
        }
    }

    @Test
    void rejectsWrongCredentials() {
        assertThrows(JMSRuntimeException.class, () -> {
            try (JMSContext context = connect(UUID.randomUUID().toString())) {
                context.start();
            }
        });
    }

    private JMSContext connect(String password) {
        return new ActiveMQConnectionFactory(System.getenv("BROKER_USER"), password, System.getenv("BROKER_URL")).createContext();
    }
}
