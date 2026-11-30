package app.muhimel.daily_accounts_api.repository;

import app.muhimel.daily_accounts_api.dto.DailyExpenseResponse;
import app.muhimel.daily_accounts_api.entity.DailyExpense;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DailyExpenseRepository extends JpaRepository<DailyExpense,Long> {

    @EntityGraph(attributePaths = {"itemCostList", "itemCostList.item"})
    List<DailyExpenseResponse> findAllByMonthlyExpenseOrderByCurrentDateAsc(MonthlyExpense monthlyExpense);
}
