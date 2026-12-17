package app.muhimel.daily_accounts_api.service;

import app.muhimel.daily_accounts_api.dto.DailyExpenseResponse;
import app.muhimel.daily_accounts_api.entity.DailyExpense;
import app.muhimel.daily_accounts_api.entity.ItemCost;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.entity.Product;
import app.muhimel.daily_accounts_api.exception.BadRequestException;
import app.muhimel.daily_accounts_api.exception.ConflictException;
import app.muhimel.daily_accounts_api.exception.ResourceNotFoundException;
import app.muhimel.daily_accounts_api.repository.DailyExpenseRepository;
import app.muhimel.daily_accounts_api.repository.ProductRepository;
import app.muhimel.daily_accounts_api.request.DailyExpenseRequest;
import app.muhimel.daily_accounts_api.request.ItemCostRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DailyExpenseService {

    private final MonthlyExpenseService monthlyExpenseService;
    private final DailyExpenseRepository dailyExpenseRepository;
    private final ProductRepository productRepository;

    public MonthlyExpenseService getMonthlyExpenseService(){
        return this.monthlyExpenseService;
    }

    @Transactional
    public DailyExpense createNewDailyExpense(DailyExpenseRequest der) {

        Integer month = der.getCurrentDate().getMonthValue();
        Integer year = der.getCurrentDate().getYear();
        Optional<MonthlyExpense> monthlyExpenseOp = monthlyExpenseService.fetchMonthlyExpenseByMonthAndYear(month,year);
        if(monthlyExpenseOp.isEmpty()){
            throw new ResourceNotFoundException("Sorry Monthly Expense not setup yet for the month and year");
        }

        // create daily expense entity from daily expense request
        DailyExpense de = new DailyExpense(der.getCurrentDate());
        de.setMonthlyExpense(monthlyExpenseOp.get());
        de.setItemCostList(mapItemCosts(der.getItemCostList(), de));

        return  dailyExpenseRepository.save(de);
    }

    private List<ItemCost> mapItemCosts(List<ItemCostRequest> itemCostRequests, DailyExpense dailyExpense) {
        if (itemCostRequests == null || itemCostRequests.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> itemIds = new HashSet<>();
        for (ItemCostRequest itemCostRequest : itemCostRequests) {
            if (itemCostRequest.getItemId() == null) {
                throw new BadRequestException("Item id is required");
            }
            if (!itemIds.add(itemCostRequest.getItemId())) {
                throw new ConflictException("This item is already added for the date. Update the qty and expense amount instead");
            }
        }

        Map<Long, Product> productMap = productRepository.findAllById(itemIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<ItemCost> itemCostList = new ArrayList<>(itemCostRequests.size());
        for (ItemCostRequest itemCostRequest : itemCostRequests) {
            if (itemCostRequest.getQty() == null) {
                throw new BadRequestException("Qty is required for each item");
            }
            if (itemCostRequest.getUnitPrice() == null) {
                throw new BadRequestException("Unit price is required for each item");
            }

            Product product = productMap.get(itemCostRequest.getItemId());
            if (product == null) {
                throw new ResourceNotFoundException("Product not found with id: " + itemCostRequest.getItemId());
            }

            ItemCost itemCost = new ItemCost(product, itemCostRequest.getQty(), itemCostRequest.getUnitPrice());
            itemCost.setExpenseType(itemCostRequest.getExpenseType());
            itemCost.setDailyExpense(dailyExpense);
            itemCostList.add(itemCost);
        }

        return itemCostList;
    }

    @Transactional
    public void deleteExpense(Long id) {
        dailyExpenseRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<DailyExpenseResponse> getAllExpenseByMonth(MonthlyExpense monthlyExpense) {
        return dailyExpenseRepository.findAllByMonthlyExpenseOrderByCurrentDateAsc(monthlyExpense);
    }
}
