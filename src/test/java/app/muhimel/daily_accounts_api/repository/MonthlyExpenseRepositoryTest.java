package app.muhimel.daily_accounts_api.repository;

import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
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
import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class MonthlyExpenseRepositoryTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRE_SQL_CONTAINER= new PostgreSQLContainer("postgres:latest");

    @Autowired
    private MonthlyExpenseRepository monthlyExpenseRepository;

    @Test
    void test_FindByNumberOfMonthAndYearAndReturnWithMonthlyExpenseObject() {
        monthlyExpenseRepository.save(new MonthlyExpense(11,2026,new BigDecimal(10000)));
        MonthlyExpense monthlyExpense = monthlyExpenseRepository.findByNumberOfMonthAndYear(11,2026);
        assertThat(monthlyExpense).isNotNull();
        assertThat(monthlyExpense.getYear()).isEqualTo(2026);
        assertThat(monthlyExpense.getNumberOfMonth()).isEqualTo(11);
        assertThat(monthlyExpense.getBudgetAmount()).isEqualTo(new BigDecimal(10000));
    }

    @Test
    void test_FindByYearAndReturnListOfMonthlyExpense() {
        monthlyExpenseRepository.save(new MonthlyExpense(11,2026,new BigDecimal(10000)));
        List<MonthlyExpense> monthlyExpense = monthlyExpenseRepository.findByYearOrderByNumberOfMonthDesc(2026);
        assertThat(monthlyExpense).isNotNull();
        assertThat(monthlyExpense.size()).isEqualTo(1);

        assertThat(monthlyExpense.get(0).getYear()).isEqualTo(2026);
        assertThat(monthlyExpense.get(0).getNumberOfMonth()).isEqualTo(11);
        assertThat(monthlyExpense.get(0).getBudgetAmount()).isEqualTo(new BigDecimal(10000));
    }

    @Test
    void test_DuplicateMonthAndYearIsRejectedByDatabase() {
        monthlyExpenseRepository.saveAndFlush(new MonthlyExpense(12, 2027, new BigDecimal("10000")));

        assertThatThrownBy(() -> monthlyExpenseRepository.saveAndFlush(
                new MonthlyExpense(12, 2027, new BigDecimal("20000"))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void test_AddToRunningCostInitializesNullAndAddsToExistingValue() {
        MonthlyExpense saved = monthlyExpenseRepository.saveAndFlush(
                new MonthlyExpense(10, 2028, new BigDecimal("1000")));

        int firstUpdate = monthlyExpenseRepository.addToRunningCost(saved.getId(), new BigDecimal("440"));
        assertThat(firstUpdate).isEqualTo(1);
        assertThat(monthlyExpenseRepository.findById(saved.getId()).orElseThrow().getRunningCost())
                .isEqualByComparingTo("440");

        int secondUpdate = monthlyExpenseRepository.addToRunningCost(saved.getId(), new BigDecimal("100"));
        assertThat(secondUpdate).isEqualTo(1);
        assertThat(monthlyExpenseRepository.findById(saved.getId()).orElseThrow().getRunningCost())
                .isEqualByComparingTo("540");
    }

    @Test
    void test_AddToRunningCostReturnsZeroWhenMonthlyExpenseDoesNotExist() {
        int updated = monthlyExpenseRepository.addToRunningCost(999999L, new BigDecimal("440"));

        assertThat(updated).isZero();
    }

    @Test
    void test_AdjustRunningCostHandlesNegativeAndPositiveDelta() {
        MonthlyExpense saved = monthlyExpenseRepository.saveAndFlush(
                new MonthlyExpense(11, 2028, new BigDecimal("1000")));

        int add = monthlyExpenseRepository.adjustRunningCost(saved.getId(), new BigDecimal("440"));
        assertThat(add).isEqualTo(1);
        assertThat(monthlyExpenseRepository.findById(saved.getId()).orElseThrow().getRunningCost())
                .isEqualByComparingTo("440");

        int deduct = monthlyExpenseRepository.adjustRunningCost(saved.getId(), new BigDecimal("-100"));
        assertThat(deduct).isEqualTo(1);
        assertThat(monthlyExpenseRepository.findById(saved.getId()).orElseThrow().getRunningCost())
                .isEqualByComparingTo("340");
    }

    @Test
    void test_AdjustRunningCostReturnsZeroWhenMonthlyExpenseDoesNotExist() {
        int updated = monthlyExpenseRepository.adjustRunningCost(999999L, new BigDecimal("-100"));

        assertThat(updated).isZero();
    }
}
