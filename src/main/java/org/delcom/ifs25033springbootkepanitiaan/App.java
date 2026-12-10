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