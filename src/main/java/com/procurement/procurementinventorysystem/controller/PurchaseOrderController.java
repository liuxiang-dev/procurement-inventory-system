package com.procurement.procurementinventorysystem.controller;

import com.procurement.procurementinventorysystem.dto.*;
import com.procurement.procurementinventorysystem.entity.PurchaseOrder;
import com.procurement.procurementinventorysystem.service.PurchaseOrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.procurement.procurementinventorysystem.entity.PurchaseReceipt;
@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;
    public PurchaseOrderController(
            PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    //创建采购订单
    @PostMapping
    public Long create(@Valid @RequestBody PurchaseOrderCreateRequest request){
        return purchaseOrderService.create(request);
    }
    // 查询全部采购订单
    @GetMapping
    public List<PurchaseOrder> findAll(){
        return purchaseOrderService.findAll();
    }
    // 根据订单ID查询订单详情
    @GetMapping("/{id}")
        public PurchaseOrderDetailResponse findById(@PathVariable Long id){
            return purchaseOrderService.findById(id);
        }
// 修改草稿订单备注
    @PutMapping("/{id}/remark")
    public void updateRemark(
            @PathVariable Long id,
            @Valid @RequestBody PurchaseOrderRemarkUpdateRequest request){
        purchaseOrderService.updateRemark(id,request);
    }

    // 向草稿订单新增商品明细
    @PostMapping("/{id}/items")
    public void addItem(
            @PathVariable Long id,
            @Valid @RequestBody PurchaseOrderItemRequest request){
        purchaseOrderService.addItem(id, request);       // 调用Service新增明细
    }

    // 修改草稿订单明细
    @PutMapping("/{orderId}/items/{itemId}")
    public void updateItem(
            @PathVariable Long orderId,
            @PathVariable Long itemId,
            @Valid @RequestBody PurchaseOrderItemUpdateRequest request){
        purchaseOrderService.updateItem(orderId, itemId, request);
    }
    // 删除草稿订单中的指定明细
    @DeleteMapping("/{orderId}/items/{itemId}")
    public void deleteItem(
            @PathVariable Long orderId,
            @PathVariable Long itemId) {

        purchaseOrderService.deleteItem(orderId, itemId);
    }
    // 提交采购订单
    @PostMapping("/{id}/submit")
    public void submit(@PathVariable Long id) {
        purchaseOrderService.submit(id);
    }

    // 审核通过采购订单
    @PostMapping("/{id}/approve")
    public void approve(@PathVariable Long id) {
        purchaseOrderService.approve(id);
    }

    // 退回采购订单
    @PostMapping("/{id}/reject")
    public void reject(@PathVariable Long id) {
        purchaseOrderService.reject(id);
    }

    // 取消采购订单
    @PostMapping("/{id}/cancel")
    public void cancel(@PathVariable Long id) {
        purchaseOrderService.cancel(id);
    }
    // 采购订单入库
    @PostMapping("/{id}/receive")
    public void receive(@PathVariable Long id) {
        purchaseOrderService.receive(id);
    }
    // 查询采购订单入库凭证
    @GetMapping("/{id}/receipt")
    public PurchaseReceipt findReceiptByOrderId(@PathVariable Long id){
        return purchaseOrderService.findReceiptByOrderId(id);
    }

}