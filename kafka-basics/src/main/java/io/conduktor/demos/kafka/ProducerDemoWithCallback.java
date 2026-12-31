package io.conduktor.demos.kafka;

import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

public class ProducerDemoWithCallback {
    private static final Logger log = LoggerFactory.getLogger(ProducerDemoWithCallback.class.getSimpleName());

    public static void main(String[] args) {
        log.info("I am Kafka Producer!");

        // create Producer properties
        Properties properties = new Properties();

        // connect to local host (note that this is hosted under docker on my machine)
        properties.setProperty("bootstrap.servers", "127.0.0.1:19092");

        // connect to cdk-gateway - another day...

        // set producer properties
        properties.setProperty("key.serializer", StringSerializer.class.getName());
        properties.setProperty("value.serializer", StringSerializer.class.getName());

        properties.setProperty("batch.size", "400"); // default of 16KB


        // create the Producer
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(properties)) {
            for (int j = 0; j < 10; j++) {
                for (int i = 0; i < 30; i++) {
                    ProducerRecord<String, String> producerRecord = new ProducerRecord<>("demo_java", "hello world " + i);
                    producer.send(producerRecord, new Callback() {
                        @Override
                        public void onCompletion(RecordMetadata recordMetadata, Exception e) {
                            if (e == null) {
                                log.info("Received new metadata. Topic: {}, Partition: {}, Offset: {}, Timestamp: {}",
                                        recordMetadata.topic(), recordMetadata.partition(), recordMetadata.offset(),
                                        recordMetadata.timestamp());
                            } else {
                                log.error("Error while producing", e);
                            }
                        }
                    });
                }

                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("Interrupted while producing demo records", e);
                    break;
                }
            }

            producer.flush();
        }

    }
}
