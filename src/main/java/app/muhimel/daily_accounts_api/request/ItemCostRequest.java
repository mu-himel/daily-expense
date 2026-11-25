package app.muhimel.daily_accounts_api.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
public class ItemCostRequest {
    @NotNull(message = "Item id is required")
    private Long itemId;
    @NotNull(message = "Qty is required for each item")
    @Positive(message = "Qty must be greater than zero")
    private Double qty;
    @NotNull(message = "Unit price is required for each item")
    @PositiveOrZero(message = "Unit price must not be negative")
    private BigDecimal unitPrice;
    private Long dailyExpenseId;

    public ItemCostRequest(Long itemId, Double qty, BigDecimal unitPrice){
        this.itemId = itemId;
        this.qty = qty;
        this.unitPrice = unitPrice;
    }

    public ItemCostRequest(Long itemId, Double qty, BigDecimal unitPrice, Long dailyExpenseId){
        this.itemId = itemId;
        this.qty = qty;
        this.unitPrice = unitPrice;
        this.dailyExpenseId = dailyExpenseId;
    }
}
