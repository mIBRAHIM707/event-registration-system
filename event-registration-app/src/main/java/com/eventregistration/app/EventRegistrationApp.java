package com.eventregistration.app;

import java.io.IOException;
import java.io.InputStream;
import java.util.logging.LogManager;
import java.util.logging.Logger;

/**
 * Entry point: runs the concurrent registration demo and logs the summary.
 */
public final class EventRegistrationApp {

    private static final Logger LOGGER = Logger.getLogger(EventRegistrationApp.class.getName());

    private EventRegistrationApp() {
    }

    public static void main(String[] args) {
        configureLogging();
        DemoSummary summary = new RegistrationDemo().run();
        summary.toLines().forEach(LOGGER::info);
    }

    /** Loads the one-line log format from logging.properties on the classpath. */
    private static void configureLogging() {
        try (InputStream config = EventRegistrationApp.class.getResourceAsStream("/logging.properties")) {
            if (config != null) {
                LogManager.getLogManager().readConfiguration(config);
            }
        } catch (IOException e) {
            LOGGER.warning(() -> "Using default logging configuration: " + e.getMessage());
        }
    }
}
