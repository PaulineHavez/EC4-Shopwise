package com.shopwise.app.command;

import static com.shopwise.app.fixtures.TestData.MERCHANT_EMAIL;
import static com.shopwise.app.fixtures.TestData.createCommandRequest;
import static com.shopwise.app.fixtures.TestData.line;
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
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.shopwise.app.dto.request.CreateCommandRequest;
import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.response.CommandResponse;
import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.User;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.fixtures.TestData;
import com.shopwise.app.mapper.CommandMapper;
import com.shopwise.app.repository.CommandRepository;
import com.shopwise.app.repository.MerchantRepository;
import com.shopwise.app.repository.ProductRepository;
import com.shopwise.app.repository.UserRepository;
import com.shopwise.app.service.CommandServiceImpl;

/** Unit tests of the sales features – no Spring context. */
@ExtendWith(MockitoExtension.class)
class CommandServiceTest {

    @Mock private CommandRepository commandRepository;
    @Mock private UserRepository userRepository;
    @Mock private MerchantRepository merchantRepository;
    @Mock private ProductRepository productRepository;
    @Mock private CommandMapper commandMapper;

    @InjectMocks private CommandServiceImpl commandService;

    private Merchant merchant;
    private User customer;
    private Product shampoo; // available, 10.00 €, 5 in stock
    private Product brush;   // available, 4.50 €, 3 in stock

    @BeforeEach
    void setUp() {
        merchant = TestData.merchant();
        customer = TestData.customer();
        shampoo = TestData.product(merchant, "Shampoo", "10.00", Product.Status.DISPONIBLE, 5);
        brush = TestData.product(merchant, "Brush", "4.50", Product.Status.DISPONIBLE, 3);
    }

    private void givenMerchantAndCustomerExist() {
        when(merchantRepository.findByUserEmail(MERCHANT_EMAIL)).thenReturn(Optional.of(merchant));
        when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
    }

