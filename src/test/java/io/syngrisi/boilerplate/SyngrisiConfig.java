package io.syngrisi.boilerplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Configuration holder for the Syngrisi visual-testing boilerplate.
 *
 * <p>Mirrors the JS boilerplate's {@code syngrisi.config.ts}: it carries the server
 * {@code baseUrl}, an {@code apiKey} (empty by default = auth off), the {@code project}
 * name, the {@code branch}, and an auto-generated {@code runName}/{@code runIdent}.
 *
 * <p>All values can be overridden via environment variables:
 * <ul>
 *   <li>{@code SYNGRISI_URL}</li>
 *   <li>{@code SYNGRISI_API_KEY}</li>
 *   <li>{@code SYNGRISI_PROJECT}</li>
 *   <li>{@code SYNGRISI_BRANCH}</li>
 *   <li>{@code SYNGRISI_RUN_NAME}</li>
 *   <li>{@code SYNGRISI_RUN_IDENT}</li>
 * </ul>
 */
public final class SyngrisiConfig {

    /** URL of the Syngrisi server. */
    public static final String BASE_URL = env("SYNGRISI_URL", "http://localhost:3000/");

    /** API key for authentication (empty = server auth disabled). */
    public static final String API_KEY = env("SYNGRISI_API_KEY", "");

    /** The project (application) name under test. */
    public static final String PROJECT = env("SYNGRISI_PROJECT", "Boilerplate Java");

    /** The version control branch name. */
    public static final String BRANCH = env("SYNGRISI_BRANCH", "main");

    /** Unique, human-readable run name (auto-generated if not provided). */
    public static final String RUN_NAME = env("SYNGRISI_RUN_NAME", generateRunName());

    /** Unique run identifier used to group checks of a single run (auto-generated if not provided). */
    public static final String RUN_IDENT = env("SYNGRISI_RUN_IDENT", generateRunIdent());

    private SyngrisiConfig() {
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return (value != null && !value.isEmpty()) ? value : fallback;
    }

    private static String generateRunName() {
        return "Run " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private static String generateRunIdent() {
        return UUID.randomUUID().toString();
    }
}
