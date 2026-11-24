package app.muhimel.daily_accounts_api.dto;

import app.muhimel.daily_accounts_api.entity.DailyExpense;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class MonthlyExpenseDetail extends MonthlyExpenseResponse{

    private List<DailyExpenseResponse> dailyExpenseList;
    public MonthlyExpenseDetail(){
        super(null,null,null);
        this.dailyExpenseList = new ArrayList<>();
    }
    public MonthlyExpenseDetail(Integer numberOfMonth, Integer year, BigDecimal budgetAmount,
                                List<DailyExpenseResponse> dailyExpenseList) {
        super(numberOfMonth, year, budgetAmount);
        this.dailyExpenseList  = dailyExpenseList;
    }


    public MonthlyExpenseDetail(MonthlyExpense monthlyExpense, List<DailyExpenseResponse> allExpenseByMonth) {
        super(monthlyExpense.getNumberOfMonth(),monthlyExpense.getYear(),monthlyExpense.getBudgetAmount());
        this.dailyExpenseList = allExpenseByMonth;
    }
}
