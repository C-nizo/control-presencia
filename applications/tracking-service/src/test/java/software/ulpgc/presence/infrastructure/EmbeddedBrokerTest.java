package software.ulpgc.presence.infrastructure;

import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.apache.activemq.broker.BrokerService;
import org.apache.activemq.broker.TransportConnector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static jakarta.jms.JMSContext.AUTO_ACKNOWLEDGE;
import static jakarta.jms.JMSContext.SESSION_TRANSACTED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmbeddedBrokerTest {
    private static final String QUEUE = "tracking.events";
    private static final long ARRIVAL_TIMEOUT = 5_000;
    private static final long ABSENCE_TIMEOUT = 500;
    @TempDir
    private Path dataDirectory;
    private BrokerService broker;
    private String brokerUrl;

    @BeforeEach
    void startBroker() throws Exception {
        broker = new BrokerService();
        broker.setBrokerName("test-broker");
        broker.setDataDirectory(dataDirectory.toString());
        broker.setPersistent(true);
        broker.setUseJmx(false);
        TransportConnector connector = broker.addConnector("tcp://127.0.0.1:0");
        broker.start();
        broker.waitUntilStarted();
        brokerUrl = connector.getPublishableConnectString();
    }

    @AfterEach
    void stopBroker() throws Exception {
        broker.stop();
        broker.waitUntilStopped();
    }

    @Test
    void keepsPublishedMessagesAfterRestart() throws Exception {
        send("event-1");
        stopBroker();
        startBroker();
        assertEquals("event-1", receive(ARRIVAL_TIMEOUT));
    }

    @Test
    void redeliversMessagesWhoseProcessingWasRolledBack() {
        send("event-1");
        try (JMSContext context = connect(SESSION_TRANSACTED)) {
            assertEquals("event-1", receive(context, ARRIVAL_TIMEOUT));
            context.rollback();
        }
        assertEquals("event-1", receive(ARRIVAL_TIMEOUT));
    }

    @Test
    void removesMessagesWhoseProcessingWasCommitted() {
        send("event-1");
        try (JMSContext context = connect(SESSION_TRANSACTED)) {
            assertEquals("event-1", receive(context, ARRIVAL_TIMEOUT));
            context.commit();
        }
        assertNull(receive(ABSENCE_TIMEOUT));
    }

    private void send(String text) {
        try (JMSContext context = connect(AUTO_ACKNOWLEDGE)) {
            context.createProducer().send(context.createQueue(QUEUE), text);
        }
    }

    private String receive(long timeout) {
        try (JMSContext context = connect(AUTO_ACKNOWLEDGE)) {
            return receive(context, timeout);
        }
    }

    private String receive(JMSContext context, long timeout) {
        Message message = context.createConsumer(context.createQueue(QUEUE)).receive(timeout);
        return message == null ? null : textOf(message);
    }

    private String textOf(Message message) {
        try {
            return message.getBody(String.class);
        } catch (JMSException e) {
            throw new IllegalStateException(e);
        }
    }

    private JMSContext connect(int sessionMode) {
        return new ActiveMQConnectionFactory(brokerUrl).createContext(sessionMode);
    }
}
