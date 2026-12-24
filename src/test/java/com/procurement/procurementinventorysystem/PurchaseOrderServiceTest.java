package com.procurement.procurementinventorysystem;

import com.procurement.procurementinventorysystem.dto.PurchaseOrderCreateRequest;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderItemRequest;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderDetailResponse;
import com.procurement.procurementinventorysystem.service.PurchaseOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import com.procurement.procurementinventorysystem.mapper.PurchaseOrderMapper;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import org.springframework.jdbc.core.JdbcTemplate;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderRemarkUpdateRequest;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderItemUpdateRequest;
import java.util.UUID;
import java.util.Map;
@SpringBootTest
class PurchaseOrderServiceTest {

    @Autowired  //	自动装配/让Spring自动提供Service对象
    private PurchaseOrderService purchaseOrderService;
    @Autowired
    private PurchaseOrderMapper purchaseOrderMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 测试正常创建包含两条商品明细的采购订单
    @Test
    @Transactional      //	在当前Spring测试中开启测试事务，默认在测试结束后回滚
    void shouldCreatePurchaseOrderSuccessfully() {

        // 1. 准备订单基本信息
        PurchaseOrderCreateRequest request = new PurchaseOrderCreateRequest();

        request.setOrderCode("JUnit-PO-001");
        request.setSupplierId(2L);
        request.setRemark("JUnit自动化测试");

// 2. 准备第一条商品明细
        PurchaseOrderItemRequest item1 = new PurchaseOrderItemRequest();

        item1.setProductId(1L);
        item1.setQuantity(new BigDecimal("2"));
        item1.setUnitPrice(new BigDecimal("4500.00"));

// 3. 准备第二条商品明细
        PurchaseOrderItemRequest item2 = new PurchaseOrderItemRequest();

        item2.setProductId(3L);
        item2.setQuantity(new BigDecimal("3"));
        item2.setUnitPrice(new BigDecimal("1500.00"));

// 4. 将两条明细加入订单
        request.setItems(List.of(item1, item2));//两个明细对象组织成一个不可修改的List集合，再赋值给订单请求DTO的items属性。
//5.创建采购订单
        Long orderId = purchaseOrderService.create(request);
        // 6. 查询刚刚创建的订单
        PurchaseOrderDetailResponse response = purchaseOrderService.findById(orderId);
        //验证订单主键回填成功
        assertNotNull(orderId);
    //8. 验证订单不为空
        assertNotNull(response);
        //9.验证订单状态为草稿
        assertEquals(0, response.getOrder().getStatus());
        //10.验证订单编号是否正确
        assertEquals("JUnit-PO-001", response.getOrder().getOrderCode());
        //11.验证订单是否包含两条商品明细
        assertEquals(2, response.getItems().size());
        // 12. 验证订单总金额
        BigDecimal expectedAmount = new BigDecimal("13500.00");
        assertEquals(0, expectedAmount.compareTo(response.getTotalAmount()));
    }

    // 验证重复商品导致订单创建失败时，事务是否正常回滚
    @Test
    void shouldRollbackWhenDuplicateProductExists() {

        // 准备订单基本信息
        PurchaseOrderCreateRequest request =
                new PurchaseOrderCreateRequest();

        request.setOrderCode("JUnit-PO-002");
        request.setSupplierId(2L);
        request.setRemark("事务回滚测试");

        // 第一条明细
        PurchaseOrderItemRequest item1 =
                new PurchaseOrderItemRequest();

        item1.setProductId(1L);
        item1.setQuantity(new BigDecimal("2"));
        item1.setUnitPrice(new BigDecimal("4500.00"));

        // 第二条明细故意使用相同的商品ID
        PurchaseOrderItemRequest item2 =
                new PurchaseOrderItemRequest();

        item2.setProductId(1L);
        item2.setQuantity(new BigDecimal("3"));
        item2.setUnitPrice(new BigDecimal("4500.00"));

        request.setItems(List.of(item1, item2));

        // 确认测试前不存在该订单
        assertEquals(0, purchaseOrderMapper.countByCode("JUnit-PO-002"));

        // 验证创建订单时是否抛出预期异常
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> purchaseOrderService.create(request)
        );

