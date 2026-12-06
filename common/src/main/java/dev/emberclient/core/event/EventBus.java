package dev.emberclient.core.event;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Small typed, thread-safe event bus for the shared client core.
 * Subscriptions are explicitly closeable so adapters can detach listeners
 * during screen/world lifecycle transitions.
 */
public final class EventBus {
    @FunctionalInterface
    private interface Listener {
        void accept(Object event);
    }

    private final ConcurrentHashMap<Class<?>, CopyOnWriteArrayList<Listener>> listeners =
            new ConcurrentHashMap<>();

    public <E> Subscription subscribe(Class<E> eventType, Consumer<? super E> consumer) {
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(consumer, "consumer");
        Listener listener = event -> consumer.accept(eventType.cast(event));
        CopyOnWriteArrayList<Listener> registered =
                listeners.computeIfAbsent(eventType, ignored -> new CopyOnWriteArrayList<>());
        registered.add(listener);
        AtomicBoolean closed = new AtomicBoolean();
        return new Subscription() {
            @Override
            public void close() {
                if (closed.compareAndSet(false, true)) {
                    registered.remove(listener);
                    if (registered.isEmpty()) listeners.remove(eventType, registered);
                }
            }

            @Override
            public boolean isClosed() {
                return closed.get();
            }
        };
    }

    public <E> void publish(E event) {
        Objects.requireNonNull(event, "event");
        CopyOnWriteArrayList<Listener> registered = listeners.get(event.getClass());
        if (registered == null || registered.isEmpty()) return;
        RuntimeException failure = null;
        for (Listener listener : registered) {
            try {
                listener.accept(event);
            } catch (RuntimeException exception) {
                if (failure == null) failure = new IllegalStateException(
                        "One or more listeners failed for " + event.getClass().getName());
                failure.addSuppressed(exception);
            }
        }
        if (failure != null) throw failure;
    }

    public int listenerCount(Class<?> eventType) {
        Objects.requireNonNull(eventType, "eventType");
        CopyOnWriteArrayList<Listener> registered = listeners.get(eventType);
        return registered == null ? 0 : registered.size();
    }

    public interface Subscription extends AutoCloseable {
        @Override
        void close();

        boolean isClosed();
    }
}