    private void givenProductExists(Product product) {
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));
    }

    private static void assertStatus(Throwable e, HttpStatus status) {
        assertThat(e).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(status);
    }

    // ---------- create ----------

    @Test
    void create_savesSaleComputesTotalAndDecrementsStock() {
        givenMerchantAndCustomerExist();
        givenProductExists(shampoo);
        givenProductExists(brush);
        when(commandRepository.saveAndFlush(any(Command.class))).thenAnswer(inv -> inv.getArgument(0));
        CommandResponse expected = new CommandResponse();
        when(commandMapper.toResponse(any(Command.class))).thenReturn(expected);

        CommandResponse response = commandService.create(
                createCommandRequest(customer, line(shampoo, 2), line(brush, 3)), MERCHANT_EMAIL);

        assertThat(response).isSameAs(expected);
        ArgumentCaptor<Command> captor = ArgumentCaptor.forClass(Command.class);
        verify(commandRepository).saveAndFlush(captor.capture());
        Command saved = captor.getValue();
        assertThat(saved.getMerchant()).isSameAs(merchant);
        assertThat(saved.getUser()).isSameAs(customer);
        assertThat(saved.getTotal()).isEqualByComparingTo("33.50"); // 2 x 10.00 + 3 x 4.50
        assertThat(saved.getLines()).hasSize(2);
        assertThat(saved.getLines().get(0).getProduct()).isSameAs(shampoo);
        assertThat(saved.getLines().get(0).getQuantity()).isEqualTo(2);
        assertThat(saved.getLines().get(0).getProductPrice()).isEqualByComparingTo("10.00");
        assertThat(saved.getLines().get(0).getCommand()).isSameAs(saved);
        assertThat(shampoo.getStock().getQuantity()).isEqualTo(3);
        assertThat(brush.getStock().getQuantity()).isZero();
    }

    @Test
    void create_countsSameProductOnSeveralLinesInTotal() {
        givenMerchantAndCustomerExist();
        givenProductExists(shampoo);

        // 3 + 3 requested on two lines, only 5 in stock
        CreateCommandRequest request = createCommandRequest(customer, line(shampoo, 3), line(shampoo, 3));

        assertThatThrownBy(() -> commandService.create(request, MERCHANT_EMAIL))
                .satisfies(e -> assertStatus(e, HttpStatus.CONFLICT));
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_rejectsInsufficientStock() {
        givenMerchantAndCustomerExist();
        givenProductExists(shampoo);
        CreateCommandRequest request = createCommandRequest(customer, line(shampoo, 6));

        assertThatThrownBy(() -> commandService.create(request, MERCHANT_EMAIL))
                .satisfies(e -> assertStatus(e, HttpStatus.CONFLICT));
        assertThat(shampoo.getStock().getQuantity()).isEqualTo(5);
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_rejectsProductWithoutStock() {
        givenMerchantAndCustomerExist();
        shampoo.setStock(null); // the case under test: the product has no stock
        givenProductExists(shampoo);
        CreateCommandRequest request = createCommandRequest(customer, line(shampoo, 1));

        assertThatThrownBy(() -> commandService.create(request, MERCHANT_EMAIL))
                .satisfies(e -> assertStatus(e, HttpStatus.CONFLICT));
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_rejectsUnavailableProduct() {
        givenMerchantAndCustomerExist();
        shampoo.setStatus(Product.Status.INDISPONIBLE); // the case under test
        givenProductExists(shampoo);
        CreateCommandRequest request = createCommandRequest(customer, line(shampoo, 1));

        assertThatThrownBy(() -> commandService.create(request, MERCHANT_EMAIL))
                .satisfies(e -> assertStatus(e, HttpStatus.CONFLICT));
        assertThat(shampoo.getStock().getQuantity()).isEqualTo(5);
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_rejectsProductOfAnotherMerchant() {
        givenMerchantAndCustomerExist();
        Merchant other = TestData.merchant(TestData.merchantUser(), "98765432100022");
        Product otherShampoo = TestData.product(other, "Shampoo", "10.00", Product.Status.DISPONIBLE, 10);
        givenProductExists(otherShampoo);
        CreateCommandRequest request = createCommandRequest(customer, line(otherShampoo, 1));

        assertThatThrownBy(() -> commandService.create(request, MERCHANT_EMAIL))
                .satisfies(e -> assertStatus(e, HttpStatus.FORBIDDEN));
        assertThat(otherShampoo.getStock().getQuantity()).isEqualTo(10);
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_isForbiddenWhenUserIsNotAMerchant() {
        CreateCommandRequest request = createCommandRequest(customer, line(shampoo, 1));
        when(merchantRepository.findByUserEmail(MERCHANT_EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commandService.create(request, MERCHANT_EMAIL))
                .satisfies(e -> assertStatus(e, HttpStatus.FORBIDDEN));
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_throwsNotFoundForUnknownCustomer() {
        CreateCommandRequest request = createCommandRequest(customer, line(shampoo, 1));
        when(merchantRepository.findByUserEmail(MERCHANT_EMAIL)).thenReturn(Optional.of(merchant));
        when(userRepository.findById(customer.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commandService.create(request, MERCHANT_EMAIL))
                .isInstanceOf(NotFoundException.class);
        verify(commandRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_throwsNotFoundForUnknownProduct() {
        givenMerchantAndCustomerExist();
        when(productRepository.findById(shampoo.getId())).thenReturn(Optional.empty());
        CreateCommandRequest request = createCommandRequest(customer, line(shampoo, 1));

        assertThatThrownBy(() -> commandService.create(request, MERCHANT_EMAIL))
                .isInstanceOf(NotFoundException.class);
        verify(commandRepository, never()).saveAndFlush(any());
    }

    // ---------- read ----------

    @Test
    void getById_returnsSale() {
        Command command = TestData.command(customer, shampoo, 2);
        CommandResponse expected = new CommandResponse();
        when(commandRepository.findById(command.getId())).thenReturn(Optional.of(command));
        when(commandMapper.toResponse(command)).thenReturn(expected);

        assertThat(commandService.getById(command.getId())).isSameAs(expected);
    }

    @Test
    void getById_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        when(commandRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commandService.getById(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void getAll_returnsSalesMostRecentFirst() {
        List<Command> commands = List.of(
                TestData.command(customer, shampoo, 2),
                TestData.command(customer, brush, 1));
        List<CommandResponse> expected = List.of(new CommandResponse(), new CommandResponse());
        Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        when(commandRepository.findAll(sort)).thenReturn(commands);
        when(commandMapper.toResponseList(commands)).thenReturn(expected);

        assertThat(commandService.getAll()).isSameAs(expected);
    }

    // ---------- update ----------

    @Test
    void update_appliesChangesAndSaves() {
        Command command = TestData.command(customer, shampoo, 2);
        UpdateCommandRequest request = TestData.updateCommandRequest();
        CommandResponse expected = new CommandResponse();
        when(commandRepository.findById(command.getId())).thenReturn(Optional.of(command));
        when(commandRepository.saveAndFlush(command)).thenReturn(command);
        when(commandMapper.toResponse(command)).thenReturn(expected);

        assertThat(commandService.update(command.getId(), request)).isSameAs(expected);
        verify(commandMapper).updateEntity(request, command);
        verify(commandRepository).saveAndFlush(command);
    }

    @Test
    void update_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        UpdateCommandRequest request = TestData.updateCommandRequest();
        when(commandRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commandService.update(id, request)).isInstanceOf(NotFoundException.class);
        verify(commandRepository, never()).saveAndFlush(any());
    }

    // ---------- delete ----------

    @Test
    void delete_removesExistingSale() {
        Command command = TestData.command(customer, shampoo, 2);
        when(commandRepository.existsById(command.getId())).thenReturn(true);

        commandService.delete(command.getId());

        verify(commandRepository).deleteById(command.getId());
    }

    @Test
    void delete_throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        when(commandRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> commandService.delete(id)).isInstanceOf(NotFoundException.class);
        verify(commandRepository, never()).deleteById(any());
    }
}
