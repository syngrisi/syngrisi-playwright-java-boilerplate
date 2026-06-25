package io.syngrisi.boilerplate;

import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Extended visual-regression example: a data-driven graph and a full "About" page.
 *
 * <p>Equivalent to the JS boilerplate's {@code extended_example.spec.ts}.
 */
@DisplayName("Advanced feature")
class ExtendedExampleTest extends SyngrisiTestBase {

    @Test
    @DisplayName("Graph Visual Checking - Broken Data")
    void graphBrokenData() {
        page.navigate("https://viktor-silakov.github.io/syngrisi-demo-app/?version=0");
        // Tip: the broken version of the app is ?version=1 - switch the URL above to
        // ?version=1 (after a baseline exists) to see this check FAIL.
        // page.navigate("https://viktor-silakov.github.io/syngrisi-demo-app/?version=1");

        vc.matchBaseline(page.locator("#graph"), "Sales Chart", VisualCheck.options());
    }

    @Test
    @DisplayName("Full Page Visual Checking - Text extra dot")
    void aboutFullPage() {
        page.navigate("https://viktor-silakov.github.io/syngrisi-demo-app/?version=0");

        page.getByRole(AriaRole.LINK,
                new com.microsoft.playwright.Page.GetByRoleOptions().setName("About").setExact(true)).click();
        // Tip: 'About (Bug)' renders an extra dot - use it (after a baseline exists)
        // to see this check FAIL.

        page.getByRole(AriaRole.HEADING,
                new com.microsoft.playwright.Page.GetByRoleOptions().setName("Lorem ipsum")).waitFor();

        vc.matchBaseline(page, "About - full page", VisualCheck.fullPageOptions());
    }
}
