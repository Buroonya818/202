package com.cpt202.backend;

import jakarta.annotation.PostConstruct;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class LegacySchemaPatch {

    private static final Logger log = LoggerFactory.getLogger(LegacySchemaPatch.class);

    private final JdbcTemplate jdbcTemplate;

    public LegacySchemaPatch(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @PostConstruct
    public void patchLegacySchema() {
        applyIfMissing("ACCOUNT", "PASSWORD_HINT_KEYWORD", "alter table account add column password_hint_keyword varchar(255)");
        applyIfMissing("ACCOUNT", "FAILED_LOGIN_ATTEMPTS", "alter table account add column failed_login_attempts integer default 0");
        jdbcTemplate.execute("update account set failed_login_attempts = 0 where failed_login_attempts is null");
        applySilently("alter table account alter column email drop not null", "Ensured ACCOUNT.EMAIL allows null");

        applyIfMissing("SYSTEM_POLICY_SETTINGS", "STUDENT_POPULATION_TARGET", "alter table system_policy_settings add column student_population_target integer default 4000");
        jdbcTemplate.execute("update system_policy_settings set student_population_target = 4000 where student_population_target is null");
    }

    private void applyIfMissing(String tableName, String columnName, String sql) {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from information_schema.columns where upper(table_name) = ? and upper(column_name) = ?",
            Integer.class,
            tableName,
            columnName
        );
        if (count == null || count == 0) {
            jdbcTemplate.execute(sql);
            log.info("Patched legacy schema: added {}.{}", tableName, columnName);
        }
    }

    private void applySilently(String sql, String successMessage) {
        try {
            jdbcTemplate.execute(sql);
            log.info(successMessage);
        } catch (Exception exception) {
            log.debug("Ignored legacy schema patch failure for SQL: {}", sql, exception);
        }
    }
}
