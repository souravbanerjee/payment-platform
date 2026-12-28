package com.sourav.payments.paymentapi.adapter.out.messaging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.ProducerListener;

@Configuration(proxyBeanMethods = false)
class MessagingConfiguration {

    /**
     * Replaces the default listener, which logs the key and payload of every failed send. Payment data
     * must not be in the log, and the outbox relay already logs the failure.
     */
    @Bean
    ProducerListener<Object, Object> silentProducerListener() {
        return new ProducerListener<>() {
        };
    }
}
