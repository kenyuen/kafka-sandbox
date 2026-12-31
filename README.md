# Kafka Learning Sandbox

This repository is a hands-on sandbox for learning Kafka with Java. It collects
small, independent examples of producing and consuming records, handling
consumer groups and offsets, and building a Kafka Streams application. The
examples are for learning and local experimentation, not production deployment.

## How the pieces fit together

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph Inputs["Event Inputs"]
        DemoProducer["Kafka basics producer examples"]
        WikiFeed["Wikimedia recent change feed"]
    end
    subgraph JavaApps["Java Kafka Examples"]
        DemoConsumer["Kafka basics consumer examples"]
        WikiProducer["Wikimedia event producer"]
        Streams["Wikimedia Kafka Streams app"]
    end
    subgraph Kafka["Kafka Topics"]
        Broker["Kafka compatible broker"]
        DemoTopic["demo_java"]
        RecentTopic["wikimedia.recentchange"]
        StatsTopics["Wikimedia stats topics"]
    end

    DemoProducer -->|"publishes records"| Broker
    Broker -->|"stores records"| DemoTopic
    DemoTopic -->|"consumed by"| DemoConsumer
    WikiFeed -->|"server sent events"| WikiProducer
    WikiProducer -->|"publishes JSON events"| Broker
    Broker -->|"stores events"| RecentTopic
    RecentTopic -->|"streamed by"| Streams
    Streams -->|"publishes counts"| StatsTopics
```

The basics examples use `demo_java`. The Wikimedia producer writes events to
`wikimedia.recentchange`; the Streams app reads that topic and writes
`wikimedia.stats.bots`, `wikimedia.stats.website`, and
`wikimedia.stats.timeseries`.

## Learning paths

| Area | What to explore |
| --- | --- |
| [`kafka-basics/`](./kafka-basics/) | Basic producers and consumers, callbacks, message keys, cooperative assignment, graceful shutdown, manual partition assignment and seeking, and rebalance listeners. |
| [`kafka-producer-wikimedia/`](./kafka-producer-wikimedia/) | Read Wikimedia's recent-change event stream and publish the JSON events to Kafka. |
| [`kafka-streams-wikimedia/`](./kafka-streams-wikimedia/) | Consume Wikimedia events and produce bot, website, and time-window counts. |
| [`kafka-schema-registry/`](./kafka-schema-registry/) | Example schema JSON files for exploring schema evolution; this folder is not a Gradle module. |
| [`kafka-consumer-opensearch/`](./kafka-consumer-opensearch/) | OpenSearch API notes. A Kafka-to-OpenSearch consumer is not currently implemented here. |

The root [`settings.gradle`](./settings.gradle) includes the OpenSearch project
name, but that directory currently contains notes rather than a Gradle build or
Java source.

## Local infrastructure

Two Docker Compose setups are provided; use one at a time because they publish
overlapping ports and container names.

- [`docker-compose.yml`](./docker-compose.yml) starts Redpanda, Conduktor
  Console and Gateway, and supporting services. The broker is available to host
  applications at `127.0.0.1:19092`; Conduktor Console is at
  <http://localhost:8080>.
- [`conduktor-platform/docker-compose.yml`](./conduktor-platform/docker-compose.yml)
  starts Kafka with ZooKeeper and Schema Registry. Its external Kafka listener
  is `127.0.0.1:9092`, which matches the Wikimedia producer and Streams examples.

Most `kafka-basics` examples connect to `127.0.0.1:19092`. The hosted-cluster
examples `ConsumerDemoThreads` and `ConsumerDemoRebalanceListener` require
`KAFKA_BOOTSTRAP_SERVERS` and `KAFKA_SASL_JAAS_CONFIG` environment variables.
Keep credentials outside source control and rotate any credentials that have
previously been committed.

## Build and run

- Install JDK 25; the Gradle wrapper is configured for Gradle 9.9.4.
- Build all configured modules with `./gradlew clean build`.
- Run the examples from an IDE by launching the desired Java `main` class after
  starting a compatible broker. The Gradle modules are Java libraries and do
  not currently define application run tasks.

There are no automated test sources in the modules yet, so the build currently
validates compilation and packaging rather than application behavior.
