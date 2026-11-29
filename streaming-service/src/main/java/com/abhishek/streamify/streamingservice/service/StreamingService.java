package com.abhishek.streamify.streamingservice.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Service;

import com.abhishek.streamify.streamingservice.dto.StreamingResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

@Service 
@RequiredArgsConstructor 
@Slf4j 
public class StreamingService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final RedisTemplate<String, String> redisTemplate;

    @Value ("${aws.s3.bucket-name}")
    private String bucketName;

    @Value ("${aws.s3.presigned-url-expiration-minutes}")
    private long presignedUrlExpirationMinutes;

    private final static String STREAMING_URL_CACHE_KEY_PREFIX = "streaming:url:";

    public StreamingResponse getStreamingUrl(String movieId, String playListKey) {
        log.info("Generating streaming URL for movieId: {} with playlistKey: {}", movieId, playListKey);
        
        String cacheKey = STREAMING_URL_CACHE_KEY_PREFIX + movieId;
        String cachedUrl = redisTemplate.opsForValue().get(cacheKey);
        
        if(cachedUrl != null) {
            log.info("Returning cached streaming URL for movieId: {}", movieId);
            return new StreamingResponse(movieId, cachedUrl, "1080, 720, 360, 240", presignedUrlExpirationMinutes, LocalDateTime.now().toString());
        }

        log.info("Generating new streaming URL for movieId: {}", movieId);
        
        String presignedUrl = generatePresignedUrl(playListKey);

        redisTemplate.opsForValue()
            .set(cacheKey, presignedUrl, Expiration.seconds(50*60l));
    
        log.info("Generated new streaming URL for movieId: {} and stored in cache", movieId);
        return new StreamingResponse(movieId, presignedUrl, "1080, 720, 360, 240", presignedUrlExpirationMinutes, LocalDateTime.now().toString());
    }

    public String getSignedPlaylist(String movieId, String playlistPath) {
        String basePath = playlistPath.substring(0,
            playlistPath.lastIndexOf('/') + 1
        );
        String m3u8Content = getM3u8ContentFromS3(playlistPath);
        
        String signedContent = replaceM3u8SignedUrls(m3u8Content, basePath);
        return signedContent;
    }

    private String generatePresignedUrl(String playListKey) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
            .bucket(bucketName)
            .key(playListKey)
            .build();

        GetObjectPresignRequest getObjectPresignRequest = GetObjectPresignRequest.builder()
            .signatureDuration(Duration.ofMinutes(presignedUrlExpirationMinutes))
            .getObjectRequest(getObjectRequest)
            .build();

        return s3Presigner.presignGetObject(getObjectPresignRequest)
            .url().toString();
    }
    

    private void invalidateStreamingUrl(String movieId) {
        String cacheKey = STREAMING_URL_CACHE_KEY_PREFIX + movieId;
        redisTemplate.delete(cacheKey);
        log.info("Invalidated streaming URL for movieId: {}", movieId);
    }

    private String replaceM3u8SignedUrls(String m3u8Content, String basePath) {
        StringBuilder sb=new StringBuilder();

        for(String line : m3u8Content.split("\n")) {
            String trimmedLine = line.trim();

            if(trimmedLine.isEmpty() || trimmedLine.startsWith("#")){
                sb.append(line).append("\n");
                continue;
            }

            String fullKey = basePath + trimmedLine;
            String signedUrl = generatePresignedUrl(fullKey);

            sb.append(signedUrl).append("\n");
        }
        return sb.toString();
    }

    private String getM3u8ContentFromS3(String playListPath){
        GetObjectRequest request = GetObjectRequest.builder()
            .bucket(bucketName)
            .key(playListPath)
            .build();
        
        ResponseInputStream<GetObjectResponse> response = 
            s3Client.getObject(request);
        
        return new BufferedReader(new InputStreamReader(response))
            .lines()
            .collect(Collectors.joining("\n"));
    }
}
