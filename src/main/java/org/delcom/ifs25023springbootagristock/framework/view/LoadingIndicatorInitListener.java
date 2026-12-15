package org.delcom.ifs25023springbootagristock.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import com.vaadin.flow.server.communication.IndexHtmlResponse;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

/** Konfigurasi indikator loading global, konten awal halaman, dan perbaikan landmark aksesibilitas. */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    private static final String SPLASH_STYLE = """
            #boot-splash{position:fixed;inset:0;z-index:9998;display:flex;align-items:center;justify-content:center;background:#F3F4F6;color:#111827;font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif;margin:0}
            #boot-splash .boot-splash-card{display:flex;flex-direction:column;align-items:center;gap:.5rem;text-align:center}
            #boot-splash img{display:block;border-radius:10px}
            #boot-splash h1{margin:0;font-size:1.6rem;font-weight:700;line-height:1.2}
            #boot-splash p{margin:0;color:#4B5563;font-size:.95rem}
            """;

    private static final String SPLASH_HTML = """
            <main id="boot-splash" aria-label="Memuat AgriStock">
              <div class="boot-splash-card">
                <img src="icons/icon.png" width="56" height="56" alt="">
                <h1>AgriStock</h1>
                <p>Memuat aplikasi...</p>
              </div>
            </main>
            """;

    private static final String CLIENT_SCRIPT = """
            (function () {
              var splash = document.getElementById('boot-splash');
              var outlet = document.getElementById('outlet');
              var hideSplash = function () {
                if (splash && outlet && outlet.children.length > 0) {
                  splash.remove();
                }
              };
              if (outlet) {
                new MutationObserver(hideSplash).observe(outlet, { childList: true });
              }
              hideSplash();

              var fixLandmarks = function () {
                document.querySelectorAll('vaadin-connection-indicator').forEach(function (el) {
                  if (el.getAttribute('role') !== 'region') {
                    el.setAttribute('role', 'region');
                    el.setAttribute('aria-label', 'Status koneksi');
                  }
                });
                document.querySelectorAll('.v-loading-indicator, .v-reconnect-dialog, .v-system-error').forEach(function (el) {
                  if (el.getAttribute('aria-hidden') !== 'true') {
                    el.setAttribute('aria-hidden', 'true');
                  }
                });
              };
              new MutationObserver(fixLandmarks).observe(document.body, { childList: true });
              fixLandmarks();
            })();
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(this::modifyIndexHtml);
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration conf = uiEvent.getUI().getLoadingIndicatorConfiguration();
            conf.setApplyDefaultTheme(true);
            conf.setFirstDelay(150);
            conf.setSecondDelay(600);
            conf.setThirdDelay(1500);
            uiEvent.getUI().getPage().setTitle("AgriStock");
            // Atribut lang pada <html> (aksesibilitas & SEO).
            uiEvent.getUI().getPage().executeJs(CLIENT_SCRIPT);
        });
    }

    /** Lengkapi HTML awal agar sudah punya bahasa, judul, landmark main, dan heading level satu. */
    private void modifyIndexHtml(IndexHtmlResponse response) {
        Document doc = response.getDocument();
        Element html = doc.selectFirst("html");
        if (html != null) {
            html.attr("lang", "id");
        }
        if (doc.head().selectFirst("title") == null) {
            doc.head().appendElement("title").text("AgriStock");
        }
        if (doc.head().selectFirst("style[data-boot-splash]") == null) {
            doc.head().appendElement("style").attr("data-boot-splash", "").append(SPLASH_STYLE);
        }
        if (doc.body() != null && doc.body().selectFirst("#boot-splash") == null) {
            doc.body().prepend(SPLASH_HTML);
        }
    }
}
