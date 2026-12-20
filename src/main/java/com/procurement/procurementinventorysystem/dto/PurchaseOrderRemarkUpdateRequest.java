package com.procurement.procurementinventorysystem.dto;

import jakarta.validation.constraints.Size;

public class PurchaseOrderRemarkUpdateRequest {

    @Size(max = 255, message = "订单备注不能超过255个字符")
    private String remark;

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}