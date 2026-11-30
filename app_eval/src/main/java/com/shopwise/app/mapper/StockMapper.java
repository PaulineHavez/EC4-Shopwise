package com.shopwise.app.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.shopwise.app.dto.request.CreateStockRequest;
import com.shopwise.app.dto.request.UpdateStockRequest;
import com.shopwise.app.dto.response.StockResponse;
import com.shopwise.app.entity.Stock;

@Mapper(componentModel = "spring")
public interface StockMapper {

    @Mapping(target = "product", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Stock toEntity(CreateStockRequest dto);

    void updateEntity(UpdateStockRequest dto, @MappingTarget Stock entity);

    @Mapping(source = "product.id", target = "productId")
    StockResponse toResponse(Stock stock);

    List<StockResponse> toResponseList(List<Stock> stocks);

}
