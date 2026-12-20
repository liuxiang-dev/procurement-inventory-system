package com.procurement.procurementinventorysystem.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Digits;
import java.math.BigDecimal;

public class PurchaseOrderItemRequest {

    @NotNull(message = "商品ID不可为空")
    @Positive(message = "商品ID必须大于0")
    private Long productId;

    @NotNull(message = "数量不可为空")
    @Positive(message = "数量必须大于0")
    @Digits(integer = 9, fraction = 3)
    private BigDecimal quantity;

    @NotNull(message = "单价不可为空")
    @PositiveOrZero(message = "单价不可小于0")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal unitPrice;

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

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}