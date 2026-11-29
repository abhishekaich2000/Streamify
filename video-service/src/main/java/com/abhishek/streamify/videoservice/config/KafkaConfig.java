package com.abhishek.streamify.videoservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration 
public class KafkaConfig {

    @Value("${kafka.topic.video-uploaded}")
    private String videoUploadedTopic;

    @Value("${kafka.topic.video-encoded}")
    private String videoEncodedTopic;

    @Bean 
    public NewTopic videoUploadedTopic() {
        return TopicBuilder.name(videoUploadedTopic)
            .partitions(3)
            .replicas(1)
            .build();
    }

    @Bean 
    public NewTopic videoEncodedTopic() {
        return TopicBuilder.name(videoEncodedTopic)
            .partitions(3)
            .replicas(1)
            .build();
    }
}
