package com.procurement.procurementinventorysystem.entity;

import java.time.LocalDateTime;

public class PurchaseReceipt {

    private Long id;

    private Long orderId;

    private LocalDateTime receivedAt;//接收时间


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }
}