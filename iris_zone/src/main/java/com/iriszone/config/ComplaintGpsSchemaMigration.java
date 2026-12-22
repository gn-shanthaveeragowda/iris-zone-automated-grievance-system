package com.iriszone.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ComplaintGpsSchemaMigration implements CommandLineRunner {
    private final JdbcTemplate jdbc;

    public ComplaintGpsSchemaMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        List<String> nonNullableGpsColumns = jdbc.query(
                "SELECT COLUMN_NAME FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'complaint' " +
                        "AND COLUMN_NAME IN ('latitude', 'longitude') AND IS_NULLABLE = 'NO'",
                (result, row) -> result.getString("COLUMN_NAME"));
        if (!nonNullableGpsColumns.isEmpty()) {
            jdbc.execute("ALTER TABLE complaint " +
                    "MODIFY COLUMN latitude DOUBLE NULL, " +
                    "MODIFY COLUMN longitude DOUBLE NULL");
        }
    }
}
