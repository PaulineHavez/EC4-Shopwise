package com.shopwise.app.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopwise.app.dto.request.CreateCommandRequest;
import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.response.CommandResponse;
import com.shopwise.app.service.CommandService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/commands")
public class CommandController {

    private final CommandService commandService;

    public CommandController(CommandService commandService) {
        this.commandService = commandService;
    }

    @PreAuthorize("hasRole('MERCHANT')")
    @PostMapping
    public ResponseEntity<CommandResponse> create(@Valid @RequestBody CreateCommandRequest request,
            Authentication authentication) {
        CommandResponse response = commandService.create(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommandResponse> getById(@PathVariable UUID id) {
        CommandResponse response = commandService.getById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<CommandResponse>> getAll() {
        List<CommandResponse> commands = commandService.getAll();
        return ResponseEntity.ok(commands);
    }

    @PreAuthorize("hasRole('MERCHANT')")
    @PutMapping("/{id}")
    public ResponseEntity<CommandResponse> update(@PathVariable UUID id,
            @Valid @RequestBody UpdateCommandRequest request) {
        CommandResponse response = commandService.update(id, request);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('MERCHANT')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        commandService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
