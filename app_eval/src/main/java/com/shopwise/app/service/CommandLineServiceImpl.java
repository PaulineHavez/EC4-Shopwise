package com.shopwise.app.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.shopwise.app.dto.request.CreateCommandLineRequest;
import com.shopwise.app.dto.request.UpdateCommandLineRequest;
import com.shopwise.app.dto.response.CommandLineResponse;
import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.CommandLine;
import com.shopwise.app.entity.Product;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.mapper.CommandLineMapper;
import com.shopwise.app.repository.CommandLineRepository;
import com.shopwise.app.repository.CommandRepository;
import com.shopwise.app.repository.ProductRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class CommandLineServiceImpl implements CommandLineService {

    private final CommandLineRepository commandLineRepository;
    private final CommandRepository commandRepository;
    private final ProductRepository productRepository;
    private final CommandLineMapper commandLineMapper;

    public CommandLineServiceImpl(CommandLineRepository commandLineRepository, CommandRepository commandRepository,
            ProductRepository productRepository, CommandLineMapper commandLineMapper) {
        this.commandLineRepository = commandLineRepository;
        this.commandRepository = commandRepository;
        this.productRepository = productRepository;
        this.commandLineMapper = commandLineMapper;
    }

    @Override
    public CommandLineResponse create(CreateCommandLineRequest request) {
        Command command = commandRepository.findById(request.getCommandId())
                .orElseThrow(() -> new NotFoundException("Command not found"));
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new NotFoundException("Product not found"));
        if (product.getStatus() == Product.Status.INDISPONIBLE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Product " + product.getId() + " is unavailable and cannot be sold");
        }

        CommandLine commandLine = commandLineMapper.toEntity(request);
        commandLine.setCommand(command);
        commandLine.setProduct(product);

        CommandLine saved = commandLineRepository.save(commandLine);
        return commandLineMapper.toResponse(saved);
    }

    @Override
    public CommandLineResponse getById(Long id) {
        CommandLine commandLine = commandLineRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("CommandLine not found"));
        return commandLineMapper.toResponse(commandLine);
    }

    @Override
    public List<CommandLineResponse> getAll() {
        List<CommandLine> commandLines = commandLineRepository.findAll();
        return commandLineMapper.toResponseList(commandLines);
    }

    @Override
    public CommandLineResponse update(Long id, UpdateCommandLineRequest request) {
        CommandLine commandLine = commandLineRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("CommandLine not found"));
        commandLineMapper.updateEntity(request, commandLine);
        CommandLine updated = commandLineRepository.save(commandLine);
        return commandLineMapper.toResponse(updated);
    }

    @Override
    public void delete(Long id) {
        if (!commandLineRepository.existsById(id)) {
            throw new NotFoundException("CommandLine not found");
        }
        commandLineRepository.deleteById(id);
    }

}
