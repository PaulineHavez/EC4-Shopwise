package com.shopwise.app.product;

import static com.shopwise.app.fixtures.TestData.MERCHANT_EMAIL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.shopwise.app.dto.request.CreateProductRequest;
import com.shopwise.app.dto.request.UpdateProductRequest;
import com.shopwise.app.dto.response.ProductResponse;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.fixtures.TestData;
import com.shopwise.app.mapper.ProductMapper;
import com.shopwise.app.repository.MerchantRepository;
import com.shopwise.app.repository.ProductRepository;
import com.shopwise.app.service.ProductServiceImpl;

/** Unit tests of the catalog features (products) – no Spring context. */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private ProductMapper productMapper;
    @Mock private MerchantRepository merchantRepository;

    @InjectMocks private ProductServiceImpl productService;

    private Merchant merchant;

    @BeforeEach
    void setUp() {
        merchant = TestData.merchant();
    }

    // ---------- create ----------

    @Test
    void create_savesProductWithMerchantAndStock() {
        CreateProductRequest request = TestData.createProductRequest();
        request.setStatus(Product.Status.INDISPONIBLE);
        Product mapped = TestData.mappedProduct(request);
        ProductResponse expected = new ProductResponse();

        when(merchantRepository.findByUserEmail(MERCHANT_EMAIL)).thenReturn(Optional.of(merchant));
        when(productMapper.toEntity(request)).thenReturn(mapped);
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productMapper.toResponse(any(Product.class))).thenReturn(expected);

        ProductResponse response = productService.create(request, MERCHANT_EMAIL);

        assertThat(response).isSameAs(expected);
        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).saveAndFlush(captor.capture());
        Product saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo(request.getName());
        assertThat(saved.getPrice()).isEqualByComparingTo(request.getPrice());
        assertThat(saved.getMerchant()).isSameAs(merchant);
        assertThat(saved.getStatus()).isEqualTo(Product.Status.INDISPONIBLE);
        assertThat(saved.getStock()).isNotNull();
        assertThat(saved.getStock().getQuantity()).isEqualTo(request.getStock());
        assertThat(saved.getStock().getProduct()).isSameAs(saved);
    }

    @Test
    void create_setsStatusToAvailableWhenNotGiven() {
        CreateProductRequest request = TestData.createProductRequest();
        request.setStatus(null); // status is optional in the request: the case under test
        Product mapped = TestData.mappedProduct(request);

        when(merchantRepository.findByUserEmail(MERCHANT_EMAIL)).thenReturn(Optional.of(merchant));
        when(productMapper.toEntity(request)).thenReturn(mapped);
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        productService.create(request, MERCHANT_EMAIL);

        assertThat(mapped.getStatus()).isEqualTo(Product.Status.DISPONIBLE);
    }

    @Test
    void create_isForbiddenWhenUserIsNotAMerchant() {
        CreateProductRequest request = TestData.createProductRequest();
        when(merchantRepository.findByUserEmail(MERCHANT_EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(request, MERCHANT_EMAIL))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));

        verify(productRepository, never()).saveAndFlush(any());
    }

    // ---------- read ----------

    @Test
    void getById_returnsProduct() {
        Product product = TestData.product(merchant);
        ProductResponse expected = new ProductResponse();
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(expected);

        assertThat(productService.getById(product.getId())).isSameAs(expected);
    }

    @Test
    void getById_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getById(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAll_returnsAllProducts() {
        List<Product> products = List.of(
                TestData.product(merchant),
                TestData.product(merchant, "Brush", "4.50", Product.Status.DISPONIBLE, 3));
        List<ProductResponse> expected = List.of(new ProductResponse(), new ProductResponse());
        when(productRepository.findAll()).thenReturn(products);
        when(productMapper.toResponseList(products)).thenReturn(expected);

        assertThat(productService.getAll()).hasSize(2).isSameAs(expected);
    }

    // ---------- update ----------

    @Test
    void update_appliesChangesAndSaves() {
        Product product = TestData.product(merchant);
        UpdateProductRequest request = TestData.updateProductRequest();
        ProductResponse expected = new ProductResponse();

        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
        when(productRepository.saveAndFlush(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(expected);

        assertThat(productService.update(product.getId(), request)).isSameAs(expected);
        verify(productMapper).updateEntity(request, product);
        verify(productRepository).saveAndFlush(product);
    }

    @Test
    void update_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        UpdateProductRequest request = TestData.updateProductRequest();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(id, request)).isInstanceOf(NotFoundException.class);
        verify(productRepository, never()).saveAndFlush(any());
    }

    // ---------- delete ----------

    @Test
    void delete_removesExistingProduct() {
        Product product = TestData.product(merchant);
        when(productRepository.existsById(product.getId())).thenReturn(true);

        productService.delete(product.getId());

        verify(productRepository).deleteById(product.getId());
    }

    @Test
    void delete_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        when(productRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> productService.delete(id)).isInstanceOf(NotFoundException.class);
        verify(productRepository, never()).deleteById(any());
    }
}
