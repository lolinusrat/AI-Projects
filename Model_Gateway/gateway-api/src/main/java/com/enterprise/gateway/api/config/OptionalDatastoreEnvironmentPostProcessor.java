package com.enterprise.gateway.api.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

/**
 * Lets the gateway start without a database.
 *
 * <p>The usage ledger is optional by design: a developer, a test and a
 * small deployment all run perfectly well with it switched off, and
 * {@link com.enterprise.gateway.api.ledger.UsageLedger.NoOp} exists precisely
 * so they can. Spring Boot's R2DBC and JDBC auto-configuration disagrees —
 * having the driver on the classpath is enough for it to demand a connection
 * URL and fail the whole context if none is configured.
 *
 * <p>The classpath cannot be conditional in a single deployable, so the
 * auto-configuration is excluded instead, and only when no URL has been set.
 * Configure {@code spring.r2dbc.url} and everything switches on with no other
 * change.
 *
 * <p>Runs at lowest precedence so that configuration files have already been
 * processed and {@code spring.r2dbc.url} is visible if it was set in one.
 */
public class OptionalDatastoreEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String PROPERTY_SOURCE_NAME = "gateway-optional-datastore";

    private static final List<String> DATABASE_AUTO_CONFIGURATION = List.of(
            "org.springframework.boot.autoconfigure.r2dbc.R2dbcAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.r2dbc.R2dbcDataAutoConfiguration",
            "org.springframework.boot.autoconfigure.r2dbc.R2dbcTransactionManagerAutoConfiguration",
            "org.springframework.boot.actuate.autoconfigure.r2dbc.ConnectionFactoryHealthContributorAutoConfiguration",
            "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration",
            "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration",
            "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (StringUtils.hasText(environment.getProperty("spring.r2dbc.url"))) {
            return;
        }

        List<String> excluded = new ArrayList<>(DATABASE_AUTO_CONFIGURATION);
        String existing = environment.getProperty("spring.autoconfigure.exclude");
        if (StringUtils.hasText(existing)) {
            excluded.add(existing);
        }

        environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME,
                java.util.Map.of("spring.autoconfigure.exclude", String.join(",", excluded))));
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
