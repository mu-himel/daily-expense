package app.muhimel.daily_accounts_api.service;

import app.muhimel.daily_accounts_api.dto.MonthlyExpenseResponse;
import app.muhimel.daily_accounts_api.entity.DailyExpense;
import app.muhimel.daily_accounts_api.entity.ItemCost;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.entity.Product;
import app.muhimel.daily_accounts_api.exception.BadRequestException;
import app.muhimel.daily_accounts_api.exception.ConflictException;
import app.muhimel.daily_accounts_api.exception.ResourceNotFoundException;
import app.muhimel.daily_accounts_api.repository.MonthlyExpenseRepository;
import app.muhimel.daily_accounts_api.request.MonthlyExpenseRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.assertj.core.api.Assertions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MonthlyExpenseServiceTest {

    @Mock
    MonthlyExpenseRepository monthlyExpenseRepository;

    @InjectMocks
    MonthlyExpenseService monthlyExpenseService;

    private MonthlyExpense existMonthlyExpense(Integer m, Integer y){
        Product p1 = new Product(1L,"Fish","kg");
        ItemCost itemCost1 = new ItemCost(p1,1d,new BigDecimal(220));
        Product p2 = new Product(1L,"Rice","kg");
        ItemCost itemCost2 = new ItemCost(p1,5d,BigDecimal.valueOf(64));

        DailyExpense dailyExpense1 = new DailyExpense(LocalDate.of(y,m,1));
        dailyExpense1.setItemCostList(List.of(itemCost1,itemCost2));
        MonthlyExpense monthlyExpense = new MonthlyExpense(m,y);
        monthlyExpense.setId(1L);
        monthlyExpense.setDailyExpenseList(List.of(dailyExpense1));
        return monthlyExpense;
    }

    @Test
    void test_ThrowExceptionIfMonthIsNull(){
        assertThatThrownBy(()->monthlyExpenseService.createMonthlyExpense(new MonthlyExpenseRequest(null,2026,new BigDecimal("1000"))))
                .isInstanceOf(BadRequestException.class).extracting("message").isEqualTo("Month is required");
    }

    @Test
    void test_ThrowExceptionIfYearIsNull(){
        assertThatThrownBy(()->monthlyExpenseService.createMonthlyExpense(new MonthlyExpenseRequest(9,null,new BigDecimal("1000"))))
                .isInstanceOf(BadRequestException.class).extracting("message").isEqualTo("Year is required");
    }

    @Test
    void test_ThrowExceptionIfBudgetAmountIsNull(){
        assertThatThrownBy(()->monthlyExpenseService.createMonthlyExpense(new MonthlyExpenseRequest(9,2026,null)))
                .isInstanceOf(BadRequestException.class).extracting("message").isEqualTo("Budget amount is required");
        verifyNoInteractions(monthlyExpenseRepository);
    }

    @Test
    void test_ThrowExceptionIfMonthIsOutOfBoundaryValues(){
        assertThatThrownBy(()->monthlyExpenseService.createMonthlyExpense(new MonthlyExpenseRequest(0,2026,new BigDecimal("1000"))))
                .isInstanceOf(BadRequestException.class).extracting("message").isEqualTo("Month should be within 1-12");
    }

    @Test
    void test_ThrowExceptionIfMonthlyExpenseAlreadyExist(){
        Integer month = 9;
        Integer year = 2026;
        MonthlyExpense monthlyExpense = existMonthlyExpense(month,year);
        when(monthlyExpenseRepository.findByNumberOfMonthAndYear(month,year)).thenReturn(monthlyExpense);
        assertThatThrownBy(()->monthlyExpenseService.createMonthlyExpense(new MonthlyExpenseRequest(month,year,new BigDecimal("1000"))))
                .isInstanceOf(ConflictException.class);
        verify(monthlyExpenseRepository, never()).save(any());
    }

    @Test
    void test_CreateNewMonthlyExpenseIfNotExist(){
            Integer month = 9;
            Integer year = 2026;

            when(monthlyExpenseRepository.findByNumberOfMonthAndYear(month,year)).thenReturn(null);
            when(monthlyExpenseRepository.save(any(MonthlyExpense.class))).thenAnswer((inv)->inv.getArgument(0));
            MonthlyExpenseRequest request = new MonthlyExpenseRequest(month, year, new BigDecimal("5000.50"));
            monthlyExpenseService.createMonthlyExpense(request);
            ArgumentCaptor<MonthlyExpense> captor = ArgumentCaptor.forClass(MonthlyExpense.class);
            verify(monthlyExpenseRepository).save(captor.capture());
            assertThat(captor.getValue().getNumberOfMonth()).isEqualTo(month);
            assertThat(captor.getValue().getYear()).isEqualTo(year);
            assertThat(captor.getValue().getBudgetAmount()).isEqualTo(new BigDecimal("5000.50"));
    }

    @Test
    void test_GetAllMonthlyExpensesByYear(){
        int requestedYear = 2026;
        MonthlyExpense january = new MonthlyExpense(1, requestedYear, new BigDecimal("15000.00"));
        MonthlyExpense february = new MonthlyExpense(2, requestedYear, new BigDecimal("12000.00"));
        when(monthlyExpenseRepository.findByYearOrderByNumberOfMonthDesc(requestedYear)).thenReturn(List.of(february,january));

        List<MonthlyExpenseResponse> result = monthlyExpenseService.getAllMonthlyExpensesByYear(requestedYear);

        Assertions.assertThat(result).hasSize(2);
        Assertions.assertThat(result.get(0).getNumberOfMonth()).isEqualTo(2);
        Assertions.assertThat(result.get(0).getYear()).isEqualTo(requestedYear);
        Assertions.assertThat(result.get(0).getBudgetAmount()).isEqualByComparingTo("12000.00");
        Assertions.assertThat(result.get(1).getNumberOfMonth()).isEqualTo(1);
        Assertions.assertThat(result.get(1).getYear()).isEqualTo(requestedYear);
        Assertions.assertThat(result.get(1).getBudgetAmount()).isEqualByComparingTo("15000.00");
        verify(monthlyExpenseRepository).findByYearOrderByNumberOfMonthDesc(requestedYear);
        verifyNoMoreInteractions(monthlyExpenseRepository);
    }

    @Test
    void test_CreateMonthlyExpenseThrowsWhenIdIsProvided(){
        assertThatThrownBy(()->monthlyExpenseService.createMonthlyExpense(
                new MonthlyExpenseRequest(1L, 9, 2026, new BigDecimal("1000"))))
                .isInstanceOf(BadRequestException.class)
                .extracting("message").isEqualTo("Id must be null while creating monthly expense");
        verifyNoInteractions(monthlyExpenseRepository);
    }

    @Test
    void test_UpdateMonthlyExpenseThrowsWhenIdIsNull(){
        assertThatThrownBy(()->monthlyExpenseService.updateMonthlyExpense(
                new MonthlyExpenseRequest(9, 2026, new BigDecimal("1000"))))
                .isInstanceOf(BadRequestException.class)
                .extracting("message").isEqualTo("Id is required");
        verifyNoInteractions(monthlyExpenseRepository);
    }

    @Test
    void test_UpdateMonthlyExpenseThrowsWhenMonthlyExpenseNotFound(){
        when(monthlyExpenseRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(()->monthlyExpenseService.updateMonthlyExpense(
                new MonthlyExpenseRequest(5L, 9, 2026, new BigDecimal("1000"))))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("message").isEqualTo("Monthly expense not found");
        verify(monthlyExpenseRepository, never()).save(any());
    }

    @Test
    void test_UpdateMonthlyExpenseThrowsConflictWhenAnotherExpenseUsesMonthAndYear(){
        MonthlyExpense existing = new MonthlyExpense(9, 2026, new BigDecimal("1000"));
        existing.setId(5L);
        MonthlyExpense other = existMonthlyExpense(9, 2026);
        when(monthlyExpenseRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(monthlyExpenseRepository.findByNumberOfMonthAndYear(9, 2026)).thenReturn(other);

        assertThatThrownBy(()->monthlyExpenseService.updateMonthlyExpense(
                new MonthlyExpenseRequest(5L, 9, 2026, new BigDecimal("2000"))))
                .isInstanceOf(ConflictException.class)
                .extracting("message").isEqualTo("Monthly Expense Already Exist");
        verify(monthlyExpenseRepository, never()).save(any());
    }

    @Test
    void test_AddItemCostToRunningCostDelegatesToAtomicRepositoryUpdate(){
        monthlyExpenseService.addItemCostToRunningCost(5L, new BigDecimal("440"));

        verify(monthlyExpenseRepository).addToRunningCost(5L, new BigDecimal("440"));
        verify(monthlyExpenseRepository, never()).findById(any());
        verify(monthlyExpenseRepository, never()).save(any());
    }

    @Test
    void test_AdjustRunningCostDelegatesToAtomicRepositoryUpdate(){
        monthlyExpenseService.adjustRunningCost(5L, new BigDecimal("-100"));

        verify(monthlyExpenseRepository).adjustRunningCost(5L, new BigDecimal("-100"));
    }

    @Test
    void test_AdjustRunningCostSkipsMissingIdAndZeroDelta(){
        monthlyExpenseService.adjustRunningCost(null, new BigDecimal("-100"));
        monthlyExpenseService.adjustRunningCost(5L, null);
        monthlyExpenseService.adjustRunningCost(5L, BigDecimal.ZERO);

        verifyNoInteractions(monthlyExpenseRepository);
    }

    @Test
    void test_UpdateMonthlyExpenseUpdatesFields(){
        MonthlyExpense existing = new MonthlyExpense(9, 2026, new BigDecimal("1000"));
        existing.setId(5L);
        when(monthlyExpenseRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(monthlyExpenseRepository.findByNumberOfMonthAndYear(10, 2027)).thenReturn(null);
        when(monthlyExpenseRepository.save(any(MonthlyExpense.class))).thenAnswer((inv)->inv.getArgument(0));

        MonthlyExpense result = monthlyExpenseService.updateMonthlyExpense(
                new MonthlyExpenseRequest(5L, 10, 2027, new BigDecimal("2000.50")));

        assertThat(result.getNumberOfMonth()).isEqualTo(10);
        assertThat(result.getYear()).isEqualTo(2027);
        assertThat(result.getBudgetAmount()).isEqualByComparingTo("2000.50");
        verify(monthlyExpenseRepository).save(existing);
    }
}
