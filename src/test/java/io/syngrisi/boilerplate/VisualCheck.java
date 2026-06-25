package io.syngrisi.boilerplate;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.syngrisi.coreapi.SyngrisiApi;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Visual-check helper, analogous to the JS boilerplate's {@code toMatchBaseline} matcher.
 *
 * <p>Given a Playwright {@link Page} or {@link Locator}, it:
 * <ol>
 *   <li>takes a screenshot (full-page supported via {@link Options#fullPage});</li>
 *   <li>computes the SHA-512 hex hash of the image (matching Syngrisi server-side);</li>
 *   <li>calls {@link SyngrisiApi#coreCheck(byte[], Map)} with all required params;</li>
 *   <li>handles the returned status:
 *       <ul>
 *         <li>{@code new} - PASS, but logs a warning and the check link (no baseline yet);</li>
 *         <li>{@code failed} - JUnit assertion failure with the check link + reasons;</li>
 *         <li>{@code passed} (or anything else) - PASS;</li>
 *       </ul>
 *   </li>
 *   <li>logs the check link {@code ${baseUrl}?checkId=${_id}&modalIsOpen=true}.</li>
 * </ol>
 */
public class VisualCheck {

    private final SyngrisiApi api;
    private final Page page;
    private final String testId;
    private final String suite;

    public VisualCheck(SyngrisiApi api, Page page, String testId, String suite) {
        this.api = api;
        this.page = page;
        this.testId = testId;
        this.suite = suite;
    }

    /** Screenshot/check options builder. */
    public static final class Options {
        private boolean fullPage = false;

        public Options fullPage(boolean value) {
            this.fullPage = value;
            return this;
        }
    }

    /** Convenience factory for default (viewport / element) options. */
    public static Options options() {
        return new Options();
    }

    /** Convenience factory for full-page options. */
    public static Options fullPageOptions() {
        return new Options().fullPage(true);
    }

    /**
     * Performs a visual check against the baseline for {@code checkName}.
     *
     * @param target    a {@link Page} (viewport / full page) or {@link Locator} (element)
     * @param checkName the Syngrisi check name
     * @param options   screenshot options (use {@link #options()} / {@link #fullPageOptions()})
     */
    public void matchBaseline(Object target, String checkName, Options options) {
        page.waitForLoadState();

        byte[] screenshot = screenshot(target, options);
        String hashCode = sha512Hex(screenshot);

        Map<String, Object> params = new LinkedHashMap<>();
        params.put("name", checkName);
        params.put("viewport", viewportString(page));
        params.put("browserName", "chrome");
        params.put("os", osName());
        params.put("app", SyngrisiConfig.PROJECT);
        params.put("branch", SyngrisiConfig.BRANCH);
        params.put("testId", testId);
        params.put("suite", suite);
        params.put("browserVersion", browserVersionFrom(page));
        params.put("browserFullVersion", browserFullVersionFrom(page));
        params.put("hashCode", hashCode);

        Object response = api.coreCheck(screenshot, params);
        if (!(response instanceof Map)) {
            fail("Check '" + checkName + "' - unexpected response: " + response);
            return;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) response;

        if (Boolean.TRUE.equals(result.get("error"))) {
            fail("Check '" + checkName + "' - request error: " + result);
            return;
        }

        Object id = result.get("_id");
        String checkLink = SyngrisiConfig.BASE_URL + "?checkId=" + id + "&modalIsOpen=true";

        List<String> statuses = statusList(result.get("status"));

        if (statuses.contains("new")) {
            System.out.println("WARNING: check '" + checkName + "' has a 'new' status. "
                    + "No baseline exists yet - please review and accept it in Syngrisi.");
            System.out.println("Check link: " + checkLink);
            // 'new' is treated as PASS (first run has no baseline).
            return;
        }

        if (statuses.contains("failed")) {
            Object failReasons = result.get("failReasons");
            String resultDetails = result.get("result") != null ? String.valueOf(result.get("result")) : "";
            fail("Check '" + checkName + "' - FAILED to compare snapshots.\n"
                    + "Reasons: " + failReasons + "\n"
                    + "Check link: " + checkLink + "\n"
                    + (resultDetails.isEmpty() ? "" : "Result: " + resultDetails));
            return;
        }

        // 'passed' (or any other non-failed status) -> success.
        System.out.println("Check '" + checkName + "' - passed. " + checkLink);
    }

    private byte[] screenshot(Object target, Options options) {
        boolean fullPage = options != null && options.fullPage;
        if (target instanceof Page p) {
            Page.ScreenshotOptions so = new Page.ScreenshotOptions();
            if (fullPage) {
                so.setFullPage(true);
            }
            return p.screenshot(so);
        }
        if (target instanceof Locator l) {
            return l.screenshot();
        }
        throw new IllegalArgumentException("target must be a Page or Locator, got: "
                + (target == null ? "null" : target.getClass().getName()));
    }

    /** Normalises the server status (String or array) to a list of status strings. */
    @SuppressWarnings("unchecked")
    private static List<String> statusList(Object status) {
        if (status instanceof Collection<?> collection) {
            return collection.stream().map(String::valueOf).toList();
        }
        if (status == null) {
            return List.of();
        }
        return List.of(String.valueOf(status));
    }

    static String viewportString(Page page) {
        var size = page.viewportSize();
        if (size == null) {
            return "0x0";
        }
        return size.width + "x" + size.height;
    }

    static String osName() {
        String os = System.getProperty("os.name", "unknown").toLowerCase();
        if (os.contains("mac")) {
            return "macOS";
        }
        if (os.contains("win")) {
            return "WINDOWS";
        }
        if (os.contains("nux") || os.contains("nix")) {
            return "linux";
        }
        return os;
    }

    private static String browserFullVersionFrom(Page page) {
        String v = page.context().browser().version();
        return (v == null || v.isEmpty()) ? "0" : v;
    }

    private static String browserVersionFrom(Page page) {
        String full = browserFullVersionFrom(page);
        int dot = full.indexOf('.');
        return dot > 0 ? full.substring(0, dot) : full;
    }

    static String sha512Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-512");
            byte[] digest = md.digest(data);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-512 not available", e);
        }
    }
}
