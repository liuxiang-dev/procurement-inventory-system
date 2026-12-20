package com.procurement.procurementinventorysystem.dto;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.List;

public class PurchaseOrderCreateRequest {
    @NotBlank(message = "订单编码不可为空")
    @Size(max = 50, message = "最长50字符")
    private String orderCode;

    @NotNull(message = "供应商id不可为空")
    @Positive(message = "供应商id要大于0")
    private Long supplierId;

    @Size(max = 255, message = "注释不能超过255个字符")
    private String remark;


    @NotEmpty(message = "订单至少需要一条商品明细")
    @Valid
    private List<@NotNull(message = "商品明细不可为空") PurchaseOrderItemRequest> items;

    public String getOrderCode() {
        return orderCode;
    }

    public void setOrderCode(String orderCode) {
        this.orderCode = orderCode;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public List<PurchaseOrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<PurchaseOrderItemRequest> items) {
        this.items = items;
    }
}
