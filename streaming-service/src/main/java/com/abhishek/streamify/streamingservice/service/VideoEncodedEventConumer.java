package com.abhishek.streamify.streamingservice.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.abhishek.streamify.streamingservice.event.VideoEncodedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@Slf4j 
@RequiredArgsConstructor 
public class VideoEncodedEventConumer {

    private final RedisTemplate<String,String> redisTemplate;

    private static final String MASTER_PLAYLIST_KEY_PREFIX = "streaming:playlist:";

    @KafkaListener (
        topics = "${kafka.topic.video-encoded}",
        groupId = "streaming-service-group"
    )
    public void consumeVideoEncodedEvent(VideoEncodedEvent event){
        log.info("Received video encoded event for movieId: {}", event.getMovieId());

        if(event.isSuccess()){
            String cacheKey = MASTER_PLAYLIST_KEY_PREFIX + event.getMovieId();
            redisTemplate.opsForValue().set(cacheKey, event.getMasterPlaylistKey());
            log.info("Stored master playlist URL for movieId: {} in cache", event.getMovieId());
        }else{
            log.error("Failed to encode video for movieId: {}, error: {}", event.getMovieId(), event.getErrorMessage());
        }
    }
}
