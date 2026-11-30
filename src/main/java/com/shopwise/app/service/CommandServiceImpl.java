package com.shopwise.app.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.shopwise.app.dto.request.CreateCommandLineItem;
import com.shopwise.app.dto.request.CreateCommandRequest;
import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.response.CommandResponse;
import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.CommandLine;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.User;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.mapper.CommandMapper;
import com.shopwise.app.repository.CommandRepository;
import com.shopwise.app.repository.MerchantRepository;
import com.shopwise.app.repository.ProductRepository;
import com.shopwise.app.repository.UserRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class CommandServiceImpl implements CommandService {

    private final CommandRepository commandRepository;
    private final UserRepository userRepository;
    private final MerchantRepository merchantRepository;
    private final ProductRepository productRepository;
    private final CommandMapper commandMapper;

    public CommandServiceImpl(CommandRepository commandRepository, UserRepository userRepository,
            MerchantRepository merchantRepository, ProductRepository productRepository,
            CommandMapper commandMapper) {
        this.commandRepository = commandRepository;
        this.userRepository = userRepository;
        this.merchantRepository = merchantRepository;
        this.productRepository = productRepository;
        this.commandMapper = commandMapper;
    }

    @Override
    public CommandResponse create(CreateCommandRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        Merchant merchant = merchantRepository.findById(request.getMerchantId())
                .orElseThrow(() -> new NotFoundException("Merchant not found"));

        Command command = new Command();
        command.setUser(user);
        command.setMerchant(merchant);

        BigDecimal total = BigDecimal.ZERO;
        for (CreateCommandLineItem item : request.getLines()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + item.getProductId()));

            CommandLine line = new CommandLine();
            line.setProduct(product);
            line.setQuantity(item.getQuantity());
            line.setProductPrice(product.getPrice());
            command.addLine(line);

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        command.setTotal(total);

        // cascade = ALL on Command.lines : lines are inserted with the command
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
        // plus récentes en premier ; l'id départage deux ventes créées au même instant
        List<Command> commands = commandRepository.findAll(
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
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
