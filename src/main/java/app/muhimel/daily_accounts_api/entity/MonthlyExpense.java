package app.muhimel.daily_accounts_api.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_monthly_expense_month_year",
        columnNames = {"number_of_month", "year"}))
@Data
@NoArgsConstructor
public class MonthlyExpense extends BaseEntity{


    private Integer numberOfMonth;
    private Integer year;
    private BigDecimal budgetAmount;

    @OneToMany(mappedBy = "monthlyExpense")
    private List<DailyExpense> dailyExpenseList;

    private BigDecimal runningCost;

    public MonthlyExpense(Integer numberOfMonth, Integer year){
        this.numberOfMonth = numberOfMonth;
        this.year = year;
    }

    public MonthlyExpense(Integer numberOfMonth, Integer year, BigDecimal budgetAmount){
        this.numberOfMonth = numberOfMonth;
        this.year = year;
        this.budgetAmount = budgetAmount;
    }

    public MonthlyExpense(Long id, Integer numberOfMonth, Integer year){
        this.setId(id);
        this.numberOfMonth = numberOfMonth;
        this.year = year;
    }


    public void setDailyExpenseList(List<DailyExpense> dailyExpenseList) {
        this.dailyExpenseList = dailyExpenseList;
        this.runningCost = this.dailyExpenseList.stream().reduce(new BigDecimal(0),
                (sum,dailyExpense) -> sum.add(dailyExpense.getTotalCost().setScale(1,RoundingMode.UP)),BigDecimal::add);
    }
}
