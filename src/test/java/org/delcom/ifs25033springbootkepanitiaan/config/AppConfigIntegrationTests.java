package org.delcom.ifs25033springbootkepanitiaan.config;

import org.delcom.ifs25033springbootkepanitiaan.adapter.ai.OpenAiRundownService;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.JdbcAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.JdbcRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.JdbcSeksiRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAcaraRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAiRundownService;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IRundownItemRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.ISeksiRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.ITodoRepository;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IUserRepository;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownAiUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.SeksiUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.TodoUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AppConfigIntegrationTests {
    @Autowired
    private ApplicationContext context;

    @Autowired
    private DataSource dataSource;

    @Test
    void createsNewAndExistingBeansAndSeedsAfterSchemaInitialization() throws SQLException {
        assertInstanceOf(JdbcAcaraRepository.class, context.getBean(IAcaraRepository.class));
        assertInstanceOf(JdbcSeksiRepository.class, context.getBean(ISeksiRepository.class));
        assertInstanceOf(JdbcRundownItemRepository.class, context.getBean(IRundownItemRepository.class));
        assertInstanceOf(IAiRundownService.class, context.getBean(IAiRundownService.class));
        assertInstanceOf(OpenAiRundownService.class, context.getBean(IAiRundownService.class));
        assertInstanceOf(AcaraUseCase.class, context.getBean(AcaraUseCase.class));
        assertInstanceOf(SeksiUseCase.class, context.getBean(SeksiUseCase.class));
        assertInstanceOf(RundownUseCase.class, context.getBean(RundownUseCase.class));
        assertInstanceOf(RundownAiUseCase.class, context.getBean(RundownAiUseCase.class));
        assertInstanceOf(DataSeeder.class, context.getBean(DataSeeder.class));
        assertInstanceOf(Clock.class, context.getBean(Clock.class));
        assertInstanceOf(ITodoRepository.class, context.getBean(ITodoRepository.class));
        assertInstanceOf(TodoUseCase.class, context.getBean(TodoUseCase.class));
        assertInstanceOf(IUserRepository.class, context.getBean(IUserRepository.class));
        assertInstanceOf(UserUseCase.class, context.getBean(UserUseCase.class));
        assertEquals(1, context.getBeanNamesForType(AppConfig.SchemaReady.class).length);

        String databaseUrl;
        try (var connection = dataSource.getConnection()) {
            databaseUrl = connection.getMetaData().getURL();
        }
        assertTrue(databaseUrl.startsWith("jdbc:h2:"));
        var admin = context.getBean(IUserRepository.class).findByUsername("admin").orElseThrow();
        assertEquals(3, context.getBean(IAcaraRepository.class).findByUserId(admin.getId()).size());
        assertTrue(context.getBean(ISeksiRepository.class).findByAcaraId(
                context.getBean(IAcaraRepository.class).findByUserId(admin.getId()).getFirst().getId()
        ).size() >= 2);
    }
}
