package com.example.dataanalyticsservice;

import com.example.dataanalyticsservice.AnalyticsTopology.AccountTotals;
import com.example.dataanalyticsservice.AnalyticsTopology.DayTotals;
import com.example.dataanalyticsservice.AnalyticsTopology.Report;
import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyWindowStore;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.TreeMap;

@RestController
public class AnalyticsController {
    private final StreamsBuilderFactoryBean streams;

    public AnalyticsController(StreamsBuilderFactoryBean streams) {
        this.streams = streams;
    }

    /** Both dates are included. */
    @GetMapping("/analytics")
    @PreAuthorize("hasRole('ADVISOR')")
    public Report report(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        if (to.isBefore(from)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid period");
        var accounts = new TreeMap<String, Totals>();
        var days = new TreeMap<String, Totals>();
        Totals total = Totals.ZERO;
        // The bounds are the start times of the daily windows
        try (var rows = store().fetchAll(start(from), start(to))) {
            while (rows.hasNext()) {
                var row = rows.next();
                String day = row.key.window().startTime().atZone(ZoneOffset.UTC).toLocalDate().toString();
                accounts.merge(row.key.key(), row.value, Totals::add);
                days.merge(day, row.value, Totals::add);
                total = total.add(row.value);
            }
        } catch (InvalidStateStoreException e) {
            throw notReady();
        }
        return new Report(total,
                accounts.entrySet().stream().map(e -> new AccountTotals(e.getKey(), e.getValue())).toList(),
                days.entrySet().stream().map(e -> new DayTotals(e.getKey(), e.getValue())).toList());
    }

    private ReadOnlyWindowStore<String, Totals> store() {
        KafkaStreams kafkaStreams = streams.getKafkaStreams();
        if (kafkaStreams == null) throw notReady();
        return kafkaStreams.store(StoreQueryParameters.fromNameAndType(
                AnalyticsTopology.STORE, QueryableStoreTypes.<String, Totals>windowStore()));
    }

    private static Instant start(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private static ResponseStatusException notReady() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Statistics are starting");
    }
}
