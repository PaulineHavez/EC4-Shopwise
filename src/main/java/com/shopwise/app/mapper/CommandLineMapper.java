package com.shopwise.app.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.shopwise.app.dto.request.CreateCommandLineRequest;
import com.shopwise.app.dto.request.UpdateCommandLineRequest;
import com.shopwise.app.dto.response.CommandLineResponse;
import com.shopwise.app.entity.CommandLine;

@Mapper(componentModel = "spring")
public interface CommandLineMapper {

    @Mapping(target = "command", ignore = true)
    @Mapping(target = "product", ignore = true)
    CommandLine toEntity(CreateCommandLineRequest dto);

    void updateEntity(UpdateCommandLineRequest dto, @MappingTarget CommandLine entity);

    @Mapping(source = "command.id", target = "commandId")
    @Mapping(source = "product.id", target = "productId")
    CommandLineResponse toResponse(CommandLine commandLine);

    List<CommandLineResponse> toResponseList(List<CommandLine> commandLines);

}
