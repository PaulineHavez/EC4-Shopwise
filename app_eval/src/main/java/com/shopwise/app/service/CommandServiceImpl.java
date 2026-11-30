package com.shopwise.app.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.shopwise.app.dto.request.CreateCommandLineItem;
import com.shopwise.app.dto.request.CreateCommandRequest;
import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.response.CommandResponse;
import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.CommandLine;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.Stock;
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
    public CommandResponse create(CreateCommandRequest request, String merchantEmail) {
        // The seller is always the logged-in merchant (never taken from the request)
        Merchant merchant = merchantRepository.findByUserEmail(merchantEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a merchant account can do this: no merchant profile is linked to this user"));
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NotFoundException("Customer not found: no user with id " + request.getUserId()));

        Command command = new Command();
        command.setUser(user);
        command.setMerchant(merchant);

        BigDecimal total = BigDecimal.ZERO;
        for (CreateCommandLineItem item : request.getLines()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new NotFoundException("Product not found: no product with id " + item.getProductId()));

            // A merchant can only sell their own products (the wholesale is rolled back otherwise)
            if (!product.getMerchant().getId().equals(merchant.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Product " + product.getId() + " does not belong to this merchant");
            }

            // An unavailable product cannot be sold
            if (product.getStatus() == Product.Status.INDISPONIBLE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Product " + product.getId() + " is unavailable and cannot be sold");
            }

            // A product can only be sold if enough quantity is in stock.
            // The stock is decremented right away, so the same product on several lines is counted in total.
            Stock stock = product.getStock();
            int available = stock == null ? 0 : stock.getQuantity();
            if (available < item.getQuantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Insufficient stock for product " + product.getId() + ": requested "
                                + item.getQuantity() + ", available " + available);
            }
            stock.setQuantity(available - item.getQuantity());

            CommandLine line = new CommandLine();
            line.setProduct(product);
            line.setQuantity(item.getQuantity());
            line.setProductPrice(product.getPrice());
            command.addLine(line);

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        command.setTotal(total);

        // cascade = ALL on Command.lines : lines are inserted with the command
        Command saved = commandRepository.saveAndFlush(command); // flush so the timestamps are set in the response
        return commandMapper.toResponse(saved);
    }

    @Override
    public CommandResponse getById(UUID id) {
        Command command = commandRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Command not found: no sale with id " + id));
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
    public CommandResponse update(UUID id, UpdateCommandRequest request) {
        Command command = commandRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Command not found: no sale with id " + id));
        commandMapper.updateEntity(request, command);
        Command updated = commandRepository.saveAndFlush(command); // flush so the timestamps are set in the response
        return commandMapper.toResponse(updated);
    }

    @Override
    public void delete(UUID id) {
        if (!commandRepository.existsById(id)) {
            throw new NotFoundException("Command not found: no sale with id " + id);
        }
        commandRepository.deleteById(id);
    }

}
