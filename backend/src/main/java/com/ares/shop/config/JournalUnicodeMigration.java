package com.ares.shop.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Locale;

/** Converts existing SQL Server journal columns before the editorial runner reads them. */
@Component
@Order(9)
public class JournalUnicodeMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final DataSource dataSource;

    public JournalUnicodeMigration(JdbcTemplate jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.getMetaData().getDatabaseProductName()
                    .toLowerCase(Locale.ROOT).contains("sql server")) return;
        }
        convert("journal_articles", "title", "220", false);
        convert("journal_articles", "author_name", "120", true);
        convert("journal_articles", "excerpt", "1000", true);
        convert("journal_articles", "content", "max", true);
        convert("journal_comments", "author_name", "120", true);
        convert("journal_comments", "content", "1500", false);
    }

    private void convert(String table, String column, String length, boolean nullable) {
        Integer legacyColumn = jdbc.queryForObject("""
                SELECT COUNT(*) FROM sys.columns
                WHERE object_id = OBJECT_ID(?) AND name = ?
                  AND TYPE_NAME(system_type_id) IN ('varchar', 'text', 'char', 'ntext')
                """, Integer.class, table, column);
        if (legacyColumn != null && legacyColumn == 1) {
            jdbc.execute("ALTER TABLE " + table + " ALTER COLUMN " + column
                    + " NVARCHAR(" + length + ")" + (nullable ? " NULL" : " NOT NULL"));
        }
    }
}
