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
        verify(settings).addInlineWithContents(
                "document.documentElement.lang='id';"
                        + "const hideConnectionIndicator = (node) => {"
                        + "if (!(node instanceof Element)) return;"
                        + "if (node.matches('vaadin-connection-indicator')) "
                        + "node.setAttribute('aria-hidden','true');"
                        + "node.querySelectorAll('vaadin-connection-indicator').forEach(indicator => "
                        + "indicator.setAttribute('aria-hidden','true'));"
                        + "};"
                        + "hideConnectionIndicator(document.documentElement);"
                        + "new MutationObserver(records => records.forEach(record => "
                        + "record.addedNodes.forEach(hideConnectionIndicator)))"
                        + ".observe(document.documentElement,{childList:true,subtree:true});",
                Inline.Wrapping.JAVASCRIPT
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
