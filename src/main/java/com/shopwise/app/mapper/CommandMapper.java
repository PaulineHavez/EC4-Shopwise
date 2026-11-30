package com.shopwise.app.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.response.CommandResponse;
import com.shopwise.app.entity.Command;

@Mapper(componentModel = "spring", uses = CommandLineMapper.class)
public interface CommandMapper {

    void updateEntity(UpdateCommandRequest dto, @MappingTarget Command entity);

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "merchant.id", target = "merchantId")
    CommandResponse toResponse(Command command);

    List<CommandResponse> toResponseList(List<Command> commands);
}
