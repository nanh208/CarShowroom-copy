package com.ares.shop.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Ensures legacy H2 ENUM columns (created before ZALOPAY/ONEPAY were added) are widened to VARCHAR(32).
 */
@Component
public class PaymentSchemaRepair {
    private static final Logger log = LoggerFactory.getLogger(PaymentSchemaRepair.class);
    private final JdbcTemplate jdbc;

    public PaymentSchemaRepair(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostConstruct
    public void repairPaymentMethodColumn() {
        try {
            jdbc.execute("ALTER TABLE orders ALTER COLUMN payment_method VARCHAR(32)");
            log.info("Verified orders.payment_method column is VARCHAR(32)");
        } catch (Exception e) {
            log.debug("orders.payment_method alter skipped: {}", e.getMessage());
        }

        try {
            List<String> constraints = jdbc.queryForList(
                    "SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.CONSTRAINTS " +
                    "WHERE UPPER(TABLE_NAME) = 'ORDERS' AND CONSTRAINT_TYPE = 'CHECK' " +
                    "AND UPPER(CHECK_EXPRESSION) LIKE '%PAYMENT_METHOD%'",
                    String.class
            );
            for (String c : constraints) {
                if (c != null && c.matches("[A-Za-z0-9_]+")) {
                    jdbc.execute("ALTER TABLE orders DROP CONSTRAINT " + c);
                    log.info("Dropped legacy check constraint {} on orders.payment_method", c);
                }
            }
        } catch (Exception ignored) {
            // Non-H2 or already clean
        }
    }
}
