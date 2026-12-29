package com.example.dataanalyticsservice;

import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsTopologyTest {

    @Test
    void addsUpTheOperationsOfEachDayEvenWhenTheyArriveLate() throws Exception {
        var builder = new StreamsBuilder();
        new AnalyticsTopology(JsonMapper.builder().build()).dailyTotals(builder);
        var config = new Properties();
        config.put(StreamsConfig.APPLICATION_ID_CONFIG, "test");
        config.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "not-used:9092");
        config.put(StreamsConfig.STATE_DIR_CONFIG, Files.createTempDirectory("streams").toString());

        try (var driver = new TopologyTestDriver(builder.build(), config)) {
            var topic = driver.createInputTopic(AnalyticsTopology.TOPIC, new StringSerializer(), new StringSerializer());
            topic.pipeInput("ACC-1", event("CREDIT", "100.00", "2026-12-01T09:00:00Z"));
            topic.pipeInput("ACC-1", event("DEBIT", "30.00", "2026-11-14T10:00:00Z")); // late
            topic.pipeInput("ACC-1", event("DEBIT", "12.50", "2026-11-14T18:00:00Z"));
            topic.pipeInput("ACC-1", "not json");

            var store = driver.<String, Totals>getWindowStore(AnalyticsTopology.STORE);
            Totals november = store.fetch("ACC-1", Instant.parse("2026-11-14T00:00:00Z").toEpochMilli());
            assertEquals(2, november.count());
            assertEquals(0, new BigDecimal("42.50").compareTo(november.debits()));
            assertEquals(0, BigDecimal.ZERO.compareTo(november.credits()));
        }
    }

    private static String event(String type, String amount, String date) {
        return "{\"eventId\":\"x\",\"accountId\":\"ACC-1\",\"type\":\"%s\",\"amount\":%s,\"date\":\"%s\"}"
                .formatted(type, amount, date);
    }
}
