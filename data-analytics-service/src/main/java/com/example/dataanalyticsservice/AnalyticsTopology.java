package com.example.dataanalyticsservice;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.TimeWindows;
import org.apache.kafka.streams.state.WindowStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.TopicBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** account-operations -> group by account -> one total per day, kept in the local store "daily-totals". */
@Configuration
@EnableKafkaStreams
public class AnalyticsTopology {
    static final String TOPIC = "account-operations";
    static final String STORE = "daily-totals";
    private static final Logger log = LoggerFactory.getLogger(AnalyticsTopology.class);

    private final JsonMapper mapper;

    public AnalyticsTopology(JsonMapper mapper) {
        this.mapper = mapper;
    }

    @Bean
    NewTopic accountOperations() {
        return TopicBuilder.name(TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    KStream<String, String> dailyTotals(StreamsBuilder builder) {
        KStream<String, String> operations = builder.stream(TOPIC,
                Consumed.with(Serdes.String(), Serdes.String()).withTimestampExtractor(this::operationDate));
        operations
                .groupByKey(Grouped.with(Serdes.String(), Serdes.String()))
                // Long grace and retention: last month's operations must still be counted and readable
                .windowedBy(TimeWindows.ofSizeAndGrace(Duration.ofDays(1), Duration.ofDays(400)))
                .aggregate(() -> Totals.ZERO, (accountId, json, totals) -> add(json, totals),
                        Materialized.<String, Totals, WindowStore<Bytes, byte[]>>as(STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(totalsSerde())
                                .withRetention(Duration.ofDays(800)));
        return operations;
    }

    private Totals add(String json, Totals totals) {
        try {
            var event = mapper.readValue(json, OperationEvent.class);
            return totals.add(event.type(), event.amount());
        } catch (RuntimeException e) {
            log.warn("Unreadable operation ignored: {}", json);
            return totals;
        }
    }

    /** The day is the date of the operation, not the moment Kafka received it. */
    private long operationDate(ConsumerRecord<Object, Object> record, long partitionTime) {
        try {
            var event = mapper.readValue((String) record.value(), OperationEvent.class);
            return Instant.parse(event.date()).toEpochMilli();
        } catch (RuntimeException e) {
            return record.timestamp();
        }
    }

    private Serde<Totals> totalsSerde() {
        return Serdes.serdeFrom(
                (topic, totals) -> totals == null ? null : mapper.writeValueAsBytes(totals),
                (topic, bytes) -> bytes == null ? null : mapper.readValue(bytes, Totals.class));
    }

    /** Names used by the dashboard. */
    record AccountTotals(String accountId, Totals totals) {}
    record DayTotals(String date, Totals totals) {}
    record Report(Totals total, List<AccountTotals> accounts, List<DayTotals> days) {}
}
