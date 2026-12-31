package io.conduktor.demos.kafka.advanced;

import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;

public class ConsumerDemoThreads {

    public static void main(String[] args)  {
        ConsumerDemoWorker consumerDemoWorker = new ConsumerDemoWorker();
        new Thread(consumerDemoWorker).start();
        Runtime.getRuntime().addShutdownHook(new Thread(new ConsumerDemoCloser(consumerDemoWorker)));
    }

    private static class ConsumerDemoWorker implements Runnable {

        private static final Logger log = LoggerFactory.getLogger(ConsumerDemoWorker.class);

        private final CountDownLatch initialized = new CountDownLatch(1);
        private final CountDownLatch stopped = new CountDownLatch(1);
        private volatile Consumer<String, String> consumer;

        @Override
        public void run() {
            try {
                final Properties properties = new Properties();
                HostedKafkaConfig.configure(properties);
                properties.setProperty(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
                properties.setProperty(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
                properties.setProperty(ConsumerConfig.GROUP_ID_CONFIG, "my-sixth-application");
                properties.setProperty(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

                try (KafkaConsumer<String, String> activeConsumer = new KafkaConsumer<>(properties)) {
                    consumer = activeConsumer;
                    initialized.countDown();
                    activeConsumer.subscribe(Collections.singleton("demo_java"));
                    while (true) {
                        final ConsumerRecords<String, String> consumerRecords = activeConsumer.poll(Duration.ofMillis(100));
                        for (final ConsumerRecord<String, String> consumerRecord : consumerRecords) {
                            log.info("Received record key='{}', partition={}, offset={}, timestamp={}",
                                    consumerRecord.key(), consumerRecord.partition(), consumerRecord.offset(),
                                    consumerRecord.timestamp());
                        }
                    }
                }
            } catch (WakeupException e) {
                log.info("Consumer poll woke up");
            } finally {
                initialized.countDown();
                stopped.countDown();
            }
        }

        void shutdown() throws InterruptedException {
            initialized.await();
            Consumer<String, String> activeConsumer = consumer;
            if (activeConsumer != null) {
                activeConsumer.wakeup();
            }
            stopped.await();
            log.info("Consumer closed");
        }

    }

    private static class ConsumerDemoCloser implements Runnable {

        private static final Logger log = LoggerFactory.getLogger(ConsumerDemoCloser.class);

        private final ConsumerDemoWorker consumerDemoWorker;

        ConsumerDemoCloser(final ConsumerDemoWorker consumerDemoWorker) {
            this.consumerDemoWorker = consumerDemoWorker;
        }

        @Override
        public void run() {
            try {
                consumerDemoWorker.shutdown();
            } catch (InterruptedException e) {
                log.error("Error shutting down consumer", e);
            }
        }
    }
}