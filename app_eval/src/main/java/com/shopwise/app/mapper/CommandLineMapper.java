package com.shopwise.app.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.shopwise.app.dto.response.CommandLineResponse;
import com.shopwise.app.entity.CommandLine;

@Mapper(componentModel = "spring")
public interface CommandLineMapper {

    @Mapping(source = "command.id", target = "commandId")
    @Mapping(source = "product.id", target = "productId")
    CommandLineResponse toResponse(CommandLine commandLine);

    List<CommandLineResponse> toResponseList(List<CommandLine> commandLines);

}
