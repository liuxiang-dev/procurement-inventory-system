package com.procurement.procurementinventorysystem.dto;

import com.procurement.procurementinventorysystem.entity.PurchaseOrder;
import com.procurement.procurementinventorysystem.entity.PurchaseOrderItem;

import java.math.BigDecimal;
import java.util.List;

public class PurchaseOrderDetailResponse {

    private PurchaseOrder order;//订单主记录
    private String supplierName;
    private List<PurchaseOrderItem> items;//订单明细集合
    private BigDecimal totalAmount;//订单总金额

    public PurchaseOrder getOrder() {
        return order;
    }

    public void setOrder(PurchaseOrder order) {
        this.order = order;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public List<PurchaseOrderItem> getItems() {
        return items;
    }

    public void setItems(List<PurchaseOrderItem> items) {
        this.items = items;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }
}