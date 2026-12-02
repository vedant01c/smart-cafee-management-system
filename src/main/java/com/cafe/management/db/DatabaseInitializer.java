package com.cafe.management.db;

import com.cafe.management.service.DataSeeder;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.sql.Connection;
import java.sql.Statement;

@WebListener
public class DatabaseInitializer implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println(">>> Initializing Cafe Management MySQL Schema via JDBC...");
        try {
            ensureInitialized();
        } catch (Exception e) {
            System.err.println(">>> WARNING: MySQL database initialization deferred: " + e.getMessage());
        }
    }

    public static synchronized void ensureInitialized() throws Exception {
        if (DBConnection.isInitialized()) return;

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE TABLE IF NOT EXISTS tenants (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "slug VARCHAR(100) NOT NULL UNIQUE," +
                    "name VARCHAR(255) NOT NULL," +
                    "logo_url VARCHAR(500)," +
                    "currency VARCHAR(16) NOT NULL DEFAULT '$'," +
                    "tax_rate DOUBLE NOT NULL DEFAULT 5.0," +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP" +
                    ") ENGINE=InnoDB");

            stmt.execute("CREATE TABLE IF NOT EXISTS cafe_tables (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "tenant_id BIGINT NOT NULL," +
                    "table_number VARCHAR(100) NOT NULL," +
                    "seating_capacity INT NOT NULL DEFAULT 4," +
                    "qr_code_token VARCHAR(150) NOT NULL UNIQUE," +
                    "status VARCHAR(32) NOT NULL DEFAULT 'VACANT'," +
                    "UNIQUE KEY uk_tenant_table (tenant_id, table_number)," +
                    "CONSTRAINT fk_table_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB");

            stmt.execute("CREATE TABLE IF NOT EXISTS menu_categories (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "tenant_id BIGINT NOT NULL," +
                    "name VARCHAR(150) NOT NULL," +
                    "display_order INT NOT NULL DEFAULT 0," +
                    "CONSTRAINT fk_category_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB");

            stmt.execute("CREATE TABLE IF NOT EXISTS menu_items (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "tenant_id BIGINT NOT NULL," +
                    "category_id BIGINT," +
                    "name VARCHAR(200) NOT NULL," +
                    "description VARCHAR(1000)," +
                    "price DOUBLE NOT NULL," +
                    "image_url VARCHAR(500)," +
                    "is_available TINYINT(1) NOT NULL DEFAULT 1," +
                    "dietary_type VARCHAR(32) NOT NULL DEFAULT 'REGULAR'," +
                    "CONSTRAINT fk_item_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE," +
                    "CONSTRAINT fk_item_category FOREIGN KEY (category_id) REFERENCES menu_categories(id) ON DELETE SET NULL" +
                    ") ENGINE=InnoDB");

            stmt.execute("CREATE TABLE IF NOT EXISTS orders (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "tenant_id BIGINT NOT NULL," +
                    "table_id BIGINT NOT NULL," +
                    "order_number VARCHAR(64) NOT NULL UNIQUE," +
                    "subtotal DOUBLE NOT NULL DEFAULT 0.0," +
                    "tax_amount DOUBLE NOT NULL DEFAULT 0.0," +
                    "total_amount DOUBLE NOT NULL DEFAULT 0.0," +
                    "status VARCHAR(32) NOT NULL DEFAULT 'PENDING'," +
                    "payment_status VARCHAR(32) NOT NULL DEFAULT 'UNPAID'," +
                    "payment_method VARCHAR(32) NOT NULL DEFAULT 'NONE'," +
                    "customer_notes VARCHAR(1000)," +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                    "CONSTRAINT fk_order_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE," +
                    "CONSTRAINT fk_order_table FOREIGN KEY (table_id) REFERENCES cafe_tables(id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB");

            stmt.execute("CREATE TABLE IF NOT EXISTS order_items (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "order_id BIGINT NOT NULL," +
                    "menu_item_id BIGINT NOT NULL," +
                    "item_name VARCHAR(200) NOT NULL," +
                    "unit_price DOUBLE NOT NULL," +
                    "quantity INT NOT NULL," +
                    "total_price DOUBLE NOT NULL," +
                    "special_instructions VARCHAR(500)," +
                    "CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE," +
                    "CONSTRAINT fk_order_item_menu FOREIGN KEY (menu_item_id) REFERENCES menu_items(id) ON DELETE RESTRICT" +
                    ") ENGINE=InnoDB");

            stmt.execute("CREATE TABLE IF NOT EXISTS bill_splits (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "order_id BIGINT NOT NULL," +
                    "split_type VARCHAR(32) NOT NULL DEFAULT 'EQUAL'," +
                    "share_number INT NOT NULL," +
                    "total_shares INT NOT NULL," +
                    "amount_due DOUBLE NOT NULL," +
                    "amount_paid DOUBLE NOT NULL DEFAULT 0.0," +
                    "payment_status VARCHAR(32) NOT NULL DEFAULT 'PENDING'," +
                    "payment_method VARCHAR(32) NOT NULL DEFAULT 'NONE'," +
                    "CONSTRAINT fk_split_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB");

            new DataSeeder().seedIfEmpty();
            DBConnection.setInitialized(true);
            DBConnection.setInitError(null);
            System.out.println(">>> MySQL JDBC Initialization Successful!");
        } catch (Exception e) {
            DBConnection.setInitError(e.getMessage());
            throw e;
        }
    }
}
