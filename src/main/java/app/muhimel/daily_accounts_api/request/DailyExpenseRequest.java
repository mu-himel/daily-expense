package app.muhimel.daily_accounts_api.request;

import app.muhimel.daily_accounts_api.entity.ItemCost;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class DailyExpenseRequest {

    @NotNull(message = "Date is required")
    private LocalDate currentDate;
    private List<ItemCostRequest> itemCostList = new ArrayList<>();

    public DailyExpenseRequest(String currentDate, List<ItemCostRequest> itemCostList){
        this.currentDate = LocalDate.parse(currentDate);
        this.itemCostList = itemCostList;
    }
}
