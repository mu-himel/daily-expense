package app.muhimel.daily_accounts_api.service;

import app.muhimel.daily_accounts_api.entity.DailyExpense;
import app.muhimel.daily_accounts_api.entity.ItemCost;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.entity.Product;
import app.muhimel.daily_accounts_api.exception.ConflictException;
import app.muhimel.daily_accounts_api.exception.ResourceNotFoundException;
import app.muhimel.daily_accounts_api.repository.DailyExpenseRepository;
import app.muhimel.daily_accounts_api.repository.ItemCostRepository;
import app.muhimel.daily_accounts_api.repository.ProductRepository;
import app.muhimel.daily_accounts_api.request.ItemCostRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ItemCostServiceTest {

    @Mock
    private ItemCostRepository itemCostRepository;

    @Mock
    private DailyExpenseRepository dailyExpenseRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private MonthlyExpenseService monthlyExpenseService;

    @InjectMocks
    private ItemCostService itemCostService;


    // add new item cost entry to an existing daily expense
    @Test
    void test_AddNewItemCostToAnExistingDailyExpense(){
        ItemCostRequest itr1 = new ItemCostRequest(1L,1d,new BigDecimal(220), 1L);
        itr1.setExpenseType("REGULAR");
        DailyExpense dailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"),new BigDecimal(520));
        Product product = new Product(3L, "Egg", "Pcs");
        ItemCost itemSaved = new ItemCost(product, itr1.getQty(), itr1.getUnitPrice(), dailyExpense);
        itemSaved.setExpenseType(itr1.getExpenseType());
        when(dailyExpenseRepository.findById(itr1.getDailyExpenseId())).thenReturn(
                Optional.of(dailyExpense));
        when(productRepository.findById(itr1.getItemId())).thenReturn(Optional.of(product));
        when(itemCostRepository.save(any(ItemCost.class))).thenReturn(itemSaved);
        ItemCost itemCost = itemCostService.addNewItemCost(itr1);
        assertThat(itemCost.getItem().getId()).isEqualTo(3L);
        ArgumentCaptor<ItemCost> captor = ArgumentCaptor.forClass(ItemCost.class);
        verify(itemCostRepository).save(captor.capture());
        assertThat(captor.getValue().getExpenseType()).isEqualTo("REGULAR");
        verifyNoInteractions(monthlyExpenseService);
    }

    @Test
    void test_AddNewItemCostDelegatesRunningCostUpdateAsynchronously(){
        ItemCostRequest request = new ItemCostRequest(3L, 2d, new BigDecimal("220"), 1L);
        request.setExpenseType("REGULAR");
        DailyExpense dailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        MonthlyExpense monthlyExpense = new MonthlyExpense(9, 2026, new BigDecimal("1000"));
        monthlyExpense.setId(9L);
        dailyExpense.setMonthlyExpense(monthlyExpense);
        Product product = new Product(3L, "Egg", "Pcs");
        when(dailyExpenseRepository.findById(1L)).thenReturn(Optional.of(dailyExpense));
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));
        when(itemCostRepository.save(any(ItemCost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        itemCostService.addNewItemCost(request);

        verify(monthlyExpenseService).addItemCostToRunningCost(9L, new BigDecimal("440"));
    }

    @Test
    void test_AddNewItemCostSkipsRunningCostUpdateWhenMonthlyExpenseHasNoId(){
        ItemCostRequest request = new ItemCostRequest(3L, 2d, new BigDecimal("220"), 1L);
        request.setExpenseType("REGULAR");
        DailyExpense dailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        dailyExpense.setMonthlyExpense(new MonthlyExpense(9, 2026, new BigDecimal("1000")));
        Product product = new Product(3L, "Egg", "Pcs");
        when(dailyExpenseRepository.findById(1L)).thenReturn(Optional.of(dailyExpense));
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));
        when(itemCostRepository.save(any(ItemCost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        itemCostService.addNewItemCost(request);

        verifyNoInteractions(monthlyExpenseService);
    }

    @Test
    void test_AddNewItemCostThrowsConflictWhenItemAlreadyAddedForTheDate(){
        ItemCostRequest request = new ItemCostRequest(3L, 1d, new BigDecimal(220), 1L);
        request.setExpenseType("REGULAR");
        DailyExpense dailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        Product product = new Product(3L, "Egg", "Pcs");
        when(dailyExpenseRepository.findById(1L)).thenReturn(Optional.of(dailyExpense));
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));
        when(itemCostRepository.existsByDailyExpenseIdAndItemId(1L, 3L)).thenReturn(true);

        assertThatThrownBy(() -> itemCostService.addNewItemCost(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("This item is already added for the date. Update the qty and expense amount instead");
        verify(itemCostRepository, never()).save(any(ItemCost.class));
    }

    @Test
    void test_AddNewItemCostThrowsNotFoundWhenProductUnitIsNull(){
        ItemCostRequest request = new ItemCostRequest(1L, 1d, new BigDecimal(220), 1L);
        DailyExpense dailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        Product product = new Product(3L, "Egg", null);
        when(dailyExpenseRepository.findById(request.getDailyExpenseId())).thenReturn(Optional.of(dailyExpense));
        when(productRepository.findById(request.getItemId())).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> itemCostService.addNewItemCost(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product unit is missing,  update product unit info");
        verifyNoInteractions(itemCostRepository);
    }

    @Test
    void test_AddNewItemCostThrowsNotFoundWhenProductUnitIsEmpty(){
        ItemCostRequest request = new ItemCostRequest(1L, 1d, new BigDecimal(220), 1L);
        DailyExpense dailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        Product product = new Product(3L, "Egg", "");
        when(dailyExpenseRepository.findById(request.getDailyExpenseId())).thenReturn(Optional.of(dailyExpense));
        when(productRepository.findById(request.getItemId())).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> itemCostService.addNewItemCost(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product unit is missing,  update product unit info");
        verifyNoInteractions(itemCostRepository);
    }

    // update an existing item cost entry
    @Test
    void test_UpdateItemCostUpdatesFieldsAndRecalculatesTotalPrice(){
        ItemCostRequest request = new ItemCostRequest(3L, 2d, new BigDecimal("50"), null);
        request.setId(7L);
        request.setExpenseType("FIXED");
        DailyExpense dailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        Product existingProduct = new Product(2L, "Rice", "Kg");
        ItemCost existingItemCost = new ItemCost(existingProduct, 1d, new BigDecimal(100), dailyExpense);
        existingItemCost.setExpenseType("REGULAR");
        Product updatedProduct = new Product(3L, "Egg", "Pcs");

        when(itemCostRepository.findById(7L)).thenReturn(Optional.of(existingItemCost));
        when(productRepository.findById(3L)).thenReturn(Optional.of(updatedProduct));
        when(itemCostRepository.save(any(ItemCost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ItemCost itemCost = itemCostService.updateItemCost(request);

        assertThat(itemCost.getQty()).isEqualTo(2d);
        assertThat(itemCost.getUnitPrice()).isEqualByComparingTo("50");
        assertThat(itemCost.getTotalPrice()).isEqualByComparingTo("100");
        assertThat(itemCost.getExpenseType()).isEqualTo("FIXED");
        assertThat(itemCost.getItem().getId()).isEqualTo(3L);
        assertThat(itemCost.getDailyExpense()).isSameAs(dailyExpense);
        verify(dailyExpenseRepository, never()).findById(any());
    }

    @Test
    void test_UpdateItemCostAdjustsRunningCostByDeltaForSameMonthlyExpense(){
        ItemCostRequest request = new ItemCostRequest(3L, 3d, new BigDecimal("150"), null);
        request.setId(7L);
        request.setExpenseType("REGULAR");
        MonthlyExpense monthlyExpense = new MonthlyExpense(9, 2026, new BigDecimal("1000"));
        monthlyExpense.setId(9L);
        DailyExpense dailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        dailyExpense.setMonthlyExpense(monthlyExpense);
        ItemCost existingItemCost = new ItemCost(new Product(2L, "Rice", "Kg"), 1d, new BigDecimal("100"), dailyExpense);
        existingItemCost.setId(7L);
        when(itemCostRepository.findById(7L)).thenReturn(Optional.of(existingItemCost));
        when(productRepository.findById(3L)).thenReturn(Optional.of(new Product(3L, "Egg", "Pcs")));
        when(itemCostRepository.save(any(ItemCost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        itemCostService.updateItemCost(request);

        verify(monthlyExpenseService).adjustRunningCost(9L, new BigDecimal("350.0"));
    }

    @Test
    void test_UpdateItemCostDeductsFromOldAndAddsToNewMonthlyExpenseWhenReassigned(){
        ItemCostRequest request = new ItemCostRequest(3L, 2d, new BigDecimal("50"), 2L);
        request.setId(7L);
        request.setExpenseType("REGULAR");
        MonthlyExpense oldMonthlyExpense = new MonthlyExpense(9, 2026, new BigDecimal("1000"));
        oldMonthlyExpense.setId(9L);
        MonthlyExpense newMonthlyExpense = new MonthlyExpense(10, 2026, new BigDecimal("1000"));
        newMonthlyExpense.setId(10L);
        DailyExpense oldDailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        oldDailyExpense.setMonthlyExpense(oldMonthlyExpense);
        DailyExpense newDailyExpense = new DailyExpense(2L, LocalDate.parse("2026-10-02"), new BigDecimal(300));
        newDailyExpense.setMonthlyExpense(newMonthlyExpense);
        ItemCost existingItemCost = new ItemCost(new Product(2L, "Rice", "Kg"), 1d, new BigDecimal("100"), oldDailyExpense);
        existingItemCost.setId(7L);
        when(itemCostRepository.findById(7L)).thenReturn(Optional.of(existingItemCost));
        when(productRepository.findById(3L)).thenReturn(Optional.of(new Product(3L, "Egg", "Pcs")));
        when(dailyExpenseRepository.findById(2L)).thenReturn(Optional.of(newDailyExpense));
        when(itemCostRepository.save(any(ItemCost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        itemCostService.updateItemCost(request);

        verify(monthlyExpenseService).adjustRunningCost(9L, new BigDecimal("-100"));
        verify(monthlyExpenseService).adjustRunningCost(10L, new BigDecimal("100.0"));
    }

    @Test
    void test_UpdateItemCostThrowsNotFoundWhenItemCostDoesNotExist(){
        ItemCostRequest request = new ItemCostRequest(3L, 2d, new BigDecimal("50"), null);
        request.setId(7L);
        request.setExpenseType("REGULAR");
        when(itemCostRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> itemCostService.updateItemCost(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Item cost not found");
        verifyNoInteractions(productRepository, dailyExpenseRepository);
    }

    @Test
    void test_UpdateItemCostThrowsNotFoundWhenProductDoesNotExist(){
        ItemCostRequest request = new ItemCostRequest(3L, 2d, new BigDecimal("50"), null);
        request.setId(7L);
        request.setExpenseType("REGULAR");
        ItemCost existingItemCost = new ItemCost(new Product(2L, "Rice", "Kg"), 1d, new BigDecimal(100));
        when(itemCostRepository.findById(7L)).thenReturn(Optional.of(existingItemCost));
        when(productRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> itemCostService.updateItemCost(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Sorry! Product not found");
        verifyNoInteractions(dailyExpenseRepository);
    }

    @Test
    void test_UpdateItemCostMovesItemCostToRequestedDailyExpense(){
        ItemCostRequest request = new ItemCostRequest(3L, 2d, new BigDecimal("50"), 2L);
        request.setId(7L);
        request.setExpenseType("OTC");
        DailyExpense oldDailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        DailyExpense newDailyExpense = new DailyExpense(2L, LocalDate.parse("2026-09-02"), new BigDecimal(300));
        ItemCost existingItemCost = new ItemCost(new Product(2L, "Rice", "Kg"), 1d, new BigDecimal(100), oldDailyExpense);
        when(itemCostRepository.findById(7L)).thenReturn(Optional.of(existingItemCost));
        when(productRepository.findById(3L)).thenReturn(Optional.of(new Product(3L, "Egg", "Pcs")));
        when(dailyExpenseRepository.findById(2L)).thenReturn(Optional.of(newDailyExpense));
        when(itemCostRepository.save(any(ItemCost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ItemCost itemCost = itemCostService.updateItemCost(request);

        assertThat(itemCost.getDailyExpense()).isSameAs(newDailyExpense);
        assertThat(itemCost.getExpenseType()).isEqualTo("OTC");
    }

    @Test
    void test_UpdateItemCostThrowsConflictWhenItemAlreadyAddedForTheDate(){
        ItemCostRequest request = new ItemCostRequest(3L, 2d, new BigDecimal("50"), 2L);
        request.setId(7L);
        request.setExpenseType("REGULAR");
        DailyExpense oldDailyExpense = new DailyExpense(1L, LocalDate.parse("2026-09-01"), new BigDecimal(520));
        DailyExpense newDailyExpense = new DailyExpense(2L, LocalDate.parse("2026-09-02"), new BigDecimal(300));
        ItemCost existingItemCost = new ItemCost(new Product(2L, "Rice", "Kg"), 1d, new BigDecimal(100), oldDailyExpense);
        existingItemCost.setId(7L);
        when(itemCostRepository.findById(7L)).thenReturn(Optional.of(existingItemCost));
        when(productRepository.findById(3L)).thenReturn(Optional.of(new Product(3L, "Egg", "Pcs")));
        when(dailyExpenseRepository.findById(2L)).thenReturn(Optional.of(newDailyExpense));
        when(itemCostRepository.existsByDailyExpenseIdAndItemIdAndIdNot(2L, 3L, 7L)).thenReturn(true);

        assertThatThrownBy(() -> itemCostService.updateItemCost(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("This item is already added for the date. Update the qty and expense amount instead");
        verify(itemCostRepository, never()).save(any(ItemCost.class));
    }

}
