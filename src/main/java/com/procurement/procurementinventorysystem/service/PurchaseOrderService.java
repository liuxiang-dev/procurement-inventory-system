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
import java.util.Set;
import java.util.HashSet;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderItemRequest;
import com.procurement.procurementinventorysystem.entity.Product;
import com.procurement.procurementinventorysystem.entity.PurchaseOrderItem;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderRemarkUpdateRequest;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderItemUpdateRequest;
@Service
public class PurchaseOrderService {

    private final SupplierMapper supplierMapper;
    private final ProductMapper productMapper;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final PurchaseOrderItemMapper purchaseOrderItemMapper;

    public PurchaseOrderService(
            SupplierMapper supplierMapper,
            ProductMapper productMapper,
            PurchaseOrderMapper purchaseOrderMapper,
            PurchaseOrderItemMapper purchaseOrderItemMapper) {
        this.supplierMapper = supplierMapper;
        this.productMapper = productMapper;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseOrderItemMapper = purchaseOrderItemMapper;
    }

    @Transactional
    public Long create(PurchaseOrderCreateRequest request){
        Supplier supplier = supplierMapper.findById(request.getSupplierId());
// 1. 校验供应商是否存在且启用
        if(supplier == null){
            throw new RuntimeException("供应商不存在");

        }

        if(supplier.getStatus() != 1){
            throw new RuntimeException("供应商已停用");
        }
// 2. 校验订单编号是否重复
        if(purchaseOrderMapper.countByCode(request.getOrderCode()) > 0){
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
        for(PurchaseOrderItemRequest itemRequest : request.getItems()){
            Long productId = itemRequest.getProductId();
            if(!productIds.add(productId)){
                throw new RuntimeException("订单中存在重复商品");
            }
            // 6. 校验商品是否存在且启用
            Product product = productMapper.findById(productId);
            if(product == null){
                throw new RuntimeException("商品不存在");
            }

            if(product.getStatus() != 1){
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
    public List<PurchaseOrder> findAll(){
        return purchaseOrderMapper.findAll();
    }

    // 查询指定采购订单的完整详情
    public PurchaseOrderDetailResponse findById(Long id){
        // 1. 查询订单主记录
        PurchaseOrder order = purchaseOrderMapper.findById(id);
        // 2. 检查订单是否存在
        if(order == null){
            throw new RuntimeException("订单不存在");
        }

        // 根据供应商ID查询供应商表
        Supplier supplier = supplierMapper.findById(order.getSupplierId());
        //根据订单ID查询订单明细表
        List<PurchaseOrderItem>  items = purchaseOrderItemMapper.findByOrderId(order.getId());

        //遍历订单明细，计算总金额
        BigDecimal totalAmount = BigDecimal.ZERO;

        for(PurchaseOrderItem item : items){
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
    private PurchaseOrder getEditableOrder(Long orderId){
        // 1. 查询订单主记录
        PurchaseOrder order = purchaseOrderMapper.findByIdForUpdate(orderId);        // 2. 判断订单是否存在
        if(order == null){
             throw new RuntimeException("订单不存在");
        }
        // 3. 判断订单状态是否为草稿
        if(order.getStatus() != 0){
            throw new RuntimeException("订单状态不为草稿，不可更改 ");
        }
        // 4. 返回订单实体
        return order;
    }

    // 修改草稿订单备注
    @Transactional
    public void updateRemark(
            Long orderId, PurchaseOrderRemarkUpdateRequest request){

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
    public void addItem(Long orderId, PurchaseOrderItemRequest request){
        // 1. 检查订单是否存在且允许编辑
        PurchaseOrder order = getEditableOrder(orderId);
        // 2. 获取请求中的商品ID
        Long productId = request.getProductId();
        // 3. 检查当前订单中是否已经存在该商品
        if(purchaseOrderItemMapper.countByOrderIdAndProductId(orderId, productId) >= 1){
            throw new RuntimeException("该订单已存在该商品");
        }
        // 4. 查询商品信息
        Product product =  productMapper.findById(productId);
        // 5. 检查商品是否存在
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }
        // 6. 检查商品是否启用
        if(product.getStatus() == 0){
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
    public void updateItem(Long orderId, Long itemId, PurchaseOrderItemUpdateRequest request){
        // 检查订单是否允许编辑
        getEditableOrder( orderId);
        // 更新指定订单的明细
        int rows = purchaseOrderItemMapper.updateItem(orderId, itemId, request.getQuantity(), request.getUnitPrice());
        if(rows != 1){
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


}