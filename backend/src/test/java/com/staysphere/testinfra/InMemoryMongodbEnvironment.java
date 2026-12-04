package com.staysphere.testinfra;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.util.Map;

/**
 * Points the test application at an in-memory MongoDB.
 *
 * <p>The tests no longer need H2 or an Oracle instance: this starts a
 * wire-protocol MongoDB server (mongo-java-server) on a random port and sets
 * {@code spring.data.mongodb.uri}, so the whole Spring Data MongoDB mapping and
 * repository layer is exercised exactly as in production. Set {@code MONGODB_URI}
 * to run the suite against a real MongoDB or Atlas cluster instead.</p>
 */
public class InMemoryMongodbEnvironment implements EnvironmentPostProcessor {

    private static MongoServer server;

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment,
                                       SpringApplication application) {
        String configured = environment.getProperty("MONGODB_URI");
        if (configured != null && !configured.isBlank()) {
            return;
        }
        synchronized (InMemoryMongodbEnvironment.class) {
            if (server == null) {
                server = new MongoServer(new MemoryBackend());
                server.bind();
            }
            String uri = server.getConnectionString() + "/staysphere_test";
            environment.getPropertySources().addFirst(
                    new MapPropertySource("in-memory-mongodb", Map.of(
                            "spring.data.mongodb.uri", uri)));
        }
    }

    /** Kept reachable so the server is not garbage collected during the run. */
    static MongoServer server() throws IOException {
        return server;
    }
}
