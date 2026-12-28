package io.github.nilshb.hangar.launch;

import sun.misc.Signal;
import sun.misc.SignalHandler;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class InterruptShield implements AutoCloseable {

    private static final List<String> TERMINAL_SIGNALS = List.of("INT", "TSTP");
    private static final SignalHandler DO_NOTHING = signal -> {
    };

    private final Map<Signal, SignalHandler> previousHandlers;

    private InterruptShield(Map<Signal, SignalHandler> previousHandlers) {
        this.previousHandlers = previousHandlers;
    }

    public static InterruptShield raise() {
        Map<Signal, SignalHandler> previousHandlers = new HashMap<>();
        for (String name : TERMINAL_SIGNALS) {
            Signal signal = new Signal(name);
            try {
                previousHandlers.put(signal, Signal.handle(signal, DO_NOTHING));
            } catch (IllegalArgumentException signalReservedByJvm) {
                continue;
            }
        }
        return new InterruptShield(previousHandlers);
    }

    @Override
    public void close() {
        previousHandlers.forEach(Signal::handle);
    }
}
