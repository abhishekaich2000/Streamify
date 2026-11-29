package com.abhishek.streamify.streamingservice.controller;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.abhishek.streamify.streamingservice.dto.StreamingResponse;
import com.abhishek.streamify.streamingservice.service.StreamingService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController 
@Slf4j 
@RequiredArgsConstructor 
@RequestMapping ("/api/stream")
public class StreamingController {

    private final StreamingService streamingService;
    
    private final RedisTemplate<String, String> redisTemplate;

    private static final String MASTER_PLAYLIST_KEY_PREFIX = "streaming:playlist:";

    @GetMapping ("/{movieId}")
    public ResponseEntity<StreamingResponse> getStreamingUrl(@PathVariable String movieId) {
        log.info("Received request for streaming URL for movieId: {}", movieId);
        
        String playListKey = redisTemplate.opsForValue()
            .get(MASTER_PLAYLIST_KEY_PREFIX + movieId);
        
        if(playListKey == null) {
            return ResponseEntity.notFound().build();
        }

        StreamingResponse response = streamingService.getStreamingUrl(movieId, playListKey);
        return ResponseEntity.ok(response);
    }

    @GetMapping ("/{movieId}/playlist")
    public ResponseEntity<String> getSingedPlayList(
        @PathVariable String movieId,
        @RequestParam("path") String playlistPath
    ){
        String signedPlaylist = streamingService.getSignedPlaylist(movieId, playlistPath);
        return ResponseEntity.ok()
            .header("Content-Type", "application/x-mpegURL")
            .body(signedPlaylist);
    }
}
