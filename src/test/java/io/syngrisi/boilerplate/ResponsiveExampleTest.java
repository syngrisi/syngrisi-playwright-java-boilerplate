package io.syngrisi.boilerplate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Responsive visual-testing example.
 *
 * <p>Captures the same page at several viewport sizes; each viewport produces a
 * separate Syngrisi check, so you get an independent baseline per breakpoint.
 *
 * <p>Equivalent to the JS boilerplate's {@code responsive_example.spec.ts}.
 */
@DisplayName("Responsive feature")
class ResponsiveExampleTest extends SyngrisiTestBase {

    @ParameterizedTest(name = "Demo app at {0} ({1}x{2})")
    @CsvSource({
            "mobile,  375, 667",
            "tablet,  768, 1024",
            "desktop, 1280, 720",
    })
    void responsiveBreakpoints(String name, int width, int height) {
        page.setViewportSize(width, height);
        page.navigate("https://viktor-silakov.github.io/syngrisi-demo-app/?version=0");
        page.locator("#graph").waitFor();

        vc.matchBaseline(page, "Demo app - " + name, VisualCheck.options());
    }
}
