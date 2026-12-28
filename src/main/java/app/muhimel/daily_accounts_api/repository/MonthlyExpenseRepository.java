package app.muhimel.daily_accounts_api.repository;

import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface MonthlyExpenseRepository extends JpaRepository<MonthlyExpense,Long> {


    MonthlyExpense findByNumberOfMonthAndYear(Integer month, Integer year);

    List<MonthlyExpense> findByYearOrderByNumberOfMonthDesc(Integer year);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update MonthlyExpense m set m.runningCost = case when m.runningCost is null then :amount else m.runningCost + :amount end where m.id = :id")
    int addToRunningCost(@Param("id") Long id, @Param("amount") BigDecimal amount);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update MonthlyExpense m set m.runningCost = case when m.runningCost is null then :delta else m.runningCost + :delta end where m.id = :id")
    int adjustRunningCost(@Param("id") Long id, @Param("delta") BigDecimal delta);
}
