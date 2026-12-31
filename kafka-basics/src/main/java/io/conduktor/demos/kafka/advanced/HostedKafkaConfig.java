package io.conduktor.demos.kafka.advanced;

import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.common.config.SaslConfigs;

import java.util.Properties;

final class HostedKafkaConfig {

    private HostedKafkaConfig() {
    }

    static void configure(Properties properties) {
        properties.setProperty(CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG, requiredEnvironmentVariable("KAFKA_BOOTSTRAP_SERVERS"));
        properties.setProperty(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, "SASL_SSL");
        properties.setProperty(SaslConfigs.SASL_MECHANISM, "PLAIN");
        properties.setProperty(SaslConfigs.SASL_JAAS_CONFIG, requiredEnvironmentVariable("KAFKA_SASL_JAAS_CONFIG"));
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Required environment variable is not set: " + name);
        }
        return value;
    }
}
