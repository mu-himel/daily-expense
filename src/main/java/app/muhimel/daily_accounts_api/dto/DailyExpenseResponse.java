package app.muhimel.daily_accounts_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface DailyExpenseResponse {
    Long getId();
    LocalDate getCurrentDate();
    BigDecimal getTotalCost();
    List<ItemCostResponse> getItemCostList();

}
