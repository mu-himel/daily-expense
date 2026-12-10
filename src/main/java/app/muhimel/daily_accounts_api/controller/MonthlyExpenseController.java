package app.muhimel.daily_accounts_api.controller;

import app.muhimel.daily_accounts_api.dto.MonthlyExpenseResponse;
import app.muhimel.daily_accounts_api.request.MonthlyExpenseRequest;
import app.muhimel.daily_accounts_api.service.MonthlyExpenseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("api/v1/monthly-expenses")
@RequiredArgsConstructor
public class MonthlyExpenseController {

    private final MonthlyExpenseService monthlyExpenseService;

    @PostMapping
    public ResponseEntity<Void> addMonthlyExpense(
            @RequestBody @Validated(MonthlyExpenseRequest.Create.class) MonthlyExpenseRequest req) {
        monthlyExpenseService.createMonthlyExpense(req);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @PatchMapping
    public ResponseEntity<Void> updateMonthlyExpense(
            @RequestBody @Validated(MonthlyExpenseRequest.Update.class) MonthlyExpenseRequest req) {
        monthlyExpenseService.updateMonthlyExpense(req);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @GetMapping
    public ResponseEntity<List<MonthlyExpenseResponse>> getMonthlyExpenses(@RequestParam("year") Integer year){
        List<MonthlyExpenseResponse> allMonthlyExpensesByYear = monthlyExpenseService.getAllMonthlyExpensesByYear(year);
        return new ResponseEntity<>(allMonthlyExpensesByYear,
                HttpStatus.OK);
    }
}
