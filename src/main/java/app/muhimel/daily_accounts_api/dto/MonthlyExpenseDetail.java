package app.muhimel.daily_accounts_api.dto;

import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class MonthlyExpenseDetail extends MonthlyExpenseResponse{

    private List<DailyExpenseResponse> dailyExpenseList;
    public MonthlyExpenseDetail(){
        super(null,null,null,null,null);
        this.dailyExpenseList = new ArrayList<>();
    }
    public MonthlyExpenseDetail(Integer numberOfMonth, Integer year, BigDecimal budgetAmount,
                                List<DailyExpenseResponse> dailyExpenseList) {
        super(null,numberOfMonth, year, budgetAmount,null);
        this.dailyExpenseList  = dailyExpenseList;
    }


    public MonthlyExpenseDetail(MonthlyExpense monthlyExpense, List<DailyExpenseResponse> allExpenseByMonth) {
        super(monthlyExpense.getId(),monthlyExpense.getNumberOfMonth(),monthlyExpense.getYear(),monthlyExpense.getBudgetAmount(), monthlyExpense.getRunningCost());
        this.dailyExpenseList = allExpenseByMonth;
    }
}
