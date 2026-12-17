package app.muhimel.daily_accounts_api.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_item_cost_daily_expense_item",
        columnNames = {"daily_expense_id", "item_id"}))
@Data
@NoArgsConstructor
public class ItemCost extends BaseEntity{



    @ManyToOne(fetch = FetchType.LAZY)
    private Product item;
    private Double qty;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;

    @Column(name = "expense_type")
    private String expenseType;

    public ItemCost(Product item, Double qty, BigDecimal unitPrice){
        this.item = item;
        this.qty = qty;
        this.unitPrice = unitPrice;
        this.totalPrice = this.unitPrice.multiply(new BigDecimal(this.qty));
    }

    public ItemCost(Product item, Double qty, BigDecimal unitPrice, DailyExpense de){
        this.item = item;
        this.qty = qty;
        this.unitPrice = unitPrice;
        this.dailyExpense = de;
        this.totalPrice = this.unitPrice.multiply(new BigDecimal(this.qty));
    }

    @ManyToOne(fetch = FetchType.LAZY)
    private DailyExpense dailyExpense;
}
