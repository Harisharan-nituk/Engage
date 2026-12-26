package com.engage.tracking.controller;

import com.engage.tracking.service.TrackingService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/track")
public class TrackingController {

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @GetMapping(value = "/open/{token}", produces = MediaType.IMAGE_GIF_VALUE)
    public ResponseEntity<byte[]> open(@PathVariable String token) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.IMAGE_GIF)
                .body(trackingService.recordOpen(token));
    }

    @GetMapping("/click/{token}")
    public ResponseEntity<Void> click(@PathVariable String token) {
        String destination = trackingService.recordClick(token);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(destination)).build();
    }

    @GetMapping(value = "/unsubscribe/{token}", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> unsubscribe(@PathVariable String token) {
        return ResponseEntity.ok(trackingService.recordUnsubscribe(token));
    }
}
