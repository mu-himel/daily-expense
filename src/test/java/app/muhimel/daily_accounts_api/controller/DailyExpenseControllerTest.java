package app.muhimel.daily_accounts_api.controller;

import app.muhimel.daily_accounts_api.dto.DailyExpenseResponse;
import app.muhimel.daily_accounts_api.dto.ItemCostResponse;
import app.muhimel.daily_accounts_api.dto.ProductResponse;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.request.DailyExpenseRequest;
import app.muhimel.daily_accounts_api.service.DailyExpenseService;
import app.muhimel.daily_accounts_api.service.MonthlyExpenseService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DailyExpenseController.class)
class DailyExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DailyExpenseService dailyExpenseService;

    @MockitoBean
    private MonthlyExpenseService monthlyExpenseService;

    @Test
    void test_AddExpenseReturnsCreatedAndDelegatesToService() throws Exception {
        mockMvc.perform(post("/api/v1/expense")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentDate": "2026-09-01",
                                  "itemCostList": [
                                    {"itemId": 1, "qty": 2.0, "unitPrice": 220.00, "expenseType": "REGULAR"}
                                  ]
                                }
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<DailyExpenseRequest> captor = ArgumentCaptor.forClass(DailyExpenseRequest.class);
        verify(dailyExpenseService).createNewDailyExpense(captor.capture());

        DailyExpenseRequest request = captor.getValue();
        assertThat(request.getCurrentDate()).isEqualTo(LocalDate.of(2026, 9, 1));
        assertThat(request.getItemCostList()).hasSize(1);
        assertThat(request.getItemCostList().get(0).getItemId()).isEqualTo(1L);
        assertThat(request.getItemCostList().get(0).getQty()).isEqualTo(2.0);
        assertThat(request.getItemCostList().get(0).getUnitPrice()).isEqualByComparingTo("220.00");
        assertThat(request.getItemCostList().get(0).getExpenseType()).isEqualTo("REGULAR");
        verifyNoMoreInteractions(dailyExpenseService);
    }

    @Test
    void test_AddExpenseReturnsBadRequestWhenCurrentDateIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/expense")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "itemCostList": [
                                    {"itemId": 1, "qty": 2.0, "unitPrice": 220.00, "expenseType": "REGULAR"}
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verifyNoInteractions(dailyExpenseService);
    }

    @Test
    void test_GetMonthlyExpenseReturnsNotFoundWhenMonthlyExpenseMissing() throws Exception {
        when(dailyExpenseService.getMonthlyExpenseService()).thenReturn(monthlyExpenseService);
        when(monthlyExpenseService.fetchMonthlyExpenseByMonthAndYear(9, 2026)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/expense")
                        .param("month", "9")
                        .param("year", "2026"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("No Record Found"))
                .andExpect(jsonPath("$.path").value("/api/v1/expense"));

        verify(dailyExpenseService).getMonthlyExpenseService();
        verify(monthlyExpenseService).fetchMonthlyExpenseByMonthAndYear(9, 2026);
        verifyNoMoreInteractions(dailyExpenseService, monthlyExpenseService);
    }

    @Test
    void test_GetMonthlyExpenseReturnsOkWithExpectedJsonShape() throws Exception {
        MonthlyExpense monthlyExpense = new MonthlyExpense(9, 2026, new BigDecimal("5000.00"));
        DailyExpenseResponse dailyExpense = new TestDailyExpenseResponse(
                10L,
                LocalDate.of(2026, 9, 1),
                new BigDecimal("440.00"),
                List.of(new TestItemCostResponse(
                        100L,
                        new TestProductResponse(1L, "Egg", "Pcs"),
                        2.0,
                        new BigDecimal("220.00"),
                        new BigDecimal("440.00"),
                        "FIXED"))
        );

        when(dailyExpenseService.getMonthlyExpenseService()).thenReturn(monthlyExpenseService);
        when(monthlyExpenseService.fetchMonthlyExpenseByMonthAndYear(9, 2026)).thenReturn(Optional.of(monthlyExpense));
        when(dailyExpenseService.getAllExpenseByMonth(any(MonthlyExpense.class))).thenReturn(List.of(dailyExpense));

        mockMvc.perform(get("/api/v1/expense")
                        .param("month", "9")
                        .param("year", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numberOfMonth").value(9))
                .andExpect(jsonPath("$.year").value(2026))
                .andExpect(jsonPath("$.budgetAmount").value(5000.00))
                .andExpect(jsonPath("$.dailyExpenseList.length()").value(1))
                .andExpect(jsonPath("$.dailyExpenseList[0].id").value(10))
                .andExpect(jsonPath("$.dailyExpenseList[0].currentDate").value("2026-09-01"))
                .andExpect(jsonPath("$.dailyExpenseList[0].totalCost").value(440.00))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList.length()").value(1))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList[0].id").value(100))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList[0].qty").value(2.0))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList[0].unitPrice").value(220.00))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList[0].totalPrice").value(440.00))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList[0].expenseType").value("FIXED"))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList[0].item.id").value(1))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList[0].item.name").value("Egg"))
                .andExpect(jsonPath("$.dailyExpenseList[0].itemCostList[0].item.unit").value("Pcs"));

        ArgumentCaptor<MonthlyExpense> monthlyCaptor = ArgumentCaptor.forClass(MonthlyExpense.class);
        verify(dailyExpenseService).getMonthlyExpenseService();
        verify(monthlyExpenseService).fetchMonthlyExpenseByMonthAndYear(9, 2026);
        verify(dailyExpenseService).getAllExpenseByMonth(monthlyCaptor.capture());
        assertThat(monthlyCaptor.getValue()).isSameAs(monthlyExpense);
        verifyNoMoreInteractions(dailyExpenseService, monthlyExpenseService);
    }

    @Test
    void test_DeleteExpenseReturnsNoContentAndDelegatesToService() throws Exception {
        mockMvc.perform(delete("/api/v1/expense/{id}", 42L))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(dailyExpenseService).deleteExpense(42L);
        verifyNoMoreInteractions(dailyExpenseService);
    }

    private record TestProductResponse(Long id, String name, String unit) implements ProductResponse {
        @Override
        public Long getId() {
            return id;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getUnit() {
            return unit;
        }
    }

    private record TestItemCostResponse(Long id, ProductResponse item, Double qty, BigDecimal unitPrice,
                                        BigDecimal totalPrice, String expenseType) implements ItemCostResponse {
        @Override
        public Long getId() {
            return id;
        }

        @Override
        public ProductResponse getItem() {
            return item;
        }

        @Override
        public Double getQty() {
            return qty;
        }

        @Override
        public BigDecimal getUnitPrice() {
            return unitPrice;
        }

        @Override
        public BigDecimal getTotalPrice() {
            return totalPrice;
        }

        @Override
        public String getExpenseType() {
            return expenseType;
        }
    }

    private record TestDailyExpenseResponse(Long id, LocalDate currentDate, BigDecimal totalCost,
                                            List<ItemCostResponse> itemCostList) implements DailyExpenseResponse {
        @Override
        public Long getId() {
            return id;
        }

        @Override
        public LocalDate getCurrentDate() {
            return currentDate;
        }

        @Override
        public BigDecimal getTotalCost() {
            return totalCost;
        }

        @Override
        public List<ItemCostResponse> getItemCostList() {
            return itemCostList;
        }
    }
}
