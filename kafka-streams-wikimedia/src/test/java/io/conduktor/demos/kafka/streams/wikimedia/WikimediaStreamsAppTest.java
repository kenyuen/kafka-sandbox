package io.conduktor.demos.kafka.streams.wikimedia;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TestOutputTopic;
import org.apache.kafka.streams.TopologyTestDriver;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.kstream.Windowed;
import org.apache.kafka.streams.kstream.WindowedSerdes;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WikimediaStreamsAppTest {

    private static final String INPUT_TOPIC = "wikimedia.recentchange";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    void aggregatesBotWebsiteAndTimeWindowCounts() throws Exception {
        Properties properties = new Properties();
        properties.put(StreamsConfig.APPLICATION_ID_CONFIG, "wikimedia-stats-test");
        properties.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:9092");
        properties.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.String().getClass());
        properties.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.String().getClass());

        try (TopologyTestDriver driver = new TopologyTestDriver(WikimediaStreamsApp.buildTopology(), properties)) {
            TestInputTopic<String, String> input = driver.createInputTopic(
                    INPUT_TOPIC, new StringSerializer(), new StringSerializer());
            TestOutputTopic<String, String> botCounts = driver.createOutputTopic(
                    "wikimedia.stats.bots", new StringDeserializer(), new StringDeserializer());
            TestOutputTopic<Windowed<String>, String> websiteCounts = driver.createOutputTopic(
                    "wikimedia.stats.website",
                    WindowedSerdes.timeWindowedSerdeFrom(String.class, Duration.ofMinutes(1).toMillis()).deserializer(),
                    new StringDeserializer());
            TestOutputTopic<Windowed<String>, String> timeWindowCounts = driver.createOutputTopic(
                    "wikimedia.stats.timeseries",
                    WindowedSerdes.timeWindowedSerdeFrom(String.class, Duration.ofSeconds(10).toMillis()).deserializer(),
                    new StringDeserializer());

            input.pipeInput("{\"bot\":true,\"server_name\":\"en.wikipedia.org\"}");
            input.pipeInput("{\"bot\":true,\"server_name\":\"en.wikipedia.org\"}");
            input.pipeInput("{\"bot\":false,\"server_name\":\"en.wikipedia.org\"}");

            List<KeyValue<String, String>> botRecords = botCounts.readKeyValuesToList();
            assertEquals(List.of("bot", "bot", "non-bot"), botRecords.stream().map(record -> record.key).toList());
            assertJsonNumber(botRecords.get(0).value, "bot", 1);
            assertJsonNumber(botRecords.get(1).value, "bot", 2);
            assertJsonNumber(botRecords.get(2).value, "non-bot", 1);

            List<KeyValue<Windowed<String>, String>> websiteRecords = websiteCounts.readKeyValuesToList();
            assertEquals(3, websiteRecords.size());
            for (int i = 0; i < websiteRecords.size(); i++) {
                assertEquals("en.wikipedia.org", websiteRecords.get(i).key.key());
                assertJsonNumber(websiteRecords.get(i).value, "count", i + 1);
            }

            List<KeyValue<Windowed<String>, String>> timeWindowRecords = timeWindowCounts.readKeyValuesToList();
            assertEquals(3, timeWindowRecords.size());
            for (int i = 0; i < timeWindowRecords.size(); i++) {
                assertEquals("key-to-group", timeWindowRecords.get(i).key.key());
                assertJsonNumber(timeWindowRecords.get(i).value, "event_count", i + 1);
            }
        }
    }

    private static void assertJsonNumber(String json, String field, int expected) throws Exception {
        JsonNode value = OBJECT_MAPPER.readTree(json).get(field);
        assertEquals(expected, value.asInt());
    }
}
