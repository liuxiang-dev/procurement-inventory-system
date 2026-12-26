package com.procurement.procurementinventorysystem.controller;

import com.procurement.procurementinventorysystem.entity.Inventory;
import com.procurement.procurementinventorysystem.service.InventoryService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // 根据商品ID查询库存
    @GetMapping("/{productId}")
    public Inventory findByProductId(
            @PathVariable Long productId) {

        return inventoryService.findByProductId(productId);
    }

}