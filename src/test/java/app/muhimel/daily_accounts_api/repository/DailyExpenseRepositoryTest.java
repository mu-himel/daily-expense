package app.muhimel.daily_accounts_api.repository;

import app.muhimel.daily_accounts_api.dto.DailyExpenseResponse;
import app.muhimel.daily_accounts_api.dto.ItemCostResponse;
import app.muhimel.daily_accounts_api.entity.DailyExpense;
import app.muhimel.daily_accounts_api.entity.ItemCost;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class DailyExpenseRepositoryTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRE_SQL_CONTAINER = new PostgreSQLContainer("postgres:latest");

    @Autowired
    private DailyExpenseRepository dailyExpenseRepository;

    @Autowired
    private MonthlyExpenseRepository monthlyExpenseRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void test_FindAllByMonthlyExpenseFetchesItemCostsAndProductsInOneQuery() {
        Product fish = productRepository.save(new Product(null, "Test Fish", "Kg"));
        Product rice = productRepository.save(new Product(null, "Test Rice", "Kg"));

        MonthlyExpense monthlyExpense = monthlyExpenseRepository.save(
                new MonthlyExpense(11, 2026, new BigDecimal("10000")));

        DailyExpense dailyExpense = new DailyExpense(LocalDate.of(2026, 11, 1));
        dailyExpense.setMonthlyExpense(monthlyExpense);
        ItemCost fishCost = new ItemCost(fish, 1d, new BigDecimal("220"), dailyExpense);
        fishCost.setExpenseType("REGULAR");
        ItemCost riceCost = new ItemCost(rice, 2d, new BigDecimal("60"), dailyExpense);
        riceCost.setExpenseType("FIXED");
        dailyExpense.setItemCostList(List.of(fishCost, riceCost));
        dailyExpenseRepository.save(dailyExpense);

        entityManager.flush();
        entityManager.clear();

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        long statementsBefore = statistics.getPrepareStatementCount();

        List<DailyExpenseResponse> result = dailyExpenseRepository.findAllByMonthlyExpenseOrderByCurrentDateAsc(monthlyExpense);

        assertThat(result).hasSize(1);
        List<ItemCostResponse> itemCosts = result.get(0).getItemCostList();
        assertThat(itemCosts).hasSize(2);
        assertThat(itemCosts)
                .extracting(ItemCostResponse::getId)
                .as("item costs should stay in the order they were stored")
                .containsExactly(fishCost.getId(), riceCost.getId());
        assertThat(itemCosts)
                .extracting(ItemCostResponse::getQty)
                .containsExactly(1d, 2d);
        assertThat(itemCosts)
                .extracting(itemCost -> itemCost.getItem().getId())
                .containsExactlyInAnyOrder(fish.getId(), rice.getId());
        assertThat(itemCosts)
                .extracting(itemCost -> itemCost.getItem().getName())
                .containsExactlyInAnyOrder("Test Fish", "Test Rice");
        assertThat(itemCosts)
                .extracting(itemCost -> itemCost.getItem().getUnit())
                .containsExactlyInAnyOrder("Kg", "Kg");
        assertThat(itemCosts)
                .extracting(ItemCostResponse::getExpenseType)
                .containsExactlyInAnyOrder("REGULAR", "FIXED");

        long statementsAfter = statistics.getPrepareStatementCount();
        assertThat(statementsAfter - statementsBefore)
                .as("daily expenses, item costs and products should be fetched in a single query")
                .isEqualTo(1);
    }
}
