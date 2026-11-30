package com.shopwise.app.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.shopwise.app.dto.request.CreateTransactionRequest;
import com.shopwise.app.dto.request.UpdateTransactionRequest;
import com.shopwise.app.dto.response.TransactionResponse;
import com.shopwise.app.entity.Transaction;

@Mapper(componentModel = "spring")
public interface TransactionMapper {

    @Mapping(target = "command", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "transactionId", ignore = true)
    @Mapping(target = "status", ignore = true)
    Transaction toEntity(CreateTransactionRequest dto);

    void updateEntity(UpdateTransactionRequest dto, @MappingTarget Transaction entity);

    @Mapping(source = "command.id", target = "commandId")
    @Mapping(source = "user.id", target = "userId")
    TransactionResponse toResponse(Transaction transaction);

    List<TransactionResponse> toResponseList(List<Transaction> transactions);

}
