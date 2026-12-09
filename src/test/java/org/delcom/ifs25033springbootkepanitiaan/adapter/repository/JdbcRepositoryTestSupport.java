package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

abstract class JdbcRepositoryTestSupport {
    protected DataSource dataSource;
    protected int userId;

    @org.junit.jupiter.api.BeforeEach
    void initializeTestDatabase() {
        DriverManagerDataSource source = new DriverManagerDataSource();
        source.setDriverClassName("org.h2.Driver");
        source.setUrl(
                "jdbc:h2:mem:repository_" + UUID.randomUUID().toString().replace("-", "")
                        + ";DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
        );
        source.setUsername("sa");
        source.setPassword("");
        dataSource = source;
        SchemaInitializer.initialize(dataSource);
        userId = new JdbcUserRepository(dataSource)
                .saveNew("repository-test-user", "hash", "Test User", Role.USER)
                .getId();
    }

    protected int createAcara(int ownerId, String name) {
        return new JdbcAcaraRepository(dataSource)
                .save(ownerId, name, java.time.LocalDate.of(2026, 8, 1), "Kampus", "Deskripsi")
                .getId();
    }

    protected static DataSource failingDataSource() throws SQLException {
        DataSource source = mock(DataSource.class);
        when(source.getConnection()).thenThrow(new SQLException("database unavailable"));
        return source;
    }

    protected static DataSource dataSourceWithoutGeneratedKeys() throws SQLException {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet keys = mock(ResultSet.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString(), eq(Statement.RETURN_GENERATED_KEYS))).thenReturn(statement);
        when(statement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(false);
        return source;
    }

    protected static DataSource dataSourceWithResultSetFailures(
            SQLException readFailure,
            SQLException closeFailure
    ) throws SQLException {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet resultSet = mock(ResultSet.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        if (readFailure == null) {
            when(resultSet.next()).thenReturn(false);
        } else {
            when(resultSet.next()).thenThrow(readFailure);
        }
        if (closeFailure != null) {
            doThrow(closeFailure).when(resultSet).close();
        }
        return source;
    }

    protected static DataSource dataSourceWithStatementCloseFailure() throws SQLException {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet resultSet = mock(ResultSet.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);
        doThrow(new SQLException("statement close failed")).when(statement).close();
        return source;
    }

    protected static DataSource dataSourceWithConnectionCloseFailure() throws SQLException {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet resultSet = mock(ResultSet.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);
        doThrow(new SQLException("connection close failed")).when(connection).close();
        return source;
    }
}
