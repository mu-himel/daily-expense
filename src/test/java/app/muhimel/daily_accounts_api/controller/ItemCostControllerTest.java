package app.muhimel.daily_accounts_api.controller;

import app.muhimel.daily_accounts_api.exception.ConflictException;
import app.muhimel.daily_accounts_api.request.ItemCostRequest;
import app.muhimel.daily_accounts_api.service.ItemCostService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemCostController.class)
class ItemCostControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ItemCostService itemCostService;

    @Test
    void test_AddNewItemCostReturnsCreatedAndDelegatesToService() throws Exception {
        mockMvc.perform(post("/api/v1/item-costs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":1,"qty":2.0,"unitPrice":220.00,"dailyExpenseId":10,"expenseType":"OTC"}
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<ItemCostRequest> captor = ArgumentCaptor.forClass(ItemCostRequest.class);
        verify(itemCostService).addNewItemCost(captor.capture());

        ItemCostRequest request = captor.getValue();
        assertThat(request.getItemId()).isEqualTo(1L);
        assertThat(request.getQty()).isEqualTo(2.0);
        assertThat(request.getUnitPrice()).isEqualByComparingTo("220.00");
        assertThat(request.getDailyExpenseId()).isEqualTo(10L);
        assertThat(request.getExpenseType()).isEqualTo("OTC");
        verifyNoMoreInteractions(itemCostService);
    }

    @Test
    void test_AddNewItemCostReturnsConflictWhenItemAlreadyAddedForTheDate() throws Exception {
        String message = "This item is already added for the date. Update the qty and expense amount instead";
        when(itemCostService.addNewItemCost(any(ItemCostRequest.class)))
                .thenThrow(new ConflictException(message));

        mockMvc.perform(post("/api/v1/item-costs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":1,"qty":2.0,"unitPrice":220.00,"dailyExpenseId":10,"expenseType":"OTC"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(message));

        verify(itemCostService).addNewItemCost(any(ItemCostRequest.class));
        verifyNoMoreInteractions(itemCostService);
    }

    @Test
    void test_AddNewItemCostRejectsUnknownExpenseType() throws Exception {
        mockMvc.perform(post("/api/v1/item-costs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":1,"qty":2.0,"unitPrice":220.00,"dailyExpenseId":10,"expenseType":"UNKNOWN"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoMoreInteractions(itemCostService);
    }

    @Test
    void test_UpdateItemCostReturnsOkAndDelegatesToService() throws Exception {
        mockMvc.perform(put("/api/v1/item-costs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":5,"itemId":1,"qty":3.0,"unitPrice":150.00,"dailyExpenseId":10,"expenseType":"REGULAR"}
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<ItemCostRequest> captor = ArgumentCaptor.forClass(ItemCostRequest.class);
        verify(itemCostService).updateItemCost(captor.capture());

        ItemCostRequest request = captor.getValue();
        assertThat(request.getId()).isEqualTo(5L);
        assertThat(request.getItemId()).isEqualTo(1L);
        assertThat(request.getQty()).isEqualTo(3.0);
        assertThat(request.getUnitPrice()).isEqualByComparingTo("150.00");
        assertThat(request.getDailyExpenseId()).isEqualTo(10L);
        assertThat(request.getExpenseType()).isEqualTo("REGULAR");
        verifyNoMoreInteractions(itemCostService);
    }

    @Test
    void test_UpdateItemCostRejectsMissingId() throws Exception {
        mockMvc.perform(put("/api/v1/item-costs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":1,"qty":3.0,"unitPrice":150.00,"dailyExpenseId":10,"expenseType":"REGULAR"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoMoreInteractions(itemCostService);
    }
}
