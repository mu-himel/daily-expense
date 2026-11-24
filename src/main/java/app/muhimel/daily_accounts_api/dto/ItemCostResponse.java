package app.muhimel.daily_accounts_api.dto;

import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;

public interface ItemCostResponse {
    Long getId();

    ProductResponse getItem();
    Double getQty();
    BigDecimal getUnitPrice();
    BigDecimal getTotalPrice();
}
