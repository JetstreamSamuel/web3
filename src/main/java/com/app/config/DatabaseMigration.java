package com.app.config;

import com.app.auth.Accounts;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import org.flywaydb.core.Flyway;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.logging.Logger;

@Singleton
@Startup
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class DatabaseMigration {
    private static final Logger LOG = Logger.getLogger(DatabaseMigration.class.getName());

    @Resource(lookup = "java:jboss/datasources/lab3")
    private DataSource dataSource;

    @Inject
    private Accounts accounts;

    @PostConstruct
    public void migrate() {
        var result = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();
        LOG.info("Flyway: применено миграций: " + result.migrationsExecuted);

        try {
            if (Boolean.parseBoolean(System.getenv("POINT_LOCAL_DEMO"))) {
                accounts.seedLocalDemo();
            }
            accounts.seed("user", "USER", "POINT_USER_PASSWORD");
            accounts.seed("admin", "ADMIN", "POINT_ADMIN_PASSWORD");
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось создать начальные учётные записи", e);
        }
    }
}