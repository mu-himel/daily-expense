package app.muhimel.daily_accounts_api.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.groups.Default;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
public class MonthlyExpenseRequest {

    public interface Create extends Default {
    }

    public interface Update extends Default {
    }

    @Null(groups = Create.class, message = "Id must be null while creating monthly expense")
    @NotNull(groups = Update.class, message = "Id is required")
    private Long id;

    @NotNull(message = "Month is Required")
    private Integer month;

    @NotNull(message = "Year is Required")
    private Integer year;

    @NotNull(message = "Budget amount is Required")
    private BigDecimal budgetAmount;

    public MonthlyExpenseRequest(Integer month, Integer year, BigDecimal budgetAmount) {
        this.month = month;
        this.year = year;
        this.budgetAmount = budgetAmount;
    }

    public MonthlyExpenseRequest(Long id, Integer month, Integer year, BigDecimal budgetAmount) {
        this.id = id;
        this.month = month;
        this.year = year;
        this.budgetAmount = budgetAmount;
    }
}
