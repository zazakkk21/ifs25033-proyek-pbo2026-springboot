package org.delcom.ifs25033springbootkepanitiaan.config;

import org.delcom.ifs25033springbootkepanitiaan.adapter.ai.OpenAiRundownService;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.JdbcAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.JdbcRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.JdbcSeksiRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.SchemaInitializer;
import org.delcom.ifs25033springbootkepanitiaan.adapter.security.BCryptPasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.adapter.security.HmacSessionTokenService;
import org.delcom.ifs25033springbootkepanitiaan.adapter.storage.FileStorage;
import org.delcom.ifs25033springbootkepanitiaan.domain.PasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.domain.SessionTokenService;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAiRundownService;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.ISeksiRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IUserRepository;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AuthUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownAiUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.SeksiUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.UserUseCase;
import org.delcom.ifs25033springbootkepanitiaan.framework.auth.AuthSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;

/**
 * Composition root Spring: merakit dependency antar-layer.
 */
@Configuration
public class AppConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(AppConfig.class);
    static final String SESSION_SECRET_PLACEHOLDER = "isi_session_secret_acak_minimal_32_karakter";

    @Bean
    public ApplicationRunner logDatabaseConfiguration(
            @Value("${spring.datasource.url}") String databaseUrl,
            @Value("${spring.datasource.driver-class-name}") String driver
    ) {
        return args -> LOGGER.info("Database aktif: {} (driver {})", sanitizeDatabaseUrl(databaseUrl), driver);
    }

    static String sanitizeDatabaseUrl(String databaseUrl) {
        int queryStart = databaseUrl.indexOf('?');
        String sanitized = queryStart >= 0 ? databaseUrl.substring(0, queryStart) : databaseUrl;

        int schemeEnd = sanitized.indexOf("://");
        if (schemeEnd < 0) {
            return sanitized;
        }

        int authorityStart = schemeEnd + 3;
        int authorityEnd = sanitized.indexOf('/', authorityStart);
        if (authorityEnd < 0) {
            authorityEnd = sanitized.length();
        }
        int credentialsEnd = sanitized.indexOf('@', authorityStart);
        if (credentialsEnd >= 0 && credentialsEnd < authorityEnd) {
            return sanitized.substring(0, authorityStart) + sanitized.substring(credentialsEnd + 1);
        }
        return sanitized;
    }

    @Bean
    public SchemaReady schemaReady(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new SchemaReady();
    }

    @Bean
    @DependsOn("schemaReady")
    public IUserRepository userRepository(DataSource dataSource) {
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    @DependsOn("schemaReady")
    public IAcaraRepository acaraRepository(DataSource dataSource) {
        return new JdbcAcaraRepository(dataSource);
    }

    @Bean
    @DependsOn("schemaReady")
    public ISeksiRepository seksiRepository(DataSource dataSource) {
        return new JdbcSeksiRepository(dataSource);
    }

    @Bean
    @DependsOn("schemaReady")
    public IRundownItemRepository rundownItemRepository(DataSource dataSource) {
        return new JdbcRundownItemRepository(dataSource);
    }

    @Bean
    public IAiRundownService aiRundownService(
            @Value("${OPENAI_ENDPOINT:}") String endpoint,
            @Value("${OPENAI_KEY:}") String key,
            @Value("${OPENAI_MODEL:}") String model
    ) {
        return new OpenAiRundownService(endpoint, key, model);
    }

    @Bean
    public AcaraUseCase acaraUseCase(IAcaraRepository acaraRepository, IRundownItemRepository itemRepository) {
        return new AcaraUseCase(acaraRepository, itemRepository);
    }

    @Bean
    public SeksiUseCase seksiUseCase(ISeksiRepository seksiRepository, IAcaraRepository acaraRepository) {
        return new SeksiUseCase(seksiRepository, acaraRepository);
    }

    @Bean
    public RundownUseCase rundownUseCase(
            IRundownItemRepository itemRepository,
            ISeksiRepository seksiRepository,
            IAcaraRepository acaraRepository
    ) {
        return new RundownUseCase(itemRepository, seksiRepository, acaraRepository);
    }

    @Bean
    public RundownAiUseCase rundownAiUseCase(
            IAiRundownService aiService,
            IRundownItemRepository itemRepository,
            IAcaraRepository acaraRepository
    ) {
        return new RundownAiUseCase(aiService, itemRepository, acaraRepository);
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new BCryptPasswordHasher();
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository, PasswordHasher passwordHasher) {
        return new AuthUseCase(userRepository, passwordHasher);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository, PasswordHasher passwordHasher) {
        return new UserUseCase(userRepository, passwordHasher);
    }

    @Bean
    public SessionTokenService sessionTokenService(@Value("${app.session-secret:}") String configuredSecret) {
        byte[] secret;
        if (isConfiguredSessionSecret(configuredSecret)) {
            secret = configuredSecret.getBytes(StandardCharsets.UTF_8);
        } else {
            secret = new byte[32];
            new SecureRandom().nextBytes(secret);
            LOGGER.warn("SESSION_SECRET belum diatur atau terlalu pendek; cookie login tidak berlaku setelah restart");
        }
        SessionTokenService service = new HmacSessionTokenService(secret);
        AuthSession.configure(service);
        return service;
    }

    static boolean isConfiguredSessionSecret(String configuredSecret) {
        return configuredSecret != null
                && !configuredSecret.isBlank()
                && configuredSecret.length() >= 32
                && !SESSION_SECRET_PLACEHOLDER.equals(configuredSecret);
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    @Order(1)
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            @Value("${app.root-username:admin}") String rootUsername,
            @Value("${app.root-password:}") String rootPassword
    ) {
        return args -> authUseCase.ensureRootAdmin(rootUsername, rootPassword);
    }

    @Bean
    public Clock applicationClock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    @Order(2)
    public DataSeeder dataSeeder(
            IUserRepository userRepository,
            AcaraUseCase acaraUseCase,
            SeksiUseCase seksiUseCase,
            RundownUseCase rundownUseCase,
            Clock clock,
            @Value("${app.root-username:admin}") String rootUsername
    ) {
        return new DataSeeder(userRepository, acaraUseCase, seksiUseCase, rundownUseCase, clock, rootUsername);
    }

    @Bean
    public WebMvcConfigurer uploadResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                String location = fileStorage.root().toUri().toString();
                if (!location.endsWith("/")) {
                    location = location + "/";
                }
                registry.addResourceHandler("/uploads/**").addResourceLocations(location);
            }
        };
    }

    public record SchemaReady() {
    }
}