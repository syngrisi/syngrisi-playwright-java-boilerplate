package io.syngrisi.boilerplate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Basic visual-regression example: element, viewport and full page.
 *
 * <p>Equivalent to the JS boilerplate's {@code basic_example.spec.ts}.
 */
@DisplayName("Simple feature")
class BasicExampleTest extends SyngrisiTestBase {

    @Test
    @DisplayName("Simple viewport and element visual test")
    void simpleViewportAndElement() {
        page.navigate("https://viktor-silakov.github.io/syngrisi-demo-app/");

        // Element check.
        vc.matchBaseline(page.locator("#graph"), "Main graph", VisualCheck.options());
        // Viewport check.
        vc.matchBaseline(page, "Main viewport", VisualCheck.options());
        // Full-page check.
        vc.matchBaseline(page, "Full page", VisualCheck.fullPageOptions());
    }
}
