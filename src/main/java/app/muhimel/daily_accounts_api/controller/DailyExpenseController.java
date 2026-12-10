package app.muhimel.daily_accounts_api.controller;

import app.muhimel.daily_accounts_api.dto.MonthlyExpenseDetail;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.exception.ResourceNotFoundException;
import app.muhimel.daily_accounts_api.request.DailyExpenseRequest;
import app.muhimel.daily_accounts_api.service.DailyExpenseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/expense")
@RequiredArgsConstructor
public class DailyExpenseController{

    private final DailyExpenseService dailyExpenseService;

    @PostMapping
    public ResponseEntity<Void> addExpense(@RequestBody @Valid DailyExpenseRequest req) {
        dailyExpenseService.createNewDailyExpense(req);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExpense(@PathVariable("id") Long id) {
        dailyExpenseService.deleteExpense(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @GetMapping
    public ResponseEntity<MonthlyExpenseDetail> getMonthlyExpense(@RequestParam("month") Integer month,
                                                                  @RequestParam("year") Integer year) {

        Optional<MonthlyExpense> monthlyExpense = dailyExpenseService.getMonthlyExpenseService().fetchMonthlyExpenseByMonthAndYear(month,year);
        if(monthlyExpense.isEmpty())
            throw new ResourceNotFoundException("No Record Found");

        return new ResponseEntity<>(
                new MonthlyExpenseDetail(monthlyExpense.get(),dailyExpenseService.getAllExpenseByMonth(monthlyExpense.get())),
                HttpStatus.OK);
    }
}
