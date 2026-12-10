package org.delcom.ifs25033springbootkepanitiaan;

import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.server.AppShellSettings;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AppShellConfigurationTests {

    @Test
    void configuresPreloadedStylesheetsWithNoScriptFallbackAndDescription() {
        AppShellSettings settings = mock(AppShellSettings.class);

        new App().configurePage(settings);

        verify(settings).addMetaTag(
                "description",
                "Aplikasi untuk merencanakan acara dan kepanitiaan kampus."
        );
        verifyStylesheet(settings, "/lumo/lumo.css");
        verifyStylesheet(settings, "/styles.css");
    }

    private void verifyStylesheet(AppShellSettings settings, String href) {
        verify(settings).addLink(href, Map.of(
                "rel", "preload",
                "as", "style",
                "onload", "this.onload=null;this.rel='stylesheet'"
        ));
        verify(settings).addInlineWithContents(
                "<noscript><link rel=\"stylesheet\" href=\"" + href + "\"></noscript>",
                Inline.Wrapping.NONE
        );
    }
}
