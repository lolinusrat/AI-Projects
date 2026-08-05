package com.enterprise.ai.runtime;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;

/**
 * The Enterprise AI Runtime Service.
 *
 * <p>Deliberately placed in the root {@code com.enterprise.ai.runtime} package so
 * component scanning reaches every module's configuration without an explicit
 * scan list that would need updating each time a module is added — and would be
 * forgotten exactly once, silently disabling a capability.
 *
 * <p>This service is <strong>disposable</strong>. It owns no authoritative
 * state: prompts, policies and model profiles are published to it by the control
 * plane, budgets and approvals live in shared stores, and provider credentials
 * live in the gateway. Losing an instance costs a cache warm-up, so scaling out,
 * rolling a deployment or rebuilding a region is a capacity event rather than a
 * data-recovery one.
 */
@SpringBootApplication
@EnableReactiveMethodSecurity
public class RuntimeServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RuntimeServiceApplication.class, args);
    }
}
