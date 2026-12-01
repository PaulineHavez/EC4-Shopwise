package com.shopwise.app.stock;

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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.shopwise.app.dto.request.CreateStockRequest;
import com.shopwise.app.dto.request.UpdateStockRequest;
import com.shopwise.app.dto.response.StockResponse;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.Stock;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.fixtures.TestData;
import com.shopwise.app.mapper.StockMapper;
import com.shopwise.app.repository.ProductRepository;
import com.shopwise.app.repository.StockRepository;
import com.shopwise.app.service.StockServiceImpl;

/** Unit tests of the catalog features (stocks) – no Spring context. */
@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock private StockRepository stockRepository;
    @Mock private ProductRepository productRepository;
    @Mock private StockMapper stockMapper;

    @InjectMocks private StockServiceImpl stockService;

    private Merchant merchant;

    @BeforeEach
    void setUp() {
        merchant = TestData.merchant();
    }

    // ---------- create ----------

    @Test
    void create_savesStockLinkedToProduct() {
        Product product = TestData.product(merchant);
        product.setStock(null); // the case under test: a product that has no stock yet
        CreateStockRequest request = TestData.createStockRequest(product.getId());
        Stock mapped = TestData.mappedStock(request);
        StockResponse expected = new StockResponse();

        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
        when(stockMapper.toEntity(request)).thenReturn(mapped);
        when(stockRepository.saveAndFlush(mapped)).thenReturn(mapped);
        when(stockMapper.toResponse(mapped)).thenReturn(expected);

        assertThat(stockService.create(request)).isSameAs(expected);
        assertThat(mapped.getProduct()).isSameAs(product);
        assertThat(mapped.getQuantity()).isEqualTo(request.getQuantity());
        assertThat(mapped.getAlertThreshold()).isEqualTo(request.getAlertThreshold());
        verify(stockRepository).saveAndFlush(mapped);
    }

    @Test
    void create_throwsNotFoundForUnknownProduct() {
        CreateStockRequest request = TestData.createStockRequest(UUID.randomUUID());
        when(productRepository.findById(request.getProductId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stockService.create(request)).isInstanceOf(NotFoundException.class);
        verify(stockRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_rejectsSecondStockForSameProduct() {
        Product product = TestData.product(merchant); // already has its stock
        CreateStockRequest request = TestData.createStockRequest(product.getId());
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> stockService.create(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(stockRepository, never()).saveAndFlush(any());
    }

    // ---------- read ----------

    @Test
    void getById_returnsStock() {
        Stock stock = TestData.product(merchant).getStock();
        StockResponse expected = new StockResponse();
        when(stockRepository.findById(stock.getId())).thenReturn(Optional.of(stock));
        when(stockMapper.toResponse(stock)).thenReturn(expected);

        assertThat(stockService.getById(stock.getId())).isSameAs(expected);
    }

    @Test
    void getById_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        when(stockRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stockService.getById(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAll_returnsAllStocks() {
        List<Stock> stocks = List.of(
                TestData.product(merchant).getStock(),
                TestData.product(merchant, "Brush", "4.50", Product.Status.DISPONIBLE, 3).getStock());
        List<StockResponse> expected = List.of(new StockResponse(), new StockResponse());
        when(stockRepository.findAll()).thenReturn(stocks);
        when(stockMapper.toResponseList(stocks)).thenReturn(expected);

        assertThat(stockService.getAll()).hasSize(2).isSameAs(expected);
    }

    // ---------- update ----------

    @Test
    void update_appliesChangesAndSaves() {
        Stock stock = TestData.product(merchant).getStock();
        UpdateStockRequest request = TestData.updateStockRequest();
        StockResponse expected = new StockResponse();

        when(stockRepository.findById(stock.getId())).thenReturn(Optional.of(stock));
        when(stockRepository.saveAndFlush(stock)).thenReturn(stock);
        when(stockMapper.toResponse(stock)).thenReturn(expected);

        assertThat(stockService.update(stock.getId(), request)).isSameAs(expected);
        verify(stockMapper).updateEntity(request, stock);
        verify(stockRepository).saveAndFlush(stock);
    }

    @Test
    void update_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        UpdateStockRequest request = TestData.updateStockRequest();
        when(stockRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stockService.update(id, request)).isInstanceOf(NotFoundException.class);
        verify(stockRepository, never()).saveAndFlush(any());
    }

    // ---------- delete ----------

    @Test
    void delete_isRefusedForExistingStock() {
        Stock stock = TestData.product(merchant).getStock();
        when(stockRepository.existsById(stock.getId())).thenReturn(true);

        assertThatThrownBy(() -> stockService.delete(stock.getId()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(stockRepository, never()).deleteById(any());
    }

    @Test
    void delete_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        when(stockRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> stockService.delete(id)).isInstanceOf(NotFoundException.class);
    }
}