        assertEquals("订单中存在重复商品", exception.getMessage());

        // 验证事务回滚后数据库是否残留订单
        assertEquals(0,purchaseOrderMapper.countByCode("JUnit-PO-002"));
    }

    // 验证非草稿订单禁止修改备注
    @Test
    @Transactional
    void shouldRejectUpdateWhenOrderIsNotDraft() {

        // 准备测试订单
        PurchaseOrderCreateRequest request =
                new PurchaseOrderCreateRequest();

        request.setOrderCode("JUnit-PO-003");
        request.setSupplierId(2L);
        request.setRemark("原始备注");

        PurchaseOrderItemRequest item =
                new PurchaseOrderItemRequest();

        item.setProductId(1L);
        item.setQuantity(new BigDecimal("2"));
        item.setUnitPrice(new BigDecimal("4500.00"));

        request.setItems(List.of(item));

        Long orderId = purchaseOrderService.create(request);

        // 保留原测试及事务边界，使用真实提交动作进入待审核状态。
        purchaseOrderService.submit(orderId);
        assertEquals(1, purchaseOrderService.findById(orderId).getOrder().getStatus());

        // 准备修改备注的请求
        PurchaseOrderRemarkUpdateRequest updateRequest =
                new PurchaseOrderRemarkUpdateRequest();

        updateRequest.setRemark("尝试修改后的备注");

        // 验证非草稿订单被拒绝修改
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> purchaseOrderService.updateRemark(
                        orderId, updateRequest
                )
        );

        assertEquals("订单状态不为草稿，不可更改",
                exception.getMessage().trim());

        // 从数据库重新读取备注
        String remark = jdbcTemplate.queryForObject(
                "SELECT remark FROM purchase_orders WHERE id = ?",
                String.class,
                orderId
        );

        // 验证原备注没有被修改
        assertEquals("原始备注", remark);

    }

    // 创建独立的供应商、分类、商品及采购订单测试数据
    private Long createTestOrder() {

        // 生成唯一编码，避免重复执行测试时发生冲突
        String suffix = UUID.randomUUID().toString();

        // 1. 创建测试供应商
        String supplierCode = "SUP-" + suffix;

        jdbcTemplate.update("""
            INSERT INTO suppliers (supplier_code, name)
            VALUES (?, ?)
            """, supplierCode, "JUnit测试供应商");

        Long supplierId = jdbcTemplate.queryForObject("""
            SELECT id FROM suppliers
            WHERE supplier_code = ?
            """, Long.class, supplierCode);

        // 2. 创建测试商品分类
        String categoryName = "JUnit分类-" + suffix;

        jdbcTemplate.update("""
            INSERT INTO product_categories (name)
            VALUES (?)
            """, categoryName);

        Long categoryId = jdbcTemplate.queryForObject("""
            SELECT id FROM product_categories
            WHERE name = ?
            """, Long.class, categoryName);

        // 3. 创建两个测试商品
        String code1 = "P1-" + suffix;
        String code2 = "P2-" + suffix;

        jdbcTemplate.update("""
            INSERT INTO products
            (product_code, name, category_id, unit, reference_price)
            VALUES (?, ?, ?, ?, ?)
            """, code1, "测试键盘", categoryId, "个",
                new BigDecimal("120.00"));

        jdbcTemplate.update("""
            INSERT INTO products
            (product_code, name, category_id, unit, reference_price)
            VALUES (?, ?, ?, ?, ?)
            """, code2, "测试鼠标", categoryId, "个",
                new BigDecimal("60.00"));

        Long productId1 = jdbcTemplate.queryForObject("""
            SELECT id FROM products
            WHERE product_code = ?
            """, Long.class, code1);

        Long productId2 = jdbcTemplate.queryForObject("""
            SELECT id FROM products
            WHERE product_code = ?
            """, Long.class, code2);

        // 4. 构建采购订单请求
        PurchaseOrderCreateRequest request =
                new PurchaseOrderCreateRequest();

        request.setOrderCode("PO-" + suffix);
        request.setSupplierId(supplierId);
        request.setRemark("JUnit状态流转测试");

        // 5. 构建采购明细
        PurchaseOrderItemRequest item1 =
                new PurchaseOrderItemRequest();

        item1.setProductId(productId1);
        item1.setQuantity(new BigDecimal("10"));
        item1.setUnitPrice(new BigDecimal("100.00"));

        PurchaseOrderItemRequest item2 =
                new PurchaseOrderItemRequest();

        item2.setProductId(productId2);
        item2.setQuantity(new BigDecimal("20"));
        item2.setUnitPrice(new BigDecimal("50.00"));

        request.setItems(List.of(item1, item2));

        // 6. 通过真实业务方法创建草稿订单
        return purchaseOrderService.create(request);
    }

    // 验证订单提交、审核通过，以及审核与入库的业务隔离
    @Test
    @Transactional
    void shouldSubmitAndApproveOrderSuccessfully() {

        // 1. 创建独立测试订单
        Long orderId = createTestOrder();

        // 2. 验证初始状态为草稿
        PurchaseOrderDetailResponse before =
                purchaseOrderService.findById(orderId);

        assertEquals(0, before.getOrder().getStatus());
        assertEquals(2, before.getItems().size());

        BigDecimal expectedAmount = new BigDecimal("2000.00");

        assertEquals(0,
                expectedAmount.compareTo(before.getTotalAmount()));

        // 3. 保存状态流转前的订单明细
        List<Map<String, Object>> itemsBefore =
                jdbcTemplate.queryForList("""
                    SELECT *
                    FROM purchase_order_items
                    WHERE order_id = ?
                    ORDER BY product_id
                    """, orderId);

        // 4. 保存本订单涉及商品的原始库存
        List<Map<String, Object>> inventoryBefore =
                jdbcTemplate.queryForList("""
                    SELECT *
                    FROM inventory
                    WHERE product_id IN (
                        SELECT product_id
                        FROM purchase_order_items
                        WHERE order_id = ?
                    )
                    ORDER BY product_id
                    """, orderId);

        // 5. 提交订单，验证状态变为待审核
        purchaseOrderService.submit(orderId);

        PurchaseOrderDetailResponse submitted =
                purchaseOrderService.findById(orderId);

        assertEquals(1, submitted.getOrder().getStatus());

        // 6. 审核订单，验证状态变为已审核通过
        purchaseOrderService.approve(orderId);

        PurchaseOrderDetailResponse approved =
                purchaseOrderService.findById(orderId);

        assertEquals(2, approved.getOrder().getStatus());

        // 7. 验证订单金额及明细数量未发生变化
        assertEquals(2, approved.getItems().size());

        assertEquals(0,
                expectedAmount.compareTo(approved.getTotalAmount()));

        // 8. 验证订单明细没有被篡改
        List<Map<String, Object>> itemsAfter =
                jdbcTemplate.queryForList("""
                    SELECT *
                    FROM purchase_order_items
                    WHERE order_id = ?
                    ORDER BY product_id
                    """, orderId);

        assertEquals(itemsBefore, itemsAfter);

        // 9. 验证审核没有改变库存
        List<Map<String, Object>> inventoryAfter =
                jdbcTemplate.queryForList("""
                    SELECT *
                    FROM inventory
                    WHERE product_id IN (
                        SELECT product_id
                        FROM purchase_order_items
                        WHERE order_id = ?
                    )
                    ORDER BY product_id
                    """, orderId);

        assertEquals(inventoryBefore, inventoryAfter);

        // 10. 验证审核没有生成入库记录
        Integer receiptCount = jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM purchase_receipts
            WHERE order_id = ?
            """, Integer.class, orderId);

        assertEquals(0, receiptCount);
    }

    // 业务异常会将外层测试事务标记为 rollback-only；本测试只在事务内验证 SQL 结果，
    // 最终由 Spring Test 回滚，不提交测试事务，也不据此证明事务提交成功。
    @Test
    @Transactional
    void shouldRejectSubmittedEditsAndAllowResubmissionAfterReject() {
        Long orderId = createTestOrder();
        PurchaseOrderDetailResponse draft = purchaseOrderService.findById(orderId);
        assertEquals(0, draft.getOrder().getStatus());
        Long firstItemId = draft.getItems().get(0).getId();
        Long secondItemId = draft.getItems().get(1).getId();
        Long secondProductId = draft.getItems().get(1).getProductId();

        PurchaseOrderRemarkUpdateRequest remark = new PurchaseOrderRemarkUpdateRequest();
        remark.setRemark("退回后重新编辑的备注");
        PurchaseOrderItemUpdateRequest update = new PurchaseOrderItemUpdateRequest();
        update.setQuantity(new BigDecimal("12.500"));
        update.setUnitPrice(new BigDecimal("88.80"));
        PurchaseOrderItemRequest added = new PurchaseOrderItemRequest();
        added.setProductId(secondProductId);
        added.setQuantity(new BigDecimal("3.000"));
        added.setUnitPrice(new BigDecimal("40.00"));

        purchaseOrderService.submit(orderId);
        assertEquals(1, purchaseOrderService.findById(orderId).getOrder().getStatus());
        String notDraft = "订单状态不为草稿，不可更改";
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.updateRemark(orderId, remark));
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.updateItem(orderId, firstItemId, update));
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.deleteItem(orderId, secondItemId));
        // 精确断言草稿限制消息，不能把重复商品等其他异常算作通过。
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.addItem(orderId, added));

        // 真实退回后，备注及明细修改、删除、新增均应恢复可用。
        List<Map<String, Object>> submittedItems = readOrderItems(orderId);
        String submittedRemark = purchaseOrderService.findById(orderId).getOrder().getRemark();
        purchaseOrderService.reject(orderId);
        assertEquals(0, purchaseOrderService.findById(orderId).getOrder().getStatus());
        assertEquals(submittedRemark, purchaseOrderService.findById(orderId).getOrder().getRemark());
        assertEquals(submittedItems, readOrderItems(orderId));
        purchaseOrderService.updateRemark(orderId, remark);
        purchaseOrderService.updateItem(orderId, firstItemId, update);
        purchaseOrderService.deleteItem(orderId, secondItemId);
        assertEquals(1, readOrderItems(orderId).size());
        purchaseOrderService.addItem(orderId, added);

        PurchaseOrderDetailResponse edited = purchaseOrderService.findById(orderId);
        assertEquals(0, edited.getOrder().getStatus());
        assertEquals(remark.getRemark(), edited.getOrder().getRemark());
        assertEquals(2, edited.getItems().size());
        var first = edited.getItems().stream()
                .filter(item -> item.getId().equals(firstItemId)).findFirst().orElseThrow();
        var second = edited.getItems().stream()
                .filter(item -> item.getProductId().equals(secondProductId)).findFirst().orElseThrow();
        assertEquals(0, update.getQuantity().compareTo(first.getQuantity()));
        assertEquals(0, update.getUnitPrice().compareTo(first.getUnitPrice()));
        assertNotEquals(secondItemId, second.getId());
        assertEquals(0, added.getQuantity().compareTo(second.getQuantity()));
        assertEquals(0, added.getUnitPrice().compareTo(second.getUnitPrice()));
        BigDecimal expectedAmount = new BigDecimal("1230.00");
        assertEquals(0, expectedAmount.compareTo(edited.getTotalAmount()));

        List<Map<String, Object>> editedItems = readOrderItems(orderId);
        purchaseOrderService.submit(orderId);
        PurchaseOrderDetailResponse resubmitted = purchaseOrderService.findById(orderId);
        assertEquals(1, resubmitted.getOrder().getStatus());
        assertEquals(remark.getRemark(), resubmitted.getOrder().getRemark());
        assertEquals(editedItems, readOrderItems(orderId));
        assertEquals(0, expectedAmount.compareTo(resubmitted.getTotalAmount()));
    }

    // 真实业务动作完成草稿校验和取消；异常后的测试事务最终统一回滚。
    @Test
    @Transactional
    void shouldRejectDraftApprovalAndPreventChangesAfterCancellation() {
        Long orderId = createTestOrder();
        PurchaseOrderDetailResponse draft = purchaseOrderService.findById(orderId);
        assertEquals(0, draft.getOrder().getStatus());
        Long itemId = draft.getItems().get(0).getId();
        List<Map<String, Object>> originalItems = readOrderItems(orderId);

        assertRejectedWithoutChanges(orderId, "只有待审核订单才能审核通过",
                () -> purchaseOrderService.approve(orderId));
        assertEquals(0, purchaseOrderService.findById(orderId).getOrder().getStatus());
        purchaseOrderService.cancel(orderId);
        assertEquals(4, purchaseOrderService.findById(orderId).getOrder().getStatus());
        assertEquals(originalItems, readOrderItems(orderId));

        PurchaseOrderRemarkUpdateRequest remark = new PurchaseOrderRemarkUpdateRequest();
        remark.setRemark("取消后不应保存的备注");
        PurchaseOrderItemUpdateRequest update = new PurchaseOrderItemUpdateRequest();
        update.setQuantity(new BigDecimal("99"));
        update.setUnitPrice(new BigDecimal("1.00"));
        PurchaseOrderItemRequest added = new PurchaseOrderItemRequest();
        added.setProductId(draft.getItems().get(0).getProductId());
        added.setQuantity(new BigDecimal("1"));
        added.setUnitPrice(new BigDecimal("1.00"));

        String notDraft = "订单状态不为草稿，不可更改";
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.submit(orderId));
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.updateRemark(orderId, remark));
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.updateItem(orderId, itemId, update));
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.deleteItem(orderId, itemId));
        assertRejectedWithoutChanges(orderId, notDraft,
                () -> purchaseOrderService.addItem(orderId, added));

        // 取消只改变状态，订单仍应正常查询，备注、明细及金额全部保留。
        PurchaseOrderDetailResponse cancelled = purchaseOrderService.findById(orderId);
        assertEquals(orderId, cancelled.getOrder().getId());
        assertEquals(4, cancelled.getOrder().getStatus());
        assertEquals(draft.getOrder().getOrderCode(), cancelled.getOrder().getOrderCode());
        assertEquals(draft.getOrder().getRemark(), cancelled.getOrder().getRemark());
        assertEquals(originalItems, readOrderItems(orderId));
        assertEquals(2, cancelled.getItems().size());
        assertEquals(0, draft.getTotalAmount().compareTo(cancelled.getTotalAmount()));
    }

    private List<Map<String, Object>> readOrderItems(Long orderId) {
        return jdbcTemplate.queryForList("""
                SELECT * FROM purchase_order_items
                WHERE order_id = ? ORDER BY id
                """, orderId);
    }

    // 每次失败都直接重新查询数据库，比较包括状态、备注、时间戳和明细的完整记录。
    private void assertRejectedWithoutChanges(Long orderId, String expectedMessage,
                                               org.junit.jupiter.api.function.Executable action) {
        Map<String, Object> orderBefore = jdbcTemplate.queryForMap(
                "SELECT * FROM purchase_orders WHERE id = ?", orderId);
        List<Map<String, Object>> itemsBefore = readOrderItems(orderId);
        RuntimeException exception = assertThrowsExactly(RuntimeException.class, action);
        assertEquals(expectedMessage, exception.getMessage().trim());
        assertEquals(orderBefore, jdbcTemplate.queryForMap(
                "SELECT * FROM purchase_orders WHERE id = ?", orderId));
        assertEquals(itemsBefore, readOrderItems(orderId));
    }

}
