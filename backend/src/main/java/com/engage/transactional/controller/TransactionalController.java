package com.engage.transactional.controller;

import com.engage.common.api.ApiResponse;
import com.engage.transactional.dto.CreateTransactionalRequest;
import com.engage.transactional.dto.TransactionalMessageResponse;
import com.engage.transactional.dto.TransactionalTriggerResponse;
import com.engage.transactional.service.TransactionalService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/transactional")
@Tag(name = "Transactional")
public class TransactionalController {

    private final TransactionalService transactionalService;

    public TransactionalController(TransactionalService transactionalService) {
        this.transactionalService = transactionalService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('transactional:read')")
    public ApiResponse<List<TransactionalMessageResponse>> list() {
        return ApiResponse.ok("Transactional messages loaded", transactionalService.list());
    }

    @GetMapping("/triggers")
    @PreAuthorize("hasAuthority('transactional:read')")
    public ApiResponse<List<TransactionalTriggerResponse>> triggers() {
        return ApiResponse.ok("Transactional triggers loaded", transactionalService.triggers());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('transactional:write')")
    public ApiResponse<TransactionalMessageResponse> create(@Valid @RequestBody CreateTransactionalRequest request) {
        return ApiResponse.ok("Transactional message created", transactionalService.create(request));
    }

    @PostMapping("/{messageId}/publish")
    @PreAuthorize("hasAuthority('transactional:write')")
    public ApiResponse<TransactionalMessageResponse> publish(@PathVariable String messageId) {
        return ApiResponse.ok(
                "Transactional message published. Matching stored events will create trigger records and send when the channel is ready.",
                transactionalService.publish(messageId)
        );
    }
}
