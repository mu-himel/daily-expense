package app.muhimel.daily_accounts_api.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_product_name", columnNames = "name"))
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Product extends BaseEntity{


    private String name;
    private String unit;

    public Product(Long id, String name, String unit){
        this.setId(id);
        this.name = name;
        this.unit = unit;
    }

    public Product(Long id){
        this.setId(id);
    }
}
