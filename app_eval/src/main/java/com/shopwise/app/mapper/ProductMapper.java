package com.shopwise.app.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import com.shopwise.app.dto.request.CreateProductRequest;
import com.shopwise.app.dto.request.UpdateProductRequest;
import com.shopwise.app.dto.response.ProductResponse;
import com.shopwise.app.entity.Product;

@Mapper(componentModel = "spring")
public interface ProductMapper {
	
    @Mapping(target = "merchant", ignore = true)
    @Mapping(target = "stock", ignore = true) // built by ProductServiceImpl
    Product toEntity(CreateProductRequest dto);

    @Mapping(target = "merchant", ignore = true)
    @Mapping(target = "stock", ignore = true)
    @Mapping(target = "status", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(UpdateProductRequest dto, @MappingTarget Product entity);

    @Mapping(source = "merchant.id", target = "merchantId")
    @Mapping(source = "stock.quantity", target = "stock")
    ProductResponse toResponse(Product product);
    
    List<ProductResponse> toResponseList(List<Product> products);

}
