package org.portfoliobackend;

import java.nio.file.Files;
import java.nio.file.Path;

/** Integration tests need a MongoDB: run them only when a connection string is configured. */
public final class MongoConfigured {

    private MongoConfigured() {
    }

    public static boolean configured() {
        return System.getenv("MONGODB_URI") != null || Files.exists(Path.of("secrets.properties"));
    }
}
