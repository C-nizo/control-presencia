package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.domain.PendingEventPublisher;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class PublishingTimer implements AutoCloseable {
    private static final Logger LOGGER = System.getLogger(PublishingTimer.class.getName());
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final PendingEventPublisher publisher;
    private final Duration interval;

    public PublishingTimer(PendingEventPublisher publisher, Duration interval) {
        this.publisher = publisher;
        this.interval = interval;
    }

    public void start() {
        executor.scheduleWithFixedDelay(this::publish, 0, interval.toMillis(), TimeUnit.MILLISECONDS);
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }

    private void publish() {
        try {
            publisher.publishAll();
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Events remain pending: {0}", e.getMessage());
        }
    }
}
