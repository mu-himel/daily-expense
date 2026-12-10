package app.muhimel.daily_accounts_api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MonthlyExpenseResponse {
    private Long id;
    private Integer numberOfMonth;
    private Integer year;
    private BigDecimal budgetAmount;
    private BigDecimal runningCost;
}
