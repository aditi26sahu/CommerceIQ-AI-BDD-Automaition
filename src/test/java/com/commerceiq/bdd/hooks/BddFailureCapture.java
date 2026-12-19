package com.commerceiq.bdd.hooks;

import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.*;

/** Capture the first actual exception before @After, without leaking across scenarios/threads.
 *  Cucumber's public Scenario API exposes status, not the underlying Throwable.
 */
public final class BddFailureCapture implements ConcurrentEventListener {
    private static final ThreadLocal<Throwable> FIRST_FAILURE = new ThreadLocal<>();
    public static Throwable current() { return FIRST_FAILURE.get(); }
    @Override public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestCaseStarted.class, event -> FIRST_FAILURE.remove());
        publisher.registerHandlerFor(TestStepFinished.class, event -> {
            Throwable error = event.getResult().getError();
            if (error != null && FIRST_FAILURE.get() == null) FIRST_FAILURE.set(error);
        });
        publisher.registerHandlerFor(TestCaseFinished.class, event -> FIRST_FAILURE.remove());
    }
}
