package app.muhimel.daily_accounts_api.request;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DailyExpenseRequestTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void test_ValidDailyExpenseRequestHasNoViolations() {
        assertThat(validator.validate(validRequest())).isEmpty();
    }

    @Test
    void test_NestedNullItemIdIsRejected() {
        DailyExpenseRequest request = validRequest();
        request.getItemCostList().get(0).setItemId(null);

        assertViolation(request, "itemCostList[0].itemId", "Item id is required");
    }

    @Test
    void test_NestedNullQtyIsRejected() {
        DailyExpenseRequest request = validRequest();
        request.getItemCostList().get(0).setQty(null);

        assertViolation(request, "itemCostList[0].qty", "Qty is required for each item");
    }

    @Test
    void test_NestedNegativeQtyIsRejected() {
        DailyExpenseRequest request = validRequest();
        request.getItemCostList().get(0).setQty(-1d);

        assertViolation(request, "itemCostList[0].qty", "Qty must be greater than zero");
    }

    @Test
    void test_NestedNullUnitPriceIsRejected() {
        DailyExpenseRequest request = validRequest();
        request.getItemCostList().get(0).setUnitPrice(null);

        assertViolation(request, "itemCostList[0].unitPrice", "Unit price is required for each item");
    }

    @Test
    void test_NestedNegativeUnitPriceIsRejected() {
        DailyExpenseRequest request = validRequest();
        request.getItemCostList().get(0).setUnitPrice(new BigDecimal("-1.00"));

        assertViolation(request, "itemCostList[0].unitPrice", "Unit price must not be negative");
    }

    private DailyExpenseRequest validRequest() {
        ItemCostRequest item = new ItemCostRequest(1L, 2d, new BigDecimal("220.00"));
        item.setExpenseType("REGULAR");
        DailyExpenseRequest request = new DailyExpenseRequest();
        request.setCurrentDate(LocalDate.of(2026, 9, 1));
        request.setItemCostList(new ArrayList<>(List.of(item)));
        return request;
    }

    private void assertViolation(DailyExpenseRequest request, String field, String message) {
        Set<ConstraintViolation<DailyExpenseRequest>> violations = validator.validate(request);
        assertThat(violations)
                .anySatisfy(violation -> {
                    assertThat(violation.getPropertyPath().toString()).isEqualTo(field);
                    assertThat(violation.getMessage()).isEqualTo(message);
                });
    }
}
