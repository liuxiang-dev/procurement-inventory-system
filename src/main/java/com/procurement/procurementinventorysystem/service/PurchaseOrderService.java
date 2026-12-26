package com.procurement.procurementinventorysystem.service;
import java.math.BigDecimal;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderCreateRequest;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderDetailResponse;
import com.procurement.procurementinventorysystem.entity.PurchaseOrder;
import com.procurement.procurementinventorysystem.entity.Supplier;
import com.procurement.procurementinventorysystem.mapper.ProductMapper;
import com.procurement.procurementinventorysystem.mapper.SupplierMapper;
import com.procurement.procurementinventorysystem.mapper.PurchaseOrderMapper;
import com.procurement.procurementinventorysystem.mapper.PurchaseOrderItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderItemRequest;
import com.procurement.procurementinventorysystem.entity.Product;
import com.procurement.procurementinventorysystem.entity.PurchaseOrderItem;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderRemarkUpdateRequest;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderItemUpdateRequest;
import com.procurement.procurementinventorysystem.mapper.InventoryMapper;
import com.procurement.procurementinventorysystem.mapper.PurchaseReceiptMapper;
import java.util.Comparator;
import com.procurement.procurementinventorysystem.entity.PurchaseReceipt;
@Service
public class PurchaseOrderService {

    private final SupplierMapper supplierMapper;
    private final ProductMapper productMapper;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final PurchaseOrderItemMapper purchaseOrderItemMapper;
    private final InventoryMapper inventoryMapper;
    private final PurchaseReceiptMapper purchaseReceiptMapper;
    public PurchaseOrderService(
            SupplierMapper supplierMapper,
            ProductMapper productMapper,
            PurchaseOrderMapper purchaseOrderMapper,
            PurchaseOrderItemMapper purchaseOrderItemMapper,
            InventoryMapper inventoryMapper,
            PurchaseReceiptMapper purchaseReceiptMapper) {

        this.supplierMapper = supplierMapper;
        this.productMapper = productMapper;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseOrderItemMapper = purchaseOrderItemMapper;
        this.inventoryMapper = inventoryMapper;
        this.purchaseReceiptMapper = purchaseReceiptMapper;
    }
    @Transactional
    public Long create(PurchaseOrderCreateRequest request) {
        Supplier supplier = supplierMapper.findById(request.getSupplierId());
// 1. 校验供应商是否存在且启用
        if (supplier == null) {
            throw new RuntimeException("供应商不存在");

        }

        if (supplier.getStatus() != 1) {
            throw new RuntimeException("供应商已停用");
        }
// 2. 校验订单编号是否重复
        if (purchaseOrderMapper.countByCode(request.getOrderCode()) > 0) {
            throw new RuntimeException("订单编号已存在");
        }
        // 3. 构建并保存草稿订单主记录

        PurchaseOrder order = new PurchaseOrder();

        order.setOrderCode(request.getOrderCode());
        order.setSupplierId(request.getSupplierId());
        order.setRemark(request.getRemark());
        order.setStatus(0);
// 4. 获取并校验数据库回填的订单主键

        if (purchaseOrderMapper.insert(order) != 1) {
            throw new RuntimeException("订单插入失败");
        }

        Long orderId = order.getId();

        if (orderId == null) {
            throw new RuntimeException("订单主键回填失败");
        }

        Set<Long> productIds = new HashSet<>();

        // 5. 遍历订单明细，检查商品是否重复
        for (PurchaseOrderItemRequest itemRequest : request.getItems()) {
            Long productId = itemRequest.getProductId();
            if (!productIds.add(productId)) {
                throw new RuntimeException("订单中存在重复商品");
            }
            // 6. 校验商品是否存在且启用
            Product product = productMapper.findById(productId);
            if (product == null) {
                throw new RuntimeException("商品不存在");
            }

            if (product.getStatus() != 1) {
                throw new RuntimeException("商品未启用");
            }
            // 7. 构建订单明细实体
            PurchaseOrderItem item =
                    buildOrderItem(orderId, product, itemRequest);

// 8. 保存订单明细
            if (purchaseOrderItemMapper.insert(item) != 1) {
                throw new RuntimeException("订单明细插入失败");
            }
        }
        // 9. 返回创建成功的订单ID
        return orderId;

    }

    //查询全部采购订单
    public List<PurchaseOrder> findAll() {
        return purchaseOrderMapper.findAll();
    }

    // 查询指定采购订单的完整详情
    public PurchaseOrderDetailResponse findById(Long id) {
        // 1. 查询订单主记录
        PurchaseOrder order = purchaseOrderMapper.findById(id);
        // 2. 检查订单是否存在
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }

        // 根据供应商ID查询供应商表
        Supplier supplier = supplierMapper.findById(order.getSupplierId());
        //根据订单ID查询订单明细表
        List<PurchaseOrderItem> items = purchaseOrderItemMapper.findByOrderId(order.getId());

