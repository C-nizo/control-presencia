package software.ulpgc.presence.infrastructure;

import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.apache.activemq.broker.BrokerService;

import java.nio.file.Path;
import java.util.Optional;

public class TestBroker implements AutoCloseable {
    private static final long TIMEOUT = 1_000;
    private final Path dataDirectory;
    private String url = "tcp://127.0.0.1:0";
    private BrokerService broker;

    public TestBroker(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
    }

    public TestBroker start() throws Exception {
        broker = new BrokerService();
        broker.setBrokerName("test-broker");
        broker.setDataDirectory(dataDirectory.toString());
        broker.setUseJmx(false);
        broker.addConnector(url);
        broker.start();
        broker.waitUntilStarted();
        url = "tcp://127.0.0.1:" + broker.getTransportConnectors().getFirst().getConnectUri().getPort();
        return this;
    }

    public void stop() throws Exception {
        broker.stop();
        broker.waitUntilStopped();
    }

    public String url() {
        return url;
    }

    public void send(String queue, String text) {
        try (JMSContext context = new ActiveMQConnectionFactory(url).createContext()) {
            context.createProducer().send(context.createQueue(queue), text);
        }
    }

    public Optional<String> receive(String queue) throws JMSException {
        try (JMSContext context = new ActiveMQConnectionFactory(url).createContext()) {
            Message message = context.createConsumer(context.createQueue(queue)).receive(TIMEOUT);
            return message == null ? Optional.empty() : Optional.of(message.getBody(String.class));
        }
    }

    @Override
    public void close() throws Exception {
        stop();
    }
}
