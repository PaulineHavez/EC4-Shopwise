package com.shopwise.app.commandline;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.shopwise.app.dto.response.CommandLineResponse;
import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.CommandLine;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.User;
import com.shopwise.app.fixtures.TestData;
import com.shopwise.app.mapper.CommandLineMapper;
import com.shopwise.app.mapper.CommandLineMapperImpl;

/**
 * Unit tests of the sale lines – no Spring context.
 * There is no CommandLine service: lines are created by CommandServiceImpl (see CommandServiceTest),
 * attached to their sale by Command.addLine / removeLine and exposed through CommandLineMapper.
 */
class CommandLineTest {

    /** MapStruct implementation, created directly without Spring. */
    private final CommandLineMapper commandLineMapper = new CommandLineMapperImpl();

    private Product shampoo; // 10.00 €
    private Product brush;   // 4.50 €
    private Command command; // 2 x shampoo

    @BeforeEach
    void setUp() {
        Merchant merchant = TestData.merchant();
        User customer = TestData.customer();
        shampoo = TestData.product(merchant, "Shampoo", "10.00", Product.Status.DISPONIBLE, 5);
        brush = TestData.product(merchant, "Brush", "4.50", Product.Status.DISPONIBLE, 3);
        command = TestData.command(customer, shampoo, 2);
    }

    private static CommandLine line(Product product, int quantity) {
        return new CommandLine(UUID.randomUUID(), null, product, quantity, product.getPrice());
    }

    // ---------- Command.addLine / removeLine ----------

    @Test
    void addLine_attachesLineToSale() {
        CommandLine brushLine = line(brush, 3);

        command.addLine(brushLine);

        assertThat(command.getLines()).hasSize(2).contains(brushLine);
        assertThat(brushLine.getCommand()).isSameAs(command);
    }

    @Test
    void removeLine_detachesLineFromSale() {
        CommandLine shampooLine = command.getLines().get(0);

        command.removeLine(shampooLine);

        assertThat(command.getLines()).isEmpty();
        assertThat(shampooLine.getCommand()).isNull();
    }

    @Test
    void line_keepsPriceAtTimeOfSale() {
        CommandLine shampooLine = command.getLines().get(0);

        shampoo.setPrice(new BigDecimal("15.00")); // price changed after the sale

        assertThat(shampooLine.getProductPrice()).isEqualByComparingTo("10.00");
    }

    // ---------- CommandLineMapper ----------

    @Test
    void toResponse_mapsAllFieldsWithSaleAndProductIds() {
        CommandLine shampooLine = command.getLines().get(0);

        CommandLineResponse response = commandLineMapper.toResponse(shampooLine);

        assertThat(response.getId()).isEqualTo(shampooLine.getId());
        assertThat(response.getCommandId()).isEqualTo(command.getId());
        assertThat(response.getProductId()).isEqualTo(shampoo.getId());
        assertThat(response.getQuantity()).isEqualTo(2);
        assertThat(response.getProductPrice()).isEqualByComparingTo("10.00");
    }

    @Test
    void toResponseList_mapsEveryLineInOrder() {
        command.addLine(line(brush, 3));

        List<CommandLineResponse> responses = commandLineMapper.toResponseList(command.getLines());

        assertThat(responses).hasSize(2);
        assertThat(responses).extracting(CommandLineResponse::getProductId)
                .containsExactly(shampoo.getId(), brush.getId());
        assertThat(responses).extracting(CommandLineResponse::getCommandId)
                .containsOnly(command.getId());
    }

    @Test
    void toResponse_returnsNullForNullLine() {
        assertThat(commandLineMapper.toResponse(null)).isNull();
    }
}