        //遍历订单明细，计算总金额
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (PurchaseOrderItem item : items) {
            //获取采购数量
            BigDecimal quantity = item.getQuantity();
            //获取当前商品的采购价格
            BigDecimal unitPrice = item.getUnitPrice();
            //计算当前明细总金额
            BigDecimal amount = quantity.multiply(unitPrice);

            //将当前明细累加到订单总金额
            totalAmount = totalAmount.add(amount);
        }
        //构建订单详情响应DTO
        PurchaseOrderDetailResponse response = new PurchaseOrderDetailResponse();
        response.setOrder(order);
        response.setSupplierName(supplier.getName());
        response.setItems(items);
        response.setTotalAmount(totalAmount);

        return response;
    }

    // 查询订单并检查是否允许编辑
    private PurchaseOrder getEditableOrder(Long orderId) {

        PurchaseOrder order = getLockedOrder(orderId);
        //  判断订单状态是否为草稿
        if (order.getStatus() != 0) {
            throw new RuntimeException("订单状态不为草稿，不可更改 ");
        }
        // 4. 返回订单实体
        return order;
    }

    // 修改草稿订单备注
    @Transactional
    public void updateRemark(
            Long orderId, PurchaseOrderRemarkUpdateRequest request) {

        // 1. 检查订单是否存在且允许编辑
        getEditableOrder(orderId);
        // 2. 执行备注更新
        int result = purchaseOrderMapper.updateRemark(orderId, request.getRemark());
        // 3. 检查更新结果
        if (result != 1) {
            throw new RuntimeException("订单备注更新失败");
        }
    }

    // 向草稿订单新增商品明细
    @Transactional
    public void addItem(Long orderId, PurchaseOrderItemRequest request) {
        // 1. 检查订单是否存在且允许编辑
        PurchaseOrder order = getEditableOrder(orderId);
        // 2. 获取请求中的商品ID
        Long productId = request.getProductId();
        // 3. 检查当前订单中是否已经存在该商品
        if (purchaseOrderItemMapper.countByOrderIdAndProductId(orderId, productId) >= 1) {
            throw new RuntimeException("该订单已存在该商品");
        }
        // 4. 查询商品信息
        Product product = productMapper.findById(productId);
        // 5. 检查商品是否存在
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }
        // 6. 检查商品是否启用
        if (product.getStatus() == 0) {
            throw new RuntimeException("商品未启用");
        }
        // 7. 构建订单明细实体
        PurchaseOrderItem item =
                buildOrderItem(orderId, product, request);
        // 8. 保存订单明细
        if (purchaseOrderItemMapper.insert(item) != 1) {
            throw new RuntimeException("订单明细插入失败");
        }
    }

    // 构建采购订单明细实体，保存商品历史快照
    private PurchaseOrderItem buildOrderItem(
            Long orderId,
            Product product,
            PurchaseOrderItemRequest request) {

        PurchaseOrderItem item = new PurchaseOrderItem();

        // 设置所属订单及商品ID
        item.setOrderId(orderId);
        item.setProductId(product.getId());

        // 保存商品历史快照
        item.setProductName(product.getName());
        item.setUnit(product.getUnit());

        // 保存实际采购数量及单价
        item.setQuantity(request.getQuantity());
        item.setUnitPrice(request.getUnitPrice());

        return item;
    }

    // 修改草稿订单明细的采购数量及单价
    @Transactional
    public void updateItem(Long orderId, Long itemId, PurchaseOrderItemUpdateRequest request) {
        // 检查订单是否允许编辑
        getEditableOrder(orderId);
        // 更新指定订单的明细
        int rows = purchaseOrderItemMapper.updateItem(orderId, itemId, request.getQuantity(), request.getUnitPrice());
        if (rows != 1) {
            throw new RuntimeException("订单明细更新失败");
        }
    }

    // 删除草稿订单中的指定明细
    @Transactional
    public void deleteItem(Long orderId, Long itemId) {

        getEditableOrder(orderId);

        // 订单至少保留一条商品明细
        if (purchaseOrderItemMapper.countByOrderId(orderId) <= 1) {
            throw new RuntimeException("订单至少需要保留一条商品明细");
        }

        int rows = purchaseOrderItemMapper.deleteItem(orderId, itemId);

        if (rows != 1) {
            throw new RuntimeException("订单明细不存在或不属于该订单");
        }
    }

    //判断订单是否存在
    private PurchaseOrder getLockedOrder(Long orderId) {
        // 1. 查询订单主记录
        PurchaseOrder order = purchaseOrderMapper.findByIdForUpdate(orderId);
        // 2. 判断订单是否存在
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        return order;
    }

    // 提交采购订单
    @Transactional
    public void submit(Long orderId) {
        // 锁定订单，检查订单是否存在且处于草稿状态
        PurchaseOrder order = getEditableOrder(orderId);
        // 查询订单明细，禁止提交没有商品的订单
        List<PurchaseOrderItem> items = purchaseOrderItemMapper.findByOrderId(orderId);
        if (items.isEmpty()) {
            throw new RuntimeException("订单明细不能为空");
        }
        // 重新检查供应商是否存在且处于启用状态
        Long supplierId = order.getSupplierId();
        Supplier supplier = supplierMapper.findById(supplierId);
        if (supplier == null || supplier.getStatus() != 1) {
            throw new RuntimeException("供应商不存在或状态为零");
        }

        // 逐条检查采购明细对应的商品是否仍然存在且启用
        for (PurchaseOrderItem item : items) {
            Long productId = item.getProductId();

            //  校验商品是否存在且启用
            Product product = productMapper.findById(productId);
            if (product == null) {
                throw new RuntimeException("商品不存在");
            }

            if (product.getStatus() != 1) {
                throw new RuntimeException("商品未启用");
            }
        }
        //将订单从草稿状态，更新为待审核.0-->1
        int rows = purchaseOrderMapper.updateStatus(orderId, 0, 1);
        // 确保仅有一条订单记录更新成功
        if (rows != 1){
            throw new RuntimeException("订单提交失败，订单状态异常");
        }
    }

    // 审核通过采购订单
    @Transactional
    public void approve(Long orderId) {

        // 锁定订单并检查是否存在
        PurchaseOrder order = getLockedOrder(orderId);

        // 只有待审核订单才允许审核通过
        if (order.getStatus() != 1) {
            throw new RuntimeException("只有待审核订单才能审核通过");
        }

        // 将订单状态从待审核更新为已审核通过
        int rows = purchaseOrderMapper.updateStatus(orderId, 1, 2);

        if (rows != 1) {
            throw new RuntimeException("订单审核失败，订单状态异常");
        }
    }
    //退回采购订单
    @Transactional
    public void reject(Long orderId){
        // 锁定订单并检查是否存在
        PurchaseOrder order = getLockedOrder(orderId);
        // 只有待审核订单才允许退回
        if(order.getStatus() != 1){
            throw new RuntimeException("只有待审核订单才能退回");
        }
        // 将订单状态恢复为草稿，允许重新编辑
        int rows = purchaseOrderMapper.updateStatus(orderId, 1, 0);
        if (rows != 1) {
            throw new RuntimeException("订单退回失败，订单状态异常");
        }
    }

    // 取消采购订单
    @Transactional
    public void cancel(Long orderId) {

        // 锁定订单，只有草稿状态才允许取消
        getEditableOrder(orderId);

        // 将订单状态从草稿更新为已取消
        int rows = purchaseOrderMapper.updateStatus(orderId, 0, 4);

        if (rows != 1) {
            throw new RuntimeException("订单取消失败，订单状态异常");
        }
    }

    // 采购订单入库
    @Transactional
    public void receive(Long orderId){
        //1. 锁定订单，并检查订单是否存在
        PurchaseOrder order = getLockedOrder(orderId);
        // 2. 检查订单是否已经审核通过
        if(order.getStatus() != 2){
            throw new IllegalStateException("只有已审核通过的订单才能入库");
        }
        //3. 查询该订单的全部明细
        List<PurchaseOrderItem> items = purchaseOrderItemMapper.findByOrderId(orderId);
        // 4. 检查订单明细是否为空
        if(items.isEmpty()){
            throw new IllegalStateException("订单明细不能为空");
        }
        // 5. 逐条校验采购订单明细
        for (PurchaseOrderItem item : items){
            // 5.1 检查采购数量是否合法
            if(item.getQuantity() == null || item.getQuantity().compareTo(BigDecimal.ZERO) <= 0){
                throw new IllegalStateException("商品数量不合法");
            }
            // 5.2 根据商品ID查询商品，并检查是否存在
            Product product = productMapper.findById(item.getProductId());
            if (product == null) {
                throw new IllegalStateException("订单中的商品不存在");
            }
            // 5.3 检查订单明细单位与当前商品单位是否一致
            if(! Objects.equals(item.getUnit(), product.getUnit())){
                throw new IllegalStateException("订单明细单位与当前商品单位不一致");
            }
        }
        // 6. 生成入库凭证
        int receiptRows = purchaseReceiptMapper.insert(orderId);
        if (receiptRows != 1){
            throw new IllegalStateException("入库凭证生成失败");
        }
        // 7. 按商品ID升序排列，降低并发入库时的死锁风险
        items.sort(Comparator.comparing(PurchaseOrderItem::getProductId));
        // 8. 逐条增加商品库存
        for (PurchaseOrderItem item : items){
            int inventoryRows = inventoryMapper.increaseStock(item.getProductId(), item.getQuantity());
            if(inventoryRows != 1 && inventoryRows != 2){
                throw new IllegalStateException("库存更新失败");
            }
        }
        // 9. 将订单状态从已审核通过更新为已入库
        int rows = purchaseOrderMapper.updateStatus(orderId, 2, 3);
        if(rows != 1){
            throw new IllegalStateException("订单状态更新失败");
        }

    }

    // 根据订单ID查询入库凭证
    public PurchaseReceipt findReceiptByOrderId(Long orderId){
        // 1. 查询入库凭证
        PurchaseReceipt purchaseReceipt = purchaseReceiptMapper.findByOrderId(orderId);
        // 2. 判断入库凭证是否存在
        if(purchaseReceipt == null){
            throw new IllegalStateException("入库凭证不存在");
        }
        // 3. 返回入库凭证
        return purchaseReceipt;
    }

}