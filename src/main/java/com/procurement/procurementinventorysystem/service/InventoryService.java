package com.procurement.procurementinventorysystem.service;

import com.procurement.procurementinventorysystem.entity.Inventory;
import com.procurement.procurementinventorysystem.entity.Product;
import com.procurement.procurementinventorysystem.mapper.InventoryMapper;
import com.procurement.procurementinventorysystem.mapper.ProductMapper;
import com.procurement.procurementinventorysystem.exception.ProductNotFoundException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class InventoryService {

    private final InventoryMapper inventoryMapper;
    private final ProductMapper productMapper;

    public InventoryService(InventoryMapper inventoryMapper,
                            ProductMapper productMapper) {
        this.inventoryMapper = inventoryMapper;
        this.productMapper = productMapper;
    }
    public Inventory findByProductId(Long productId) {

        // 1. 查询商品，检查商品是否存在
        Product product = productMapper.findById(productId);
        if(product == null){
            throw new ProductNotFoundException("商品不存在");
        }
        // 2. 根据商品ID查询库存
        Inventory  inventory = inventoryMapper.findByProductId(productId);
        // 3. 商品存在但没有库存记录时，返回零库存对象
        if(inventory == null){
            inventory  =new Inventory();
            inventory.setProductId(productId);
            inventory.setQuantity(BigDecimal.ZERO);
        }
        // 4. 返回库存查询结果
        return inventory;
    }


}