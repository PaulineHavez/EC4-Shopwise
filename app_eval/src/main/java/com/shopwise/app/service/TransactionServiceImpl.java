package com.shopwise.app.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.shopwise.app.dto.request.CreateTransactionRequest;
import com.shopwise.app.dto.request.UpdateTransactionRequest;
import com.shopwise.app.dto.response.TransactionResponse;
import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.Transaction;
import com.shopwise.app.entity.User;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.mapper.TransactionMapper;
import com.shopwise.app.repository.CommandRepository;
import com.shopwise.app.repository.TransactionRepository;
import com.shopwise.app.repository.UserRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final CommandRepository commandRepository;
    private final UserRepository userRepository;
    private final TransactionMapper transactionMapper;

    public TransactionServiceImpl(TransactionRepository transactionRepository, CommandRepository commandRepository,
            UserRepository userRepository, TransactionMapper transactionMapper) {
        this.transactionRepository = transactionRepository;
        this.commandRepository = commandRepository;
        this.userRepository = userRepository;
        this.transactionMapper = transactionMapper;
    }

    @Override
    public TransactionResponse create(CreateTransactionRequest request) {
        Command command = commandRepository.findById(request.getCommandId())
                .orElseThrow(() -> new NotFoundException("Command not found"));
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));

        Transaction transaction = transactionMapper.toEntity(request);
        transaction.setCommand(command);
        transaction.setUser(user);

        Transaction saved = transactionRepository.save(transaction);
        return transactionMapper.toResponse(saved);
    }

    @Override
    public TransactionResponse getById(Long id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Transaction not found"));
        return transactionMapper.toResponse(transaction);
    }

    @Override
    public List<TransactionResponse> getAll() {
        List<Transaction> transactions = transactionRepository.findAll();
        return transactionMapper.toResponseList(transactions);
    }

    @Override
    public TransactionResponse update(Long id, UpdateTransactionRequest request) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Transaction not found"));
        transactionMapper.updateEntity(request, transaction);
        Transaction updated = transactionRepository.save(transaction);
        return transactionMapper.toResponse(updated);
    }

    @Override
    public void delete(Long id) {
        if (!transactionRepository.existsById(id)) {
            throw new NotFoundException("Transaction not found");
        }
        transactionRepository.deleteById(id);
    }

}
