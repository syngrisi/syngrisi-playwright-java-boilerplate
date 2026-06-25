package io.syngrisi.boilerplate;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import io.syngrisi.coreapi.SyngrisiApi;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * JUnit 5 base class that wires Playwright and a Syngrisi visual-testing session
 * around each test, analogous to the JS boilerplate's {@code syngrisi.fixture.ts}.
 *
 * <p>Lifecycle:
 * <ul>
 *   <li>once per class: launch a Chromium browser via Playwright;</li>
 *   <li>before each test: open a fresh page and {@code startSession} on the Syngrisi
 *       server using the test/suite metadata + {@link SyngrisiConfig}, capturing the
 *       returned {@code testId};</li>
 *   <li>after each test: {@code stopSession} and close the page.</li>
 * </ul>
 *
 * <p>Subclasses use {@link #vc} to perform checks, e.g.
 * {@code vc.matchBaseline(page, "Main viewport", VisualCheck.options())}.
 */
public abstract class SyngrisiTestBase {

    private static final String DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/119.0.6045.9 Safari/537.36";

    protected static Playwright playwright;
    protected static Browser browser;

    protected BrowserContext context;
    protected Page page;
    protected SyngrisiApi api;
    protected VisualCheck vc;

    private String testId;

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
    }

    @AfterAll
    static void closeBrowser() {
        if (browser != null) {
            browser.close();
        }
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void startSyngrisiSession(TestInfo testInfo) {
        context = browser.newContext(new Browser.NewContextOptions()
                .setViewportSize(1280, 720)
                .setDeviceScaleFactor(1)
                .setUserAgent(DESKTOP_USER_AGENT));
        page = context.newPage();

        // Build the core-api client from the boilerplate config.
        Map<String, Object> apiConfig = new LinkedHashMap<>();
        apiConfig.put("url", SyngrisiConfig.BASE_URL);
        apiConfig.put("apiKey", SyngrisiConfig.API_KEY);
        api = new SyngrisiApi(apiConfig);

        String suite = suiteTitle(testInfo);
        String testName = testTitle(testInfo);

        // The viewport at session start is informational; per-check viewport is sent
        // with each coreCheck. The browser version fields are filled from the launched browser.
        String browserVersion = majorVersion(browser.version());
        String browserFullVersion = browser.version();

        Map<String, Object> sessionParams = new LinkedHashMap<>();
        sessionParams.put("run", SyngrisiConfig.RUN_NAME);
        sessionParams.put("suite", suite);
        sessionParams.put("runident", SyngrisiConfig.RUN_IDENT);
        sessionParams.put("name", testName);
        sessionParams.put("viewport", VisualCheck.viewportString(page));
        sessionParams.put("browser", "chrome");
        sessionParams.put("browserVersion", browserVersion);
        sessionParams.put("browserFullVersion", browserFullVersion);
        sessionParams.put("os", VisualCheck.osName());
        sessionParams.put("app", SyngrisiConfig.PROJECT);
        sessionParams.put("branch", SyngrisiConfig.BRANCH);

        Object response = api.startSession(sessionParams);
        if (!(response instanceof Map)) {
            throw new IllegalStateException("Unexpected startSession response: " + response);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> session = (Map<String, Object>) response;
        if (Boolean.TRUE.equals(session.get("error"))) {
            throw new IllegalStateException("Failed to start Syngrisi session: " + session);
        }
        Object id = session.getOrDefault("_id", session.get("id"));
        if (id == null) {
            throw new IllegalStateException("startSession did not return an id: " + session);
        }
        this.testId = id.toString();

        this.vc = new VisualCheck(api, page, testId, suite);
    }

    @AfterEach
    void stopSyngrisiSession() {
        try {
            if (api != null && testId != null) {
                api.stopSession(testId);
            }
        } finally {
            if (page != null) {
                page.close();
            }
            if (context != null) {
                context.close();
            }
        }
    }

    private static String suiteTitle(TestInfo testInfo) {
        return testInfo.getTestClass().map(Class::getSimpleName).orElse("Unknown suite");
    }

    private static String testTitle(TestInfo testInfo) {
        return testInfo.getDisplayName();
    }

    /** Extracts the major version (e.g. "119" from "119.0.6045.9"). */
    private static String majorVersion(String fullVersion) {
        if (fullVersion == null || fullVersion.isEmpty()) {
            return "0";
        }
        int dot = fullVersion.indexOf('.');
        return dot > 0 ? fullVersion.substring(0, dot) : fullVersion;
    }

    /** Helper used by subclasses for nullable assertions on session results. */
    protected static Optional<Map<String, Object>> asMap(Object value) {
        if (value instanceof Map) {
            //noinspection unchecked
            return Optional.of((Map<String, Object>) value);
        }
        return Optional.empty();
    }
}
