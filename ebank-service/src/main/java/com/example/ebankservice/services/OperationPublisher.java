package com.example.ebankservice.services;

import com.example.ebankservice.model.OperationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

/** Publishes an operation only once it is really in the database. */
@Component
public class OperationPublisher {
    public static final String TOPIC = "account-operations";
    private static final Logger log = LoggerFactory.getLogger(OperationPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper mapper;

    public OperationPublisher(KafkaTemplate<String, String> kafka, JsonMapper mapper) {
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OperationEvent event) {
        // The key keeps the operations of one account in order
        try {
            kafka.send(TOPIC, event.accountId(), mapper.writeValueAsString(event))
                    .whenComplete((ok, error) -> {
                        if (error != null) log.error("Operation {} not sent to Kafka", event.operationId(), error);
                    });
        } catch (RuntimeException e) {
            log.error("Operation {} not sent to Kafka", event.operationId(), e);
        }
    }
}
