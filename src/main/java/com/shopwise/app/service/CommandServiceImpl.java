package com.shopwise.app.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.shopwise.app.dto.request.CreateCommandRequest;
import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.response.CommandResponse;
import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.User;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.mapper.CommandMapper;
import com.shopwise.app.repository.CommandRepository;
import com.shopwise.app.repository.MerchantRepository;
import com.shopwise.app.repository.UserRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class CommandServiceImpl implements CommandService {

    private final CommandRepository commandRepository;
    private final UserRepository userRepository;
    private final MerchantRepository merchantRepository;
    private final CommandMapper commandMapper;

    public CommandServiceImpl(CommandRepository commandRepository, UserRepository userRepository,
            MerchantRepository merchantRepository, CommandMapper commandMapper) {
        this.commandRepository = commandRepository;
        this.userRepository = userRepository;
        this.merchantRepository = merchantRepository;
        this.commandMapper = commandMapper;
    }

    @Override
    public CommandResponse create(CreateCommandRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        Merchant merchant = merchantRepository.findById(request.getMerchantId())
                .orElseThrow(() -> new NotFoundException("Merchant not found"));

        Command command = commandMapper.toEntity(request);
        command.setUser(user);
        command.setMerchant(merchant);

        Command saved = commandRepository.save(command);
        return commandMapper.toResponse(saved);
    }

    @Override
    public CommandResponse getById(Long id) {
        Command command = commandRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Command not found"));
        return commandMapper.toResponse(command);
    }

    @Override
    public List<CommandResponse> getAll() {
        List<Command> commands = commandRepository.findAll();
        return commandMapper.toResponseList(commands);
    }

    @Override
    public CommandResponse update(Long id, UpdateCommandRequest request) {
        Command command = commandRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Command not found"));
        commandMapper.updateEntity(request, command);
        Command updated = commandRepository.save(command);
        return commandMapper.toResponse(updated);
    }

    @Override
    public void delete(Long id) {
        if (!commandRepository.existsById(id)) {
            throw new NotFoundException("Command not found");
        }
        commandRepository.deleteById(id);
    }

}
