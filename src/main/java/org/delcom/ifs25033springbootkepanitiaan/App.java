package org.delcom.ifs25033springbootkepanitiaan;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.server.PWA;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Map;

@SpringBootApplication
@PWA(name = "Perencana Kepanitiaan", shortName = "Kepanitiaan", iconPath = "icons/icon.png")
public class App implements AppShellConfigurator {

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addMetaTag("description", "Aplikasi untuk merencanakan acara dan kepanitiaan kampus.");
        settings.addInlineWithContents(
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
        addPreloadedStylesheet(settings, "/lumo/lumo.css");
        addPreloadedStylesheet(settings, "/styles.css");
    }

    private void addPreloadedStylesheet(AppShellSettings settings, String href) {
        settings.addLink(href, Map.of(
                "rel", "preload",
                "as", "style",
                "onload", "this.onload=null;this.rel='stylesheet'"
        ));
        settings.addInlineWithContents(
                "<noscript><link rel=\"stylesheet\" href=\"" + href + "\"></noscript>",
                Inline.Wrapping.NONE
        );
    }

    public static void main(String[] args) throws Exception {
        DotEnv.load();
        SpringApplication.run(App.class, args);
    }
}