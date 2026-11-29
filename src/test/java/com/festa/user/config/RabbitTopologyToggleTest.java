package com.festa.user.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Declarables;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Con el usuario de RabbitMQ por servicio (festa-infra), user-service no tiene permiso de configure:
 * declarar festa.auth al arrancar cerraría el canal. La declaración se apaga con una propiedad.
 */
class RabbitTopologyToggleTest {

    @Configuration
    @Import(RabbitConfig.class)
    static class Ctx {
        @Bean
        AppProperties props() {
            return new AppProperties(null, null, null, new AppProperties.Rabbit(
                    "festa.user", "user-service.inbox", "user-service.inbox.retry", "user-service.inbox.dlq"));
        }

        @Bean
        org.springframework.amqp.rabbit.connection.ConnectionFactory connectionFactory() {
            return org.mockito.Mockito.mock(org.springframework.amqp.rabbit.connection.ConnectionFactory.class);
        }
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(Ctx.class);

    @Test
    void por_defecto_declara_la_topologia() {
        runner.run(ctx -> assertThat(ctx).hasSingleBean(Declarables.class));
    }

    @Test
    void con_declare_topology_false_no_declara_nada() {
        runner.withPropertyValues("festa.user.rabbit.declare-topology=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(Declarables.class));
    }
}
