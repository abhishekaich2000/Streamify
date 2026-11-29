package com.abhishek.streamify.contentservice.service;

import java.util.Map;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import com.abhishek.streamify.contentservice.model.VideoStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@Slf4j 
@RequiredArgsConstructor 
public class VideoUploadedEncodedEventConsumer {

    private final ContentService contentService;

    @KafkaListener(
        topics = "${kafka.topic.video-uploaded}"
    )
    public void consumeVideoUploadedEncodedEvent(
        @Payload Map<String,Object> payload
    ) {
        String videoId = (String) payload.get("movieId");
        String videoKey = (String) payload.get("videoKey");

        log.info("Consuming video uploaded encoded event for videoId: {}, videoKey: {}", videoId, videoKey);

        contentService.updateVideoKey(videoId, videoKey);
    }

    @KafkaListener(
        topics = "${kafka.topic.video-encoded}"
    )
    public void consumeVideoEncodedEvent(
        @Payload Map<String,Object> payload
    ) {
        String movieId = (String) payload.get("movieId");
        String hlsUrl = (String) payload.get("hlsPlaylistUrl");
        boolean isSuccess = Boolean.TRUE.equals(payload.get("success"));

        if(isSuccess){
            contentService.updateHlsUrl(movieId, hlsUrl);
        }else{
            String errorMessage = (String) payload.get("errorMessage");
            contentService.updateVideoStatus(movieId, VideoStatus.FAILED);
            log.error("Failed to encode video for movieId: {}, error: {}", movieId, errorMessage);
        }
    }
}
