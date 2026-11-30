package com.shopwise.app.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopwise.app.dto.request.CreateCommandLineRequest;
import com.shopwise.app.dto.request.UpdateCommandLineRequest;
import com.shopwise.app.dto.response.CommandLineResponse;
import com.shopwise.app.service.CommandLineService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/command-lines")
public class CommandLineController {

    private final CommandLineService commandLineService;

    public CommandLineController(CommandLineService commandLineService) {
        this.commandLineService = commandLineService;
    }

    @PostMapping
    public ResponseEntity<CommandLineResponse> create(@Valid @RequestBody CreateCommandLineRequest request) {
        CommandLineResponse response = commandLineService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommandLineResponse> getById(@PathVariable Long id) {
        CommandLineResponse response = commandLineService.getById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<CommandLineResponse>> getAll() {
        List<CommandLineResponse> commandLines = commandLineService.getAll();
        return ResponseEntity.ok(commandLines);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CommandLineResponse> update(@PathVariable Long id,
            @Valid @RequestBody UpdateCommandLineRequest request) {
        CommandLineResponse response = commandLineService.update(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        commandLineService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
