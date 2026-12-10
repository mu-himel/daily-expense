package app.muhimel.daily_accounts_api.controller;

import app.muhimel.daily_accounts_api.request.ItemCostRequest;
import app.muhimel.daily_accounts_api.service.ItemCostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/item-costs")
@RequiredArgsConstructor
public class ItemCostController {

    private final ItemCostService itemCostService;

    @PostMapping
    public ResponseEntity<Void> addNewItemCost(@RequestBody @Valid ItemCostRequest itemCostRequest) {
        itemCostService.addNewItemCost(itemCostRequest);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @PutMapping
    public ResponseEntity<Void> updateItemCost(@RequestBody @Validated(ItemCostRequest.Update.class) ItemCostRequest itemCostRequest) {
        itemCostService.updateItemCost(itemCostRequest);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
