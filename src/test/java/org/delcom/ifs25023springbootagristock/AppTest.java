package org.delcom.ifs25023springbootagristock;

import org.delcom.ifs25023springbootagristock.adapter.presenter.AgriPresenter;
import org.delcom.ifs25023springbootagristock.adapter.storage.FileStorage;
import org.delcom.ifs25023springbootagristock.config.AppConfig;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriAiService;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriInputRepository;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriMovementRepository;
import org.delcom.ifs25023springbootagristock.domain.repository.IPasswordHasher;
import org.delcom.ifs25023springbootagristock.domain.repository.IUserRepository;
import org.delcom.ifs25023springbootagristock.usecase.AgriAiUseCase;
import org.delcom.ifs25023springbootagristock.usecase.AgriStockUseCase;
import org.delcom.ifs25023springbootagristock.usecase.AuthUseCase;
import org.delcom.ifs25023springbootagristock.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Smoke test: konteks Spring (profil test = H2), seed data, wiring AppConfig, dan delegasi App.main. */
@SpringBootTest
@ActiveProfiles("test")
class AppTest {

    private static final String ROOT_PASSWORD_FOR_TESTS = TestSecrets.random();

    @Autowired
    private IAgriInputRepository inputRepository;

    @Autowired
    private IAgriMovementRepository movementRepository;

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private AgriStockUseCase stockUseCase;

    @Autowired
    private AgriAiUseCase aiUseCase;

    @Autowired
    private IAgriAiService aiService;

    @Autowired
    private AuthUseCase authUseCase;

    @Autowired
    private UserUseCase userUseCase;

    @Autowired
    private AgriPresenter presenter;

    @Autowired
    private IPasswordHasher passwordHasher;

    @DynamicPropertySource
    static void configureRootPassword(DynamicPropertyRegistry registry) {
        registry.add("app.root-password", () -> ROOT_PASSWORD_FOR_TESTS);
    }

    @Test
    void contextLoadsAndWiresCleanArchitectureBeans() {
        assertNotNull(inputRepository);
        assertNotNull(movementRepository);
        assertNotNull(userRepository);
        assertNotNull(stockUseCase);
        assertNotNull(aiUseCase);
        assertNotNull(aiService);
        assertNotNull(authUseCase);
        assertNotNull(userUseCase);
        assertNotNull(presenter);
        assertNotNull(passwordHasher);
    }

    @Test
    void rootAdminIsSeededWithBcryptPassword() {
        var admin = userRepository.findByUsername("admin").orElseThrow();
        assertTrue(admin.isAdmin());
        assertTrue(admin.getPasswordHash().startsWith("$2"));
        assertTrue(passwordHasher.matches(ROOT_PASSWORD_FOR_TESTS, admin.getPasswordHash()));
    }

    @Test
    void sampleCatalogIsSeededWhenEmpty() {
        assertTrue(stockUseCase.getSummary().totalTypes() >= 5);
        assertTrue(stockUseCase.findInputByName("Benih Padi Inpari 32").isPresent());
        assertTrue(stockUseCase.getSummary().lowStock() >= 2);
        assertTrue(stockUseCase.getSummary().nearExpiry() >= 1);
    }

    @Test
    void uploadsResourceHandlerAlwaysEndsWithSlash(@TempDir Path tempDir) {
        AppConfig config = new AppConfig();
        for (Path root : new Path[]{tempDir, tempDir.resolve("belum-ada")}) {
            ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
            ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
            when(registry.addResourceHandler("/uploads/**")).thenReturn(registration);

            config.uploadsResourceConfigurer(new FileStorage(root.toString())).addResourceHandlers(registry);

            String uri = root.toAbsolutePath().normalize().toUri().toString();
            String expected = uri.endsWith("/") ? uri : uri + "/";
            verify(registration).addResourceLocations(expected);
            assertEquals('/', expected.charAt(expected.length() - 1));
        }
    }

    @Test
    void seedRootAdminSkipsWhenRootPasswordMissing() throws Exception {
        AppConfig config = new AppConfig();
        AuthUseCase auth = mock(AuthUseCase.class);
        for (String blank : new String[]{null, " "}) {
            config.seedRootAdmin(auth, "admin", blank).run(null);
        }
        verifyNoInteractions(auth);
    }

    @Test
    void mainDelegatesToSpringApplicationRun() throws Exception {
        ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            mocked.when(() -> SpringApplication.run(eq(App.class))).thenReturn(context);

            App.main(new String[]{"--server.port=0"});

            mocked.verify(() -> SpringApplication.run(eq(App.class)));
        }
    }
}