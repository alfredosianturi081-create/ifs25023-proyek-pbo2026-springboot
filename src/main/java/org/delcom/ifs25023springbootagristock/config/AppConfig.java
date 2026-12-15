package org.delcom.ifs25023springbootagristock.config;

import org.delcom.ifs25023springbootagristock.adapter.ai.OpenAiAgriAiService;
import org.delcom.ifs25023springbootagristock.adapter.presenter.AgriPresenter;
import org.delcom.ifs25023springbootagristock.adapter.repository.JdbcAgriInputRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.JdbcAgriMovementRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25023springbootagristock.adapter.repository.SchemaInitializer;
import org.delcom.ifs25023springbootagristock.adapter.security.PasswordHasher;
import org.delcom.ifs25023springbootagristock.adapter.storage.FileStorage;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriAiService;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriInputRepository;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriMovementRepository;
import org.delcom.ifs25023springbootagristock.domain.repository.IPasswordHasher;
import org.delcom.ifs25023springbootagristock.domain.repository.IUserRepository;
import org.delcom.ifs25023springbootagristock.usecase.AgriAiUseCase;
import org.delcom.ifs25023springbootagristock.usecase.AgriStockUseCase;
import org.delcom.ifs25023springbootagristock.usecase.AuthUseCase;
import org.delcom.ifs25023springbootagristock.usecase.UserUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.time.Clock;

/** Composition root: seluruh wiring bean dilakukan di sini, bukan tersebar di view. */
@Configuration
public class AppConfig {

    private static final Logger LOG = LoggerFactory.getLogger(AppConfig.class);
    private static final long DB_CONNECTION_TIMEOUT_MS = 5000;

    @Bean
    public DataSource dataSource(
            @Value("${spring.datasource.url}") String url,
            @Value("${spring.datasource.username}") String username,
            @Value("${spring.datasource.password:}") String password,
            @Value("${app.fallback-database-url}") String fallbackUrl
    ) {
        DataSource dataSource = DataSourceFactory.create(url, username, password, fallbackUrl,
                DB_CONNECTION_TIMEOUT_MS);
        // Skema dibuat sekali di sini sehingga semua repository otomatis bergantung pada DataSource saja.
        SchemaInitializer.initialize(dataSource);
        return dataSource;
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public IPasswordHasher passwordHasher() {
        return new PasswordHasher();
    }

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IAgriInputRepository agriInputRepository(DataSource dataSource) {
        return new JdbcAgriInputRepository(dataSource);
    }

    @Bean
    public IAgriMovementRepository agriMovementRepository(DataSource dataSource) {
        return new JdbcAgriMovementRepository(dataSource);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository, IPasswordHasher passwordHasher) {
        return new AuthUseCase(userRepository, passwordHasher);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository, IPasswordHasher passwordHasher) {
        return new UserUseCase(userRepository, passwordHasher);
    }

    @Bean
    public AgriStockUseCase agriStockUseCase(IAgriInputRepository inputRepository,
                                             IAgriMovementRepository movementRepository, Clock clock) {
        return new AgriStockUseCase(inputRepository, movementRepository, clock);
    }

    @Bean
    public IAgriAiService agriAiService(
            @Value("${app.openai.endpoint:}") String endpoint,
            @Value("${app.openai.key:}") String key,
            @Value("${app.openai.model:}") String model
    ) {
        return new OpenAiAgriAiService(endpoint, key, model);
    }

    @Bean
    public AgriAiUseCase agriAiUseCase(IAgriAiService agriAiService, AgriStockUseCase agriStockUseCase) {
        return new AgriAiUseCase(agriAiService, agriStockUseCase);
    }

    @Bean
    public AgriPresenter agriPresenter() {
        return new AgriPresenter();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            @Value("${app.root-username}") String rootUsername,
            @Value("${app.root-password}") String rootPassword
    ) {
        return args -> {
            if (rootPassword == null || rootPassword.isBlank()) {
                LOG.warn("ROOT_PASSWORD kosong; akun root admin tidak dibuat.");
                return;
            }
            authUseCase.ensureRootAdmin(rootUsername, rootPassword);
        };
    }

    @Bean
    public ApplicationRunner seedSampleInputs(AgriStockUseCase agriStockUseCase) {
        return args -> agriStockUseCase.seedSampleInputsIfEmpty();
    }

    @Bean
    public WebMvcConfigurer uploadsResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                // Pastikan lokasi selalu berakhir dengan satu "/" (folder yang belum ada tidak punya "/" di akhir).
                String uri = fileStorage.getRoot().toUri().toString();
                String location = uri.endsWith("/") ? uri : uri + "/";
                registry.addResourceHandler("/uploads/**").addResourceLocations(location);
            }
        };
    }
}