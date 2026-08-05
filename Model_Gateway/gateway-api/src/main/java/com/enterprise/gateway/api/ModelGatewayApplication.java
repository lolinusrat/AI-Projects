package com.enterprise.gateway.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The Enterprise AI Model Gateway.
 *
 * <p>The single abstraction layer between the Enterprise AI Runtime Service and
 * every model provider. It is the only component in the platform that holds
 * vendor credentials, speaks a vendor wire format, or knows which concrete
 * model a logical profile resolves to — which means a key rotation, a vendor
 * migration or a model deprecation is one service's change rather than every
 * application's.
 *
 * @see com.enterprise.gateway.api.web.GatewayController the seven endpoints it exposes
 * @see com.enterprise.gateway.api.service.ModelGatewayService the request pipeline
 * @see com.enterprise.gateway.provider.spi.ModelProvider the contract each adapter implements
 */
@SpringBootApplication
public class ModelGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ModelGatewayApplication.class, args);
    }
}
