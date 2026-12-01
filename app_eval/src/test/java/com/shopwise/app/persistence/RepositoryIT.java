package com.shopwise.app.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;

import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.Stock;
import com.shopwise.app.entity.User;
import com.shopwise.app.repository.CommandRepository;
import com.shopwise.app.repository.MerchantRepository;
import com.shopwise.app.repository.StockRepository;
import com.shopwise.app.repository.UserRepository;
import com.shopwise.app.support.IntegrationTest;

/**
 * Reading data from the database: custom queries of the repositories,
 * mapping of the relations, and constraints enforced by the schema.
 */
class RepositoryIT extends IntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private MerchantRepository merchantRepository;
    @Autowired private StockRepository stockRepository;
    @Autowired private CommandRepository commandRepository;

    // ---------- queries ----------

    @Test
    void findByEmail_returnsTheUserStoredWithThisEmail() {
        User stored = db.customer("jane.doe@shopwise.com");

        assertThat(userRepository.findByEmail("jane.doe@shopwise.com"))
                .get()
                .satisfies(user -> {
                    assertThat(user.getId()).isEqualTo(stored.getId());
                    assertThat(user.getRole()).isEqualTo(User.Role.CUSTOMER);
                    assertThat(user.getCreatedAt()).isNotNull();
                });
        assertThat(userRepository.findByEmail("unknown@shopwise.com")).isEmpty();
        assertThat(userRepository.existsByEmail("jane.doe@shopwise.com")).isTrue();
        assertThat(userRepository.existsByEmail("unknown@shopwise.com")).isFalse();
    }

    @Test
    void findByUserEmail_returnsTheMerchantProfileOfTheUserOnly() {
        Merchant merchant = db.merchant("john.smith@shopwise.com", "12345678900011");
        db.customer("jane.doe@shopwise.com");

        assertThat(merchantRepository.findByUserEmail("john.smith@shopwise.com"))
                .get()
                .extracting(Merchant::getId)
                .isEqualTo(merchant.getId());
        assertThat(merchantRepository.findByUserEmail("jane.doe@shopwise.com")).isEmpty();
    }

    @Test
    void findAllSorted_returnsTheSalesMostRecentFirst() {
        Merchant merchant = db.merchant("john.smith@shopwise.com", "12345678900011");
        User customer = db.customer("jane.doe@shopwise.com");
        Product product = db.product(merchant, "Chaussures running", "100.00", Product.Status.DISPONIBLE, 5);
        Command january = db.sale(customer, product, 1, LocalDateTime.of(2026, 1, 15, 10, 0));
        Command march = db.sale(customer, product, 1, LocalDateTime.of(2026, 3, 15, 10, 0));
        Command february = db.sale(customer, product, 1, LocalDateTime.of(2026, 2, 15, 10, 0));

        List<Command> sales = commandRepository.findAll(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));

        assertThat(sales).extracting(Command::getId)
                .containsExactly(march.getId(), february.getId(), january.getId());
    }

    // ---------- cascades ----------

    @Test
    void savingAProductAlsoSavesItsStock_andSavingASaleAlsoSavesItsLines() {
        Merchant merchant = db.merchant("john.smith@shopwise.com", "12345678900011");
        Product product = db.product(merchant, "Chaussures running", "100.00", Product.Status.DISPONIBLE, 5);
        db.sale(db.customer("jane.doe@shopwise.com"), product, 2, LocalDateTime.of(2026, 1, 15, 10, 0));

        assertThat(db.count("STOCKS")).isEqualTo(1);
        assertThat(db.stockQuantity(product.getId())).isEqualTo(5);
        assertThat(db.count("COMMAND_LINES")).isEqualTo(1);
        assertThat(db.count("USERS")).isEqualTo(2); // the merchant's user account was saved with the merchant
    }

    // ---------- constraints of the schema ----------

    @Test
    void twoUsersCannotHaveTheSameEmail() {
        db.customer("jane.doe@shopwise.com");

        assertThatThrownBy(() -> db.customer("jane.doe@shopwise.com"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(db.count("USERS")).isEqualTo(1);
    }

    @Test
    void aProductCannotHaveTwoStocks() {
        Merchant merchant = db.merchant("john.smith@shopwise.com", "12345678900011");
        Product product = db.product(merchant, "Chaussures running", "100.00", Product.Status.DISPONIBLE, 5);

        assertThatThrownBy(() -> stockRepository.saveAndFlush(new Stock(null, product, 8, 1, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(db.count("STOCKS")).isEqualTo(1);
    }

    @Test
    void twoMerchantsCannotHaveTheSameSiret() {
        db.merchant("john.smith@shopwise.com", "12345678900011");

        assertThatThrownBy(() -> db.merchant("other.merchant@shopwise.com", "12345678900011"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(db.count("MERCHANTS")).isEqualTo(1);
    }
}
