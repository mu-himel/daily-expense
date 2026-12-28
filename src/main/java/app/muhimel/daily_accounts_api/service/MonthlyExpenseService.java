package app.muhimel.daily_accounts_api.service;

import app.muhimel.daily_accounts_api.dto.MonthlyExpenseResponse;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.exception.BadRequestException;
import app.muhimel.daily_accounts_api.exception.ConflictException;
import app.muhimel.daily_accounts_api.exception.ResourceNotFoundException;
import app.muhimel.daily_accounts_api.repository.MonthlyExpenseRepository;
import app.muhimel.daily_accounts_api.request.MonthlyExpenseRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
@Service
public class MonthlyExpenseService {

    private final MonthlyExpenseRepository monthlyExpenseRepository;


    public Optional<MonthlyExpense> fetchMonthlyExpenseByMonthAndYear(Integer month, Integer year) {
        if(Objects.isNull(month)){
            throw new BadRequestException("Month is required");
        }
        if(Objects.isNull(year)){
            throw new BadRequestException("Year is required");
        }
        if(month<=0 || month>12){
            throw new BadRequestException("Month should be within 1-12");
        }
        return Optional.ofNullable(monthlyExpenseRepository.findByNumberOfMonthAndYear(month,year));
    }

    @Transactional
    public MonthlyExpense createMonthlyExpense(MonthlyExpenseRequest request) {

        if(Objects.nonNull(request.getId())){
            throw new BadRequestException("Id must be null while creating monthly expense");
        }
        if(Objects.isNull(request.getBudgetAmount())){
            throw new BadRequestException("Budget amount is required");
        }
        Optional<MonthlyExpense> op = fetchMonthlyExpenseByMonthAndYear(request.getMonth(), request.getYear());
        if(op.isPresent()){
            throw new ConflictException("Monthly Expense Already Exist");

        }
        MonthlyExpense monthlyExpense = new MonthlyExpense(request.getMonth(),request.getYear(),request.getBudgetAmount());
        return monthlyExpenseRepository.save(monthlyExpense);
    }

    @Transactional
    public MonthlyExpense updateMonthlyExpense(MonthlyExpenseRequest request) {

        if(Objects.isNull(request.getId())){
            throw new BadRequestException("Id is required");
        }
        if(Objects.isNull(request.getBudgetAmount())){
            throw new BadRequestException("Budget amount is required");
        }
        MonthlyExpense monthlyExpense = monthlyExpenseRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Monthly expense not found"));

        Optional<MonthlyExpense> op = fetchMonthlyExpenseByMonthAndYear(request.getMonth(), request.getYear());
        if(op.isPresent() && !Objects.equals(op.get().getId(), request.getId())){
            throw new ConflictException("Monthly Expense Already Exist");
        }

        monthlyExpense.setNumberOfMonth(request.getMonth());
        monthlyExpense.setYear(request.getYear());
        monthlyExpense.setBudgetAmount(request.getBudgetAmount());
        return monthlyExpenseRepository.save(monthlyExpense);
    }

    @Async
    @Transactional
    public void addItemCostToRunningCost(Long monthlyExpenseId, BigDecimal itemCostTotalPrice) {
        monthlyExpenseRepository.addToRunningCost(monthlyExpenseId, itemCostTotalPrice);
    }

    @Transactional
    public void adjustRunningCost(Long monthlyExpenseId, BigDecimal delta) {
        if (Objects.isNull(monthlyExpenseId) || Objects.isNull(delta) || delta.signum() == 0) {
            return;
        }
        monthlyExpenseRepository.adjustRunningCost(monthlyExpenseId, delta);
    }

    @Transactional(readOnly = true)
    public List<MonthlyExpenseResponse> getAllMonthlyExpensesByYear(Integer year) {
        List<MonthlyExpense> monthlyExpenses = monthlyExpenseRepository.findByYearOrderByNumberOfMonthDesc(year);
        return monthlyExpenses.stream()
                .map(monthlyExpense -> new MonthlyExpenseResponse(
                        monthlyExpense.getId(),
                        monthlyExpense.getNumberOfMonth(),
                        monthlyExpense.getYear(),
                        monthlyExpense.getBudgetAmount(),monthlyExpense.getRunningCost()))
                .toList();
    }
}
