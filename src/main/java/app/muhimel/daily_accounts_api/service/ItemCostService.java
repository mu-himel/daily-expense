package app.muhimel.daily_accounts_api.service;

import app.muhimel.daily_accounts_api.entity.DailyExpense;
import app.muhimel.daily_accounts_api.entity.ItemCost;
import app.muhimel.daily_accounts_api.entity.MonthlyExpense;
import app.muhimel.daily_accounts_api.entity.Product;
import app.muhimel.daily_accounts_api.exception.ConflictException;
import app.muhimel.daily_accounts_api.exception.ResourceNotFoundException;
import app.muhimel.daily_accounts_api.repository.DailyExpenseRepository;
import app.muhimel.daily_accounts_api.repository.ItemCostRepository;
import app.muhimel.daily_accounts_api.repository.ProductRepository;
import app.muhimel.daily_accounts_api.request.ItemCostRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ItemCostService {

    private final ItemCostRepository itemCostRepository;
    private final ProductRepository productRepository;
    private final DailyExpenseRepository dailyExpenseRepository;
    private final MonthlyExpenseService monthlyExpenseService;

    @Transactional
    public ItemCost addNewItemCost(ItemCostRequest itemCostRequest){

        Optional<DailyExpense> dailyExpenseOp = dailyExpenseRepository.findById(itemCostRequest.getDailyExpenseId());
        if(dailyExpenseOp.isEmpty()){
            throw new ResourceNotFoundException("Sorry! Daily Expense Required");
        }

        Optional<Product> productOp = productRepository.findById(itemCostRequest.getItemId());
        if(productOp.isEmpty()){
            throw new ResourceNotFoundException("Sorry! Product not found");
        }

        DailyExpense dailyExpense = dailyExpenseOp.get();
        Product product = productOp.get();
        if(!StringUtils.hasText(product.getUnit())){
            throw new ResourceNotFoundException("Product unit is missing,  update product unit info");
        }

        if(Objects.isNull(itemCostRequest.getUnitPrice()) || itemCostRequest.getUnitPrice().equals(new BigDecimal(0))){
            throw new ResourceNotFoundException("Unit price must me greater > 0");
        }

        if(itemCostRepository.existsByDailyExpenseIdAndItemId(dailyExpense.getId(), product.getId())){
            throw new ConflictException("This item is already added for the date. Update the qty and expense amount instead");
        }

        ItemCost itemCost = new ItemCost(product,itemCostRequest.getQty(), itemCostRequest.getUnitPrice(),dailyExpense);
        itemCost.setExpenseType(itemCostRequest.getExpenseType());
        ItemCost savedItemCost = itemCostRepository.save(itemCost);

        MonthlyExpense monthlyExpense = dailyExpense.getMonthlyExpense();
        if(Objects.nonNull(monthlyExpense) && Objects.nonNull(monthlyExpense.getId())){
            monthlyExpenseService.addItemCostToRunningCost(monthlyExpense.getId(), itemCost.getTotalPrice());
        }
        return savedItemCost;
    }

    @Transactional
    public ItemCost updateItemCost(ItemCostRequest itemCostRequest){

        ItemCost itemCost = itemCostRepository.findById(itemCostRequest.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Item cost not found"));

        Optional<Product> productOp = productRepository.findById(itemCostRequest.getItemId());
        if(productOp.isEmpty()){
            throw new ResourceNotFoundException("Sorry! Product not found");
        }

        Product product = productOp.get();
        if(!StringUtils.hasText(product.getUnit())){
            throw new ResourceNotFoundException("Product unit is missing,  update product unit info");
        }

        if(Objects.isNull(itemCostRequest.getUnitPrice()) || itemCostRequest.getUnitPrice().equals(new BigDecimal(0))){
            throw new ResourceNotFoundException("Unit price must me greater > 0");
        }

        BigDecimal oldTotalPrice = Objects.requireNonNullElse(itemCost.getTotalPrice(), BigDecimal.ZERO);
        Long oldMonthlyExpenseId = monthlyExpenseIdOf(itemCost.getDailyExpense());

        DailyExpense dailyExpense = itemCost.getDailyExpense();
        if(Objects.nonNull(itemCostRequest.getDailyExpenseId())){
            dailyExpense = dailyExpenseRepository.findById(itemCostRequest.getDailyExpenseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sorry! Daily Expense Required"));
        }

        if(itemCostRepository.existsByDailyExpenseIdAndItemIdAndIdNot(dailyExpense.getId(), product.getId(), itemCost.getId())){
            throw new ConflictException("This item is already added for the date. Update the qty and expense amount instead");
        }

        BigDecimal newTotalPrice = itemCostRequest.getUnitPrice().multiply(BigDecimal.valueOf(itemCostRequest.getQty()));
        itemCost.setItem(product);
        itemCost.setQty(itemCostRequest.getQty());
        itemCost.setUnitPrice(itemCostRequest.getUnitPrice());
        itemCost.setExpenseType(itemCostRequest.getExpenseType());
        itemCost.setDailyExpense(dailyExpense);
        itemCost.setTotalPrice(newTotalPrice);
        ItemCost savedItemCost = itemCostRepository.save(itemCost);

        Long newMonthlyExpenseId = monthlyExpenseIdOf(dailyExpense);
        if (Objects.equals(oldMonthlyExpenseId, newMonthlyExpenseId)) {
            if (Objects.nonNull(newMonthlyExpenseId)) {
                monthlyExpenseService.adjustRunningCost(newMonthlyExpenseId, newTotalPrice.subtract(oldTotalPrice));
            }
        } else {
            if (Objects.nonNull(oldMonthlyExpenseId)) {
                monthlyExpenseService.adjustRunningCost(oldMonthlyExpenseId, oldTotalPrice.negate());
            }
            if (Objects.nonNull(newMonthlyExpenseId)) {
                monthlyExpenseService.adjustRunningCost(newMonthlyExpenseId, newTotalPrice);
            }
        }
        return savedItemCost;
    }

    private Long monthlyExpenseIdOf(DailyExpense dailyExpense) {
        if (Objects.isNull(dailyExpense) || Objects.isNull(dailyExpense.getMonthlyExpense())) {
            return null;
        }
        return dailyExpense.getMonthlyExpense().getId();
    }
}
