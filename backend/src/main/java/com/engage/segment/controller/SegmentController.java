package com.engage.segment.controller;

import com.engage.common.api.ApiResponse;
import com.engage.common.api.PageResponse;
import com.engage.segment.dto.CreateSegmentRequest;
import com.engage.segment.dto.SegmentMemberResponse;
import com.engage.segment.dto.SegmentOverviewResponse;
import com.engage.segment.dto.SegmentResponse;
import com.engage.segment.service.SegmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/segments")
@Tag(name = "Segments")
public class SegmentController {

    private final SegmentService segmentService;

    public SegmentController(SegmentService segmentService) {
        this.segmentService = segmentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('segments:read')")
    @Operation(summary = "List active segments")
    public ApiResponse<List<SegmentResponse>> list() {
        return ApiResponse.ok("Segments loaded", segmentService.list());
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('segments:read')")
    @Operation(summary = "Count active segments")
    public ApiResponse<SegmentOverviewResponse> overview() {
        return ApiResponse.ok("Segment overview loaded", segmentService.overview());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('segments:write')")
    @Operation(summary = "Create a segment and evaluate membership from stored profiles and events")
    public ApiResponse<SegmentResponse> create(@Valid @RequestBody CreateSegmentRequest request) {
        return ApiResponse.ok("Segment created", segmentService.create(request));
    }

    @GetMapping("/{segmentId}")
    @PreAuthorize("hasAuthority('segments:read')")
    @Operation(summary = "Load one segment")
    public ApiResponse<SegmentResponse> get(@PathVariable String segmentId) {
        return ApiResponse.ok("Segment loaded", segmentService.get(segmentId));
    }

    @PostMapping("/{segmentId}/evaluate")
    @PreAuthorize("hasAuthority('segments:write')")
    @Operation(summary = "Recompute segment membership from stored data")
    public ApiResponse<SegmentResponse> evaluate(@PathVariable String segmentId) {
        return ApiResponse.ok("Segment evaluated", segmentService.evaluate(segmentId));
    }

    @GetMapping("/{segmentId}/members")
    @PreAuthorize("hasAuthority('segments:read')")
    @Operation(summary = "List customers currently in a segment")
    public ApiResponse<PageResponse<SegmentMemberResponse>> members(
            @PathVariable String segmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok("Segment members loaded", segmentService.members(segmentId, page, size));
    }

    @GetMapping("/{segmentId}/export")
    @PreAuthorize("hasAuthority('segments:read')")
    @Operation(summary = "Export current segment members from stored membership")
    public ApiResponse<java.util.List<SegmentMemberResponse>> export(@PathVariable String segmentId) {
        return ApiResponse.ok("Segment members exported from stored membership", segmentService.members(segmentId, 0, 1000).items());
    }

    @DeleteMapping("/{segmentId}")
    @PreAuthorize("hasAuthority('segments:write')")
    @Operation(summary = "Archive a segment")
    public ApiResponse<Void> archive(@PathVariable String segmentId) {
        segmentService.archive(segmentId);
        return ApiResponse.ok("Segment archived", null);
    }
}
