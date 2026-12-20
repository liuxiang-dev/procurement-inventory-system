package com.procurement.procurementinventorysystem.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public class PurchaseOrderItemUpdateRequest {

    @NotNull(message = "采购数量不能为空")
    @Positive(message = "采购数量必须大于0")
    @Digits(integer = 9, fraction = 3)
    private BigDecimal quantity;

    @NotNull(message = "采购单价不能为空")
    @PositiveOrZero(message = "采购单价不能小于0")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal unitPrice;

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