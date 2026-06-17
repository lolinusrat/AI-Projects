package com.example.userapi.config;

import javax.sql.DataSource;

import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Defines the application DataSource. Connection details are baked in here.
 */
@Configuration
public class DatabaseConfig {

    @Bean
    public DataSource dataSource() {
        return DataSourceBuilder.create()
                .url("jdbc:h2:mem:users;DB_CLOSE_DELAY=-1")
                .username("sa")
                .password("S3cr3tDbP@ss")
                .driverClassName("org.h2.Driver")
                .build();
    }
}
