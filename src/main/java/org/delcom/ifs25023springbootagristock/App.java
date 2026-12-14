package org.delcom.ifs25023springbootagristock;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;

@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@Meta(name = "description", content = "AgriStock: sistem manajemen stok benih unggul & pupuk pertanian dengan rekomendasi pengadaan berbasis AI.")
@Meta(name = "theme-color", content = "#2563EB")
@PWA(name = "AgriStock", shortName = "AgriStock", iconPath = "icons/icon.png")
public class App implements AppShellConfigurator {

    /**
     * Konfigurasi aplikasi dibaca dari .env / environment (APP_PORT, DB_*, ROOT_*, OPENAI_*), bukan dari argumen
     * baris perintah, sehingga {@code args} sengaja tidak diteruskan.
     */
    public static void main(String[] args) throws IOException {
        DotEnv.load();
        SpringApplication.run(App.class);
    }
}