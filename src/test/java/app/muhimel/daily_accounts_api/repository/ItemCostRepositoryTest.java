package app.muhimel.daily_accounts_api.repository;

import app.muhimel.daily_accounts_api.entity.DailyExpense;
import app.muhimel.daily_accounts_api.entity.ItemCost;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.entity.Product;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ItemCostRepositoryTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRE_SQL_CONTAINER = new PostgreSQLContainer("postgres:latest");

    @Autowired
    private ItemCostRepository itemCostRepository;

    @Autowired
    private DailyExpenseRepository dailyExpenseRepository;

    @Autowired
    private MonthlyExpenseRepository monthlyExpenseRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void test_ExistsByDailyExpenseIdAndItemId() {
        Product product = productRepository.save(new Product(null, "Cost Item One", "Kg"));
        DailyExpense dailyExpense = saveDailyExpense(9, 2026, LocalDate.of(2026, 9, 15),
                new ItemCost(product, 1d, new BigDecimal("100")));

        assertThat(itemCostRepository.existsByDailyExpenseIdAndItemId(dailyExpense.getId(), product.getId()))
                .isTrue();
        assertThat(itemCostRepository.existsByDailyExpenseIdAndItemId(dailyExpense.getId(), -1L))
                .isFalse();
    }

    @Test
    void test_ExistsByDailyExpenseIdAndItemIdAndIdNotIgnoresSameItemCost() {
        Product product = productRepository.save(new Product(null, "Cost Item Two", "Kg"));
        DailyExpense dailyExpense = saveDailyExpense(10, 2026, LocalDate.of(2026, 10, 15),
                new ItemCost(product, 1d, new BigDecimal("100")));
        ItemCost storedItemCost = dailyExpense.getItemCostList().get(0);

        assertThat(itemCostRepository.existsByDailyExpenseIdAndItemIdAndIdNot(
                dailyExpense.getId(), product.getId(), storedItemCost.getId())).isFalse();
        assertThat(itemCostRepository.existsByDailyExpenseIdAndItemIdAndIdNot(
                dailyExpense.getId(), product.getId(), -1L)).isTrue();
    }

    @Test
    void test_SameItemCannotBeAddedTwiceToTheSameDailyExpense() {
        Product product = productRepository.save(new Product(null, "Cost Item Three", "Kg"));
        DailyExpense dailyExpense = saveDailyExpense(11, 2026, LocalDate.of(2026, 11, 15),
                new ItemCost(product, 1d, new BigDecimal("100")));

        ItemCost duplicate = new ItemCost(product, 2d, new BigDecimal("150"), dailyExpense);
        dailyExpense.getItemCostList().add(duplicate);

        assertThatThrownBy(() -> dailyExpenseRepository.saveAndFlush(dailyExpense))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private DailyExpense saveDailyExpense(int month, int year, LocalDate date, ItemCost itemCost) {
        MonthlyExpense monthlyExpense = monthlyExpenseRepository.save(
                new MonthlyExpense(month, year, new BigDecimal("10000")));

        DailyExpense dailyExpense = new DailyExpense(date);
        dailyExpense.setMonthlyExpense(monthlyExpense);
        dailyExpense.setItemCostList(new ArrayList<>());
        dailyExpense.getItemCostList().add(itemCost);
        itemCost.setDailyExpense(dailyExpense);
        // setItemCostList recalculates totalCost from unitPrice only; set it again after adding the item.
        dailyExpense.setItemCostList(dailyExpense.getItemCostList());

        DailyExpense saved = dailyExpenseRepository.saveAndFlush(dailyExpense);
        entityManager.clear();
        return saved;
    }
}
