package dev.emberclient.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class EventBusTest {
    private record Tick(int value) { }
    private record Chat(String message) { }

    @Test
    void publishesTypedEventsAndSubscriptionCanBeClosed() {
        EventBus bus = new EventBus();
        AtomicInteger received = new AtomicInteger();
        EventBus.Subscription subscription = bus.subscribe(Tick.class, event -> received.addAndGet(event.value()));

        bus.publish(new Tick(3));
        assertEquals(3, received.get());
        assertEquals(1, bus.listenerCount(Tick.class));

        subscription.close();
        subscription.close();
        bus.publish(new Tick(4));
        assertTrue(subscription.isClosed());
        assertEquals(3, received.get());
        assertEquals(0, bus.listenerCount(Tick.class));
    }

    @Test
    void eventTypesDoNotLeakIntoOtherListeners() {
        EventBus bus = new EventBus();
        AtomicInteger ticks = new AtomicInteger();
        AtomicInteger chats = new AtomicInteger();
        bus.subscribe(Tick.class, event -> ticks.incrementAndGet());
        bus.subscribe(Chat.class, event -> chats.incrementAndGet());

        bus.publish(new Chat("hello"));
        assertEquals(0, ticks.get());
        assertEquals(1, chats.get());
    }

    @Test
    void oneBrokenListenerDoesNotPreventOtherListenersFromRunning() {
        EventBus bus = new EventBus();
        AtomicInteger received = new AtomicInteger();
        bus.subscribe(Tick.class, event -> { throw new IllegalArgumentException("broken listener"); });
        bus.subscribe(Tick.class, event -> received.incrementAndGet());

        var failure = assertThrows(IllegalStateException.class, () -> bus.publish(new Tick(1)));
        assertEquals(1, failure.getSuppressed().length);
        assertEquals(1, received.get());
    }
}
