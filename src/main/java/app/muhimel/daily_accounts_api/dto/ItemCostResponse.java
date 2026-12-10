package app.muhimel.daily_accounts_api.dto;

import java.math.BigDecimal;

public interface ItemCostResponse {
    Long getId();

    ProductResponse getItem();
    Double getQty();
    BigDecimal getUnitPrice();
    BigDecimal getTotalPrice();
    String getExpenseType();
}
