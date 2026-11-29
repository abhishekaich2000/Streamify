package com.abhishek.streamify.streamingservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter 
@Setter 
@NoArgsConstructor 
@AllArgsConstructor 
public class StreamingResponse {

    private String movidId;
    private String streamingUrl;    // presigned url of HLS master playlist
    private String quality;
    private Long expiresAt;
    private String createdAt; // in minutes

}
