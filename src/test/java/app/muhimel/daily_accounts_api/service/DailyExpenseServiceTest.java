package app.muhimel.daily_accounts_api.service;

import app.muhimel.daily_accounts_api.entity.*;
import app.muhimel.daily_accounts_api.exception.ConflictException;
import app.muhimel.daily_accounts_api.exception.ResourceNotFoundException;
import app.muhimel.daily_accounts_api.repository.DailyExpenseRepository;
import app.muhimel.daily_accounts_api.repository.MonthlyExpenseRepository;
import app.muhimel.daily_accounts_api.repository.ProductRepository;
import app.muhimel.daily_accounts_api.request.DailyExpenseRequest;
import app.muhimel.daily_accounts_api.request.ItemCostRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DailyExpenseServiceTest {

    @Mock
    private DailyExpenseRepository dailyExpenseRepository;

    @InjectMocks
    private DailyExpenseService dailyExpenseService;

    @Mock
    private MonthlyExpenseService monthlyExpenseService;

    @Mock
    private ProductRepository productRepository;

    @Test
    void test_ThrowExceptionWhenMonthlyExpenseRecordNotFound() {
        // extract date to get month and year
        ItemCostRequest itr1 = new ItemCostRequest(1L, 1d, new BigDecimal(220));
        ItemCostRequest itr2 = new ItemCostRequest(2L, 5d, new BigDecimal(60));
        DailyExpenseRequest der = new DailyExpenseRequest("2026-09-01", List.of(itr1, itr2));
        Integer month = der.getCurrentDate().getMonthValue();
        Integer year = der.getCurrentDate().getYear();
        when(monthlyExpenseService.fetchMonthlyExpenseByMonthAndYear(month,year)).thenReturn(Optional.empty());
        assertThatThrownBy(()->dailyExpenseService.createNewDailyExpense(der))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("message")
                .isEqualTo("Sorry Monthly Expense not setup yet for the month and year");;
        verify(dailyExpenseRepository,never()).save(any(DailyExpense.class));
    }

    // create daily expense for a date
    @Test
    void test_CreateNewDailyExpenseForADate(){
        // extract date to get month and year
        ItemCostRequest itr1 = new ItemCostRequest(1L,1d,new BigDecimal(220));
        itr1.setExpenseType("REGULAR");
        ItemCostRequest itr2 = new ItemCostRequest(2L,5d,new BigDecimal(60));
        itr2.setExpenseType("FIXED");
        DailyExpenseRequest der = new DailyExpenseRequest("2026-09-01", List.of(itr1,itr2));
        Integer month = der.getCurrentDate().getMonthValue();
        Integer year = der.getCurrentDate().getYear();
        // find monthly expense record
        MonthlyExpense monthlyExpense = new MonthlyExpense(1L,month,year);
        Product fish = new Product(1L, "Fish", "Kg");
        Product rice = new Product(2L, "Rice", "Kg");
        when(monthlyExpenseService.fetchMonthlyExpenseByMonthAndYear(month,year)).thenReturn(Optional.of(monthlyExpense));
        when(productRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(fish, rice));
        when(dailyExpenseRepository.save(any(DailyExpense.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DailyExpense deSaved = dailyExpenseService.createNewDailyExpense(der);

        assertThat(deSaved).isNotNull();
        assertThat(deSaved.getCurrentDate()).isEqualTo(der.getCurrentDate());
        assertThat(deSaved.getMonthlyExpense()).isEqualTo(monthlyExpense);
        assertThat(deSaved.getItemCostList()).hasSize(2);
        assertThat(deSaved.getItemCostList())
                .extracting(ItemCost::getItem)
                .containsExactly(fish, rice);
        assertThat(deSaved.getItemCostList())
                .extracting(ItemCost::getQty)
                .containsExactly(1d, 5d);
        assertThat(deSaved.getItemCostList())
                .extracting(ItemCost::getTotalPrice)
                .containsExactly(new BigDecimal("220"), new BigDecimal("300"));
        assertThat(deSaved.getItemCostList())
                .extracting(ItemCost::getExpenseType)
                .containsExactly("REGULAR", "FIXED");
        assertThat(deSaved.getItemCostList())
                .allSatisfy(itemCost -> assertThat(itemCost.getDailyExpense()).isSameAs(deSaved));
        assertThat(deSaved.getTotalCost()).isEqualByComparingTo(new BigDecimal("520"));

        ArgumentCaptor<DailyExpense> captor = ArgumentCaptor.forClass(DailyExpense.class);
        verify(dailyExpenseRepository).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(deSaved);
        verify(productRepository).findAllById(Set.of(1L, 2L));
    }

    @Test
    void test_ThrowConflictWhenDuplicateItemInSameDailyExpenseRequest() {
        ItemCostRequest itr1 = new ItemCostRequest(1L, 1d, new BigDecimal(220));
        ItemCostRequest duplicate = new ItemCostRequest(1L, 2d, new BigDecimal(220));
        DailyExpenseRequest der = new DailyExpenseRequest("2026-09-01", List.of(itr1, duplicate));
        Integer month = der.getCurrentDate().getMonthValue();
        Integer year = der.getCurrentDate().getYear();

        when(monthlyExpenseService.fetchMonthlyExpenseByMonthAndYear(month, year))
                .thenReturn(Optional.of(new MonthlyExpense(1L, month, year)));

        assertThatThrownBy(() -> dailyExpenseService.createNewDailyExpense(der))
                .isInstanceOf(ConflictException.class)
                .hasMessage("This item is already added for the date. Update the qty and expense amount instead");
        verifyNoInteractions(productRepository);
        verify(dailyExpenseRepository, never()).save(any(DailyExpense.class));
    }

    @Test
    void test_DeleteExpenseDelegatesToRepository() {
        dailyExpenseService.deleteExpense(42L);

        verify(dailyExpenseRepository).deleteById(42L);
        verifyNoMoreInteractions(dailyExpenseRepository);
    }

    @Test
    void test_ThrowExceptionWhenProductForItemCostNotFound() {
        ItemCostRequest itemCostRequest = new ItemCostRequest(99L, 1d, new BigDecimal("220"));
        DailyExpenseRequest der = new DailyExpenseRequest("2026-09-01", List.of(itemCostRequest));
        Integer month = der.getCurrentDate().getMonthValue();
        Integer year = der.getCurrentDate().getYear();

        when(monthlyExpenseService.fetchMonthlyExpenseByMonthAndYear(month,year))
                .thenReturn(Optional.of(new MonthlyExpense(1L,month,year)));
        when(productRepository.findAllById(Set.of(99L))).thenReturn(List.of());

        assertThatThrownBy(() -> dailyExpenseService.createNewDailyExpense(der))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("message")
                .isEqualTo("Product not found with id: 99");
        verify(dailyExpenseRepository, never()).save(any(DailyExpense.class));
    }
}
