package app.muhimel.daily_accounts_api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.groups.Default;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
public class ItemCostRequest {

    public interface Create extends Default {
    }

    public interface Update extends Default {
    }

    @NotNull(groups = Update.class, message = "Id is required")
    private Long id;

    @NotNull(message = "Item id is required")
    private Long itemId;
    @NotNull(message = "Qty is required for each item")
    @Positive(message = "Qty must be greater than zero")
    private Double qty;
    @NotNull(message = "Unit price is required for each item")
    @PositiveOrZero(message = "Unit price must not be negative")
    private BigDecimal unitPrice;

    @NotBlank(message = "Expense type is required")
    @Pattern(regexp = "REGULAR|FIXED|OTC", message = "Expense type must be one of REGULAR, FIXED, OTC")
    private String expenseType;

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
