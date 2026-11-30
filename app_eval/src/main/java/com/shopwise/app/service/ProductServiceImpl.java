package com.shopwise.app.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.shopwise.app.dto.request.CreateProductRequest;
import com.shopwise.app.dto.request.UpdateProductRequest;
import com.shopwise.app.dto.response.ProductResponse;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.Stock;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.mapper.ProductMapper;
import com.shopwise.app.repository.MerchantRepository;
import com.shopwise.app.repository.ProductRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class ProductServiceImpl implements ProductService {

	private final ProductRepository productRepository;
	private final ProductMapper productMapper;
	private final MerchantRepository merchantRepository;
	
	public ProductServiceImpl(ProductRepository productRepository, ProductMapper productMapper,
			MerchantRepository merchantRepository) {
		super();
		this.productRepository = productRepository;
		this.productMapper = productMapper;
		this.merchantRepository = merchantRepository;
	}
	
    /** The product always belongs to the logged-in merchant (never taken from the request). */
    public ProductResponse create(CreateProductRequest request, String merchantEmail) {
        Merchant merchant = merchantRepository.findByUserEmail(merchantEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a merchant account can do this: no merchant profile is linked to this user"));

        Product product = productMapper.toEntity(request);
        product.setMerchant(merchant);
        if (product.getStatus() == null) {
            product.setStatus(Product.Status.DISPONIBLE);
        }

        // The stock is mandatory and saved with the product (cascade)
        Stock stock = new Stock();
        stock.setQuantity(request.getStock());
        product.setStock(stock);

        Product saved = productRepository.saveAndFlush(product); // flush so the timestamps are set in the response
        return productMapper.toResponse(saved);
    }

    public ProductResponse getById(UUID id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Product not found: no product with id " + id));
        return productMapper.toResponse(product);
    }

	public List<ProductResponse> getAll() {
	    List<Product> products = productRepository.findAll();
	    return productMapper.toResponseList(products);
	}

    public ProductResponse update(UUID id, UpdateProductRequest request) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Product not found: no product with id " + id));

        productMapper.updateEntity(request, product);

        Product updated = productRepository.saveAndFlush(product); // flush so the timestamps are set in the response
        return productMapper.toResponse(updated);
    }

    public void delete(UUID id) {
        if (!productRepository.existsById(id)) {
            throw new NotFoundException("Product not found: no product with id " + id);
        }
        productRepository.deleteById(id);
    }
	
}
