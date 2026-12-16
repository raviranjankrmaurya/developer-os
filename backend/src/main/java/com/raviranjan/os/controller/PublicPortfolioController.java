package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.portfolio.PortfolioSnapshotDto;
import com.raviranjan.os.service.PortfolioPublishingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * The public read path. Only published snapshots are served; a draft is reachable only with a
 * preview token that belongs to its owner, and preview responses are never cached.
 */
@RestController
@RequestMapping("/api/public/portfolios")
@Tag(name = "Public portfolios", description = "Published portfolio content, no authentication")
public class PublicPortfolioController {

    private final PortfolioPublishingService publishingService;

    public PublicPortfolioController(PortfolioPublishingService publishingService) {
        this.publishingService = publishingService;
    }

    @GetMapping("/{username}")
    @Operation(summary = "Published portfolio for a username")
    public ResponseEntity<ApiResponse<PortfolioSnapshotDto>> published(@PathVariable String username) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .body(ApiResponse.success(publishingService.publishedSnapshot(username)));
    }

    @GetMapping("/{username}/preview")
    @Operation(summary = "Draft portfolio for its owner, with a preview token")
    public ResponseEntity<ApiResponse<PortfolioSnapshotDto>> preview(
            @PathVariable String username,
            @RequestParam(name = "token") String token) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Robots-Tag", "noindex, nofollow")
                .body(ApiResponse.success(publishingService.previewSnapshot(username, token)));
    }

    @GetMapping("/sitemap")
    @Operation(summary = "Usernames with a published portfolio")
    public ResponseEntity<ApiResponse<Map<String, List<String>>>> sitemap() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePublic())
                .body(ApiResponse.success(Map.of("usernames", publishingService.publishedUsernames())));
    }
}
