package com.shopwise.app.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.shopwise.app.dto.request.CreateMerchantRequest;
import com.shopwise.app.dto.request.UpdateMerchantRequest;
import com.shopwise.app.dto.response.MerchantResponse;
import com.shopwise.app.entity.Merchant;

@Mapper(componentModel = "spring")
public interface MerchantMapper {

    @Mapping(target = "user", ignore = true)
    Merchant toEntity(CreateMerchantRequest dto);

    void updateEntity(UpdateMerchantRequest dto, @MappingTarget Merchant entity);

    @Mapping(source = "user.id", target = "userId")
    MerchantResponse toResponse(Merchant merchant);

    List<MerchantResponse> toResponseList(List<Merchant> merchants);

}
