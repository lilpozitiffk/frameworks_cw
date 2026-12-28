package ua.sumdu.traveler.security;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

@Component
public class AuthenticationEventsLogger {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationEventsLogger.class);

    private final MeterRegistry meterRegistry;

    public AuthenticationEventsLogger(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        meterRegistry.counter("traveler.logins", "result", "success").increment();
        log.info("Login success: {}", event.getAuthentication().getName());
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        meterRegistry.counter("traveler.logins", "result", "failure").increment();
        log.warn("Login failed: user={}, reason={}", event.getAuthentication().getName(),
                event.getException().getClass().getSimpleName());
    }
}
