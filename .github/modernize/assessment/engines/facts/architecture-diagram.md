# Architecture Diagram

This sandbox is a set of small Java Kafka examples rather than one deployed
application. The diagrams show how the producer, broker, consumer, and stream
processing exercises fit together.

## Application Architecture

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph SourceLayer["Event Sources"]
        aWiki["Wikimedia recent change feed"]
        aDemo["Manual Java demo records"]
    end
    subgraph ProducerLayer["Java Producers"]
        aWikiProducer["Wikimedia event producer"]
        aBasicProducer["Kafka basics producer examples"]
    end
    subgraph BrokerLayer["Kafka Broker and Topics"]
        aBroker["Kafka compatible broker"]
        aDemoTopic["demo_java"]
        aRecentTopic["wikimedia.recentchange"]
        aStatsTopics["Wikimedia stats topics"]
    end
    subgraph ConsumerLayer["Kafka Consumers and Streams"]
        aBasicConsumer["Kafka basics consumer examples"]
        aStreams["Wikimedia Kafka Streams app"]
    end

    aWiki -->|"server sent events"| aWikiProducer
    aWikiProducer -->|"publishes JSON"| aBroker
    aDemo -->|"records"| aBasicProducer
    aBasicProducer -->|"publishes"| aBroker
    aBroker -->|"stores demo records"| aDemoTopic
    aDemoTopic -->|"consumed by"| aBasicConsumer
    aBroker -->|"stores event JSON"| aRecentTopic
    aRecentTopic -->|"consumed by"| aStreams
    aStreams -->|"publishes aggregates"| aStatsTopics
```

### Technology Stack Summary

| Layer | Technology | Version | Purpose |
| --- | --- | --- | --- |
| Language | Java | 25 | Implements the producer, consumer, and stream-processing examples. |
| Build | Gradle wrapper | 9.9.4 | Builds the root project and configured Java modules. |
| Messaging | Apache Kafka clients | 4.2.2 | Produces and consumes records in the basics and Wikimedia producer modules. |
| Stream processing | Kafka Streams | 4.2.2 | Computes counts from Wikimedia change events. |
| JSON | Jackson Databind | 2.18.11 | Reads event JSON and serializes aggregate results. |
| Logging | SLF4J API and Simple backend | 2.0.16 | Provides application logging. |
| Local broker options | Redpanda or Kafka | Compose-defined | Supplies a local Kafka-compatible broker for the demos. |

### Data Storage & External Services

The Java examples use Kafka topics as their message store; they do not use an
application database. The Wikimedia producer reads the public recent-change
event stream. The root Compose stack uses PostgreSQL for Conduktor metadata,
while the alternate `conduktor-platform` stack includes ZooKeeper and Schema
Registry for its local Kafka environment.

### Key Architectural Decisions

- The examples are separated into independent Gradle modules by learning topic.
- The Wikimedia flow separates event ingestion from Kafka Streams aggregation.
- Two local Compose environments are kept for exploring different Kafka stacks.

## Component Relationships

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    subgraph cProducerLayer["Producers"]
        cBasicsProducer["Basics producer demos"]
        cWikiProducer["WikimediaChangesProducer"]
        cHandler["WikimediaChangeHandler"]
    end
    subgraph cMessagingLayer["Kafka Messaging"]
        cBroker["Kafka compatible broker"]
        cRecent["wikimedia.recentchange"]
        cDemo["demo_java"]
        cStats["Wikimedia stats topics"]
    end
    subgraph cConsumerLayer["Consumers and Processing"]
        cBasicsConsumer["Basics consumer demos"]
        cStreamsApp["WikimediaStreamsApp"]
        cBuilders["Bot, website, and time-window processors"]
    end

    cBasicsProducer -->|"writes"| cBroker
    cBroker -->|"routes records"| cDemo
    cDemo -->|"read by"| cBasicsConsumer
    cWikiProducer -->|"uses"| cHandler
    cHandler -->|"publishes events"| cBroker
    cBroker -->|"routes events"| cRecent
    cRecent -->|"read by"| cStreamsApp
    cStreamsApp -->|"builds topology with"| cBuilders
    cBuilders -->|"publishes aggregates"| cStats
```

### Component Inventory

| Component | Layer | Type | Responsibility |
| --- | --- | --- | --- |
| Basics producer demos | Producers | Java examples | Send plain, keyed, or callback-based records to `demo_java`. |
| WikimediaChangesProducer | Producers | Java entry point | Opens the Wikimedia event stream and starts Kafka publication. |
| WikimediaChangeHandler | Producers | Event handler | Converts incoming stream events into Kafka records. |
| Kafka compatible broker | Messaging | Infrastructure | Accepts and retains records for the demo topics. |
| Basics consumer demos | Consumers | Java examples | Demonstrate polling, consumer groups, shutdown, assignment, seeking, and rebalancing. |
| WikimediaStreamsApp | Processing | Java entry point | Defines and starts the Kafka Streams topology. |
| Bot, website, and time-window processors | Processing | Kafka Streams processors | Aggregate Wikimedia event fields and publish count topics. |
