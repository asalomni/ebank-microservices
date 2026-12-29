package com.example.ebankservice;

import com.example.ebankservice.services.OperationPublisher;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {
    @Bean
    NewTopic accountOperations() {
        return TopicBuilder.name(OperationPublisher.TOPIC).partitions(1).replicas(1).build();
    }
}
