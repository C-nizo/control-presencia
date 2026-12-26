package software.ulpgc.presence.infrastructure.adapters.in;

import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.apache.activemq.RedeliveryPolicy;
import software.ulpgc.presence.architecture.OperationException;
import software.ulpgc.presence.architecture.ports.in.Operation;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.Objects;

public class ActiveMqEventSubscriber {
    private static final Logger LOGGER = System.getLogger(ActiveMqEventSubscriber.class.getName());
    private static final String QUEUE = "tracking.events";
    private static final String REJECTED_QUEUE = "tracking.events.rejected";
    private static final long RETRY_MILLIS = 1_000;
    private final ActiveMQConnectionFactory connections;
    private final Operation operation;

    public ActiveMqEventSubscriber(String brokerUrl, String user, String password, Operation operation) {
        this.connections = new ActiveMQConnectionFactory(user, password, brokerUrl);
        this.connections.setRedeliveryPolicy(retryUntilRecorded());
        this.operation = operation;
    }

    public JMSContext subscribe() {
        JMSContext context = connections.createContext(JMSContext.AUTO_ACKNOWLEDGE);
        context.createConsumer(context.createQueue(QUEUE)).setMessageListener(message -> receive(message, context));
        return context;
    }

    private void receive(Message message, JMSContext context) {
        try {
            operation.execute(new JsonMessageInput(textOf(message)));
        } catch (OperationException | JMSException e) {
            LOGGER.log(Level.WARNING, "Event rejected: {0}", e.getMessage());
            context.createProducer().send(context.createQueue(REJECTED_QUEUE), message);
        }
    }

    private String textOf(Message message) throws JMSException {
        return Objects.requireNonNullElse(message.getBody(String.class), "");
    }

    private static RedeliveryPolicy retryUntilRecorded() {
        RedeliveryPolicy policy = new RedeliveryPolicy();
        policy.setMaximumRedeliveries(RedeliveryPolicy.NO_MAXIMUM_REDELIVERIES);
        policy.setInitialRedeliveryDelay(RETRY_MILLIS);
        policy.setRedeliveryDelay(RETRY_MILLIS);
        return policy;
    }
}
