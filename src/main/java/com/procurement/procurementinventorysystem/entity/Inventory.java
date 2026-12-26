package com.procurement.procurementinventorysystem.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Inventory {

    private Long id;

    private Long productId;

    private BigDecimal quantity;//数量;

    private LocalDateTime updatedAt;//更新时间

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}