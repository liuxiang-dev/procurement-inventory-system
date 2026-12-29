package com.procurement.procurementinventorysystem;

import com.procurement.procurementinventorysystem.dto.PurchaseOrderCreateRequest;
import com.procurement.procurementinventorysystem.dto.PurchaseOrderItemRequest;
import com.procurement.procurementinventorysystem.entity.Inventory;
import com.procurement.procurementinventorysystem.entity.Product;
import com.procurement.procurementinventorysystem.entity.PurchaseReceipt;
import com.procurement.procurementinventorysystem.exception.ProductNotFoundException;
import com.procurement.procurementinventorysystem.mapper.InventoryMapper;
import com.procurement.procurementinventorysystem.mapper.ProductMapper;
import com.procurement.procurementinventorysystem.mapper.PurchaseReceiptMapper;
import com.procurement.procurementinventorysystem.service.InventoryService;
import com.procurement.procurementinventorysystem.service.ProductService;
import com.procurement.procurementinventorysystem.service.PurchaseOrderService;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DataTruncation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 第10步：采购入库与库存更新验收测试。
 * 全部使用真实MySQL与真实Service，测试数据使用唯一编码并在@AfterEach中清理。
 */
@SpringBootTest
class Step10ReceiptInventoryTest {

    @Autowired private PurchaseOrderService purchaseOrderService;
    @Autowired private ProductService productService;
    @Autowired private InventoryService inventoryService;
    @Autowired private ProductMapper productMapper;
    @Autowired private InventoryMapper inventoryMapper;
    @Autowired private PurchaseReceiptMapper purchaseReceiptMapper;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    private final List<Long> supplierIds = new ArrayList<>();
    private final List<Long> categoryIds = new ArrayList<>();
    private final List<Long> productIds = new ArrayList<>();
    private final List<Long> orderIds = new ArrayList<>();

    @BeforeEach
    void resetRegistry() {
        supplierIds.clear();
        categoryIds.clear();
        productIds.clear();
        orderIds.clear();
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @AfterEach
    void cleanup() {
        for (Long orderId : orderIds) {
            jdbcTemplate.update("DELETE FROM purchase_receipts WHERE order_id = ?", orderId);
            jdbcTemplate.update("DELETE FROM purchase_order_items WHERE order_id = ?", orderId);
            jdbcTemplate.update("DELETE FROM purchase_orders WHERE id = ?", orderId);
        }
        for (Long productId : productIds) {
            jdbcTemplate.update("DELETE FROM inventory WHERE product_id = ?", productId);
            jdbcTemplate.update("DELETE FROM products WHERE id = ?", productId);
        }
        for (Long categoryId : categoryIds) {
            jdbcTemplate.update("DELETE FROM product_categories WHERE id = ?", categoryId);
        }
        for (Long supplierId : supplierIds) {
            jdbcTemplate.update("DELETE FROM suppliers WHERE id = ?", supplierId);
        }
        supplierIds.clear();
        categoryIds.clear();
        productIds.clear();
        orderIds.clear();
    }

    private String unique() {
        return "S10-" + UUID.randomUUID().toString().substring(0, 12);
    }

    private Long createSupplier() {
        String code = "SUP-" + unique();
        jdbcTemplate.update("INSERT INTO suppliers (supplier_code, name) VALUES (?, ?)",
                code, "第10步测试供应商");
        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM suppliers WHERE supplier_code = ?", Long.class, code);
        supplierIds.add(id);
        return id;
    }

    private Long createCategory() {
        String name = "CAT-" + unique();
        jdbcTemplate.update("INSERT INTO product_categories (name) VALUES (?)", name);
        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM product_categories WHERE name = ?", Long.class, name);
        categoryIds.add(id);
        return id;
    }

    private Long createProduct(Long categoryId, String name, String unit, String price) {
        String code = "PRD-" + unique();
        jdbcTemplate.update("""
                INSERT INTO products (product_code, name, category_id, unit, reference_price)
                VALUES (?, ?, ?, ?, ?)
                """, code, name, categoryId, unit, new BigDecimal(price));
        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM products WHERE product_code = ?", Long.class, code);
        productIds.add(id);
        return id;
    }

    private Long createOrder(Long supplierId, String orderCode, ItemSpec... specs) {
        PurchaseOrderCreateRequest request = new PurchaseOrderCreateRequest();
        request.setOrderCode(orderCode);
        request.setSupplierId(supplierId);
        request.setRemark("第10步自动化测试");
        List<PurchaseOrderItemRequest> items = new ArrayList<>();
        for (ItemSpec spec : specs) {
            PurchaseOrderItemRequest item = new PurchaseOrderItemRequest();
            item.setProductId(spec.productId());
            item.setQuantity(spec.quantity());
            item.setUnitPrice(spec.unitPrice());
            items.add(item);
        }
        request.setItems(items);
        Long orderId = purchaseOrderService.create(request);
        orderIds.add(orderId);
        return orderId;
    }

    private record ItemSpec(Long productId, BigDecimal quantity, BigDecimal unitPrice) {
    }

    private int orderStatus(Long orderId) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM purchase_orders WHERE id = ?", Integer.class, orderId);
    }

    private BigDecimal inventoryQuantity(Long productId) {
        return jdbcTemplate.queryForObject(
                "SELECT quantity FROM inventory WHERE product_id = ?", BigDecimal.class, productId);
    }

    private int inventoryRowCount(Long productId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory WHERE product_id = ?", Integer.class, productId);
    }

    private int receiptCount(Long orderId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM purchase_receipts WHERE order_id = ?", Integer.class, orderId);
    }

    private List<Map<String, Object>> orderItems(Long orderId) {
        return jdbcTemplate.queryForList(
                "SELECT * FROM purchase_order_items WHERE order_id = ? ORDER BY id", orderId);
    }

    private void assertOrderAndInventoryUnchanged(Long orderId, int expectedStatus,
                                                  Long productId, BigDecimal expectedQuantity) {
        assertEquals(expectedStatus, orderStatus(orderId));
        if (expectedQuantity == null) {
            assertEquals(0, inventoryRowCount(productId));
        } else {
            assertEquals(0, expectedQuantity.compareTo(inventoryQuantity(productId)));
        }
        assertEquals(0, receiptCount(orderId));
    }

    // ========== 三、商品单位测试 ==========

    @Test
    void productUnitShouldBeCreatedAndImmutableOnUpdate() throws Exception {
        Long categoryId = createCategory();
        Product product = new Product();
        product.setProductCode("PRD-" + unique());
        product.setName("测试单位商品");
        product.setCategoryId(categoryId);
        product.setUnit("箱");
        product.setReferencePrice(new BigDecimal("120.00"));
        assertEquals(1, productService.create(product));
        Long productId = jdbcTemplate.queryForObject(
                "SELECT id FROM products WHERE product_code = ?", Long.class, product.getProductCode());
        productIds.add(productId);

        assertEquals("箱", jdbcTemplate.queryForObject(
                "SELECT unit FROM products WHERE id = ?", String.class, productId));

        // 普通字段修改成功
        Product normalUpdate = new Product();
        normalUpdate.setId(productId);
        normalUpdate.setProductCode(product.getProductCode());
        normalUpdate.setName("测试单位商品-改名");
        normalUpdate.setCategoryId(categoryId);
        normalUpdate.setUnit("箱");
        normalUpdate.setReferencePrice(new BigDecimal("135.50"));
        assertEquals(1, productService.update(normalUpdate));
        assertEquals("测试单位商品-改名", jdbcTemplate.queryForObject(
                "SELECT name FROM products WHERE id = ?", String.class, productId));
        assertEquals(0, new BigDecimal("135.50").compareTo(jdbcTemplate.queryForObject(
                "SELECT reference_price FROM products WHERE id = ?", BigDecimal.class, productId)));
        assertEquals("箱", jdbcTemplate.queryForObject(
                "SELECT unit FROM products WHERE id = ?", String.class, productId));

        // 尝试修改单位，业务层拒绝
        Product unitUpdate = new Product();
        unitUpdate.setId(productId);
        unitUpdate.setProductCode(product.getProductCode());
        unitUpdate.setName("测试单位商品-改名");
        unitUpdate.setCategoryId(categoryId);
        unitUpdate.setUnit("个");
        unitUpdate.setReferencePrice(new BigDecimal("135.50"));
        IllegalArgumentException ex = assertThrowsExactly(
                IllegalArgumentException.class, () -> productService.update(unitUpdate));
        assertEquals("商品单位不允许修改", ex.getMessage());
        assertEquals("箱", jdbcTemplate.queryForObject(
                "SELECT unit FROM products WHERE id = ?", String.class, productId));

        // 直接调用Mapper普通更新SQL传入不同unit，确认SQL不包含unit字段
        assertEquals(1, productMapper.update(unitUpdate));
        assertEquals("箱", jdbcTemplate.queryForObject(
                "SELECT unit FROM products WHERE id = ?", String.class, productId));
        String mapperSource = Files.readString(Path.of(
                "src/main/java/com/procurement/procurementinventorysystem/mapper/ProductMapper.java"));
        String updateSql = mapperSource.substring(mapperSource.indexOf("@Update(\"\"\""),
                mapperSource.indexOf("int update(Product product)"));
        assertFalse(updateSql.contains("unit"), "ProductMapper.update SQL不应包含unit字段");
    }

    // ========== 四、库存Mapper测试 ==========

    @Test
    void inventoryMapperShouldAccumulateStockInSingleRow() {
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "库存Mapper测试商品", "个", "10.00");

        assertNull(inventoryMapper.findByProductId(productId));
        assertEquals(0, inventoryRowCount(productId));

        int firstRows = inventoryMapper.increaseStock(productId, new BigDecimal("5"));
        BigDecimal firstQty = inventoryQuantity(productId);
        assertEquals(0, new BigDecimal("5.000").compareTo(firstQty));

        int secondRows = inventoryMapper.increaseStock(productId, new BigDecimal("10"));
        BigDecimal secondQty = inventoryQuantity(productId);
        assertEquals(0, new BigDecimal("15.000").compareTo(secondQty));
        assertEquals(1, inventoryRowCount(productId));

        // 记录实际SQL影响行数
        System.out.println("[Step10] increaseStock affected rows: first=" + firstRows
                + ", second=" + secondRows);
        assertEquals(1, firstRows, "首次插入库存的影响行数应为1");
        assertEquals(2, secondRows, "ON DUPLICATE KEY UPDATE更新库存的影响行数应为2");

        Inventory inventory = inventoryMapper.findByProductId(productId);
        assertNotNull(inventory);
        assertNotNull(inventory.getId());
        assertEquals(productId, inventory.getProductId());
        assertEquals(0, new BigDecimal("15.000").compareTo(inventory.getQuantity()));
        assertNotNull(inventory.getUpdatedAt());
    }

    @Test
    void inventoryMapperShouldAccumulateDecimalQuantity() {
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "小数库存测试商品", "千克", "8.00");

        assertEquals(1, inventoryMapper.increaseStock(productId, new BigDecimal("1.250")));
        assertEquals(2, inventoryMapper.increaseStock(productId, new BigDecimal("0.375")));
        assertEquals(0, new BigDecimal("1.625").compareTo(inventoryQuantity(productId)));
        assertEquals(1, inventoryRowCount(productId));
        assertEquals(0, new BigDecimal("1.625").compareTo(
                inventoryMapper.findByProductId(productId).getQuantity()));
    }

    // ========== 五、入库凭证Mapper测试 ==========

    @Test
    void purchaseReceiptMapperShouldInsertFindAndEnforceUniqueConstraint() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "凭证Mapper测试商品", "个", "30.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("2"), new BigDecimal("30.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);

        assertNull(purchaseReceiptMapper.findByOrderId(orderId));
        assertEquals(1, purchaseReceiptMapper.insert(orderId));

        PurchaseReceipt receipt = purchaseReceiptMapper.findByOrderId(orderId);
        assertNotNull(receipt);
        assertNotNull(receipt.getId());
        assertEquals(orderId, receipt.getOrderId());
        assertNotNull(receipt.getReceivedAt());
        Map<String, Object> dbRow = jdbcTemplate.queryForMap(
                "SELECT * FROM purchase_receipts WHERE order_id = ?", orderId);
        assertEquals(((Number) dbRow.get("id")).longValue(), receipt.getId());
        assertEquals(dbRow.get("received_at"), receipt.getReceivedAt());

        assertThrowsExactly(DuplicateKeyException.class,
                () -> purchaseReceiptMapper.insert(orderId));
        assertEquals(1, receiptCount(orderId));
    }

    // ========== 六、完整正常入库测试（无@Transactional，Service自行提交） ==========

    @Test
    void shouldReceiveApprovedOrderAndCommitRealChanges() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long keyboardId = createProduct(categoryId, "测试键盘", "个", "120.00");
        Long mouseId = createProduct(categoryId, "测试鼠标", "个", "60.00");

        // 预置键盘库存5，鼠标初始无库存记录
        jdbcTemplate.update("INSERT INTO inventory (product_id, quantity) VALUES (?, ?)",
                keyboardId, new BigDecimal("5.000"));
        assertEquals(0, inventoryRowCount(mouseId));

        try {
            Long orderId = createOrder(supplierId, "PO-" + unique(),
                    new ItemSpec(keyboardId, new BigDecimal("10"), new BigDecimal("100.00")),
                    new ItemSpec(mouseId, new BigDecimal("20"), new BigDecimal("50.00")));
            List<Map<String, Object>> itemsBefore = orderItems(orderId);
            assertEquals(2, itemsBefore.size());

            purchaseOrderService.submit(orderId);
            assertEquals(1, orderStatus(orderId));
            assertEquals(0, new BigDecimal("5.000").compareTo(inventoryQuantity(keyboardId)));
            assertEquals(0, inventoryRowCount(mouseId));
            assertEquals(0, receiptCount(orderId));

            purchaseOrderService.approve(orderId);
            assertEquals(2, orderStatus(orderId));
            assertEquals(0, new BigDecimal("5.000").compareTo(inventoryQuantity(keyboardId)));
            assertEquals(0, inventoryRowCount(mouseId));
            assertEquals(0, receiptCount(orderId));

            purchaseOrderService.receive(orderId);

            // Service返回后使用JdbcTemplate独立查询真实提交结果
            assertEquals(3, orderStatus(orderId));
            assertEquals(0, new BigDecimal("15.000").compareTo(inventoryQuantity(keyboardId)));
            assertEquals(0, new BigDecimal("20.000").compareTo(inventoryQuantity(mouseId)));
            assertEquals(1, inventoryRowCount(keyboardId));
            assertEquals(1, inventoryRowCount(mouseId));
            assertEquals(1, receiptCount(orderId));
            PurchaseReceipt receipt = purchaseReceiptMapper.findByOrderId(orderId);
            assertNotNull(receipt);
            assertNotNull(receipt.getId());
            assertNotNull(receipt.getReceivedAt());

            BigDecimal totalAmount = jdbcTemplate.queryForObject("""
                    SELECT SUM(quantity * unit_price) FROM purchase_order_items WHERE order_id = ?
                    """, BigDecimal.class, orderId);
            assertEquals(0, new BigDecimal("2000.00").compareTo(totalAmount));
            assertEquals(itemsBefore, orderItems(orderId), "订单明细快照不应被入库修改");
            assertEquals("测试键盘", itemsBefore.stream()
                    .filter(i -> i.get("product_id").equals(keyboardId))
                    .findFirst().orElseThrow().get("product_name"));
            assertEquals("个", itemsBefore.stream()
                    .filter(i -> i.get("product_id").equals(keyboardId))
                    .findFirst().orElseThrow().get("unit"));

            // 重复入库失败，且不改变已提交数据
            IllegalStateException duplicate = assertThrowsExactly(IllegalStateException.class,
                    () -> purchaseOrderService.receive(orderId));
            assertEquals("只有已审核通过的订单才能入库", duplicate.getMessage());
            assertEquals(3, orderStatus(orderId));
            assertEquals(0, new BigDecimal("15.000").compareTo(inventoryQuantity(keyboardId)));
            assertEquals(0, new BigDecimal("20.000").compareTo(inventoryQuantity(mouseId)));
            assertEquals(1, receiptCount(orderId));
        } finally {
            cleanup();
        }
    }

    // ========== 七、异常业务测试 ==========

    @Test
    void receiveShouldRejectDraftOrder() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "草稿拒收商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("3"), new BigDecimal("10.00")));
        assertEquals(0, orderStatus(orderId));

        IllegalStateException ex = assertThrowsExactly(IllegalStateException.class,
                () -> purchaseOrderService.receive(orderId));
        assertEquals("只有已审核通过的订单才能入库", ex.getMessage());
        assertOrderAndInventoryUnchanged(orderId, 0, productId, null);
    }

    @Test
    void receiveShouldRejectSubmittedOrder() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "待审核拒收商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("3"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);

        IllegalStateException ex = assertThrowsExactly(IllegalStateException.class,
                () -> purchaseOrderService.receive(orderId));
        assertEquals("只有已审核通过的订单才能入库", ex.getMessage());
        assertOrderAndInventoryUnchanged(orderId, 1, productId, null);
    }

    @Test
    void receiveShouldRejectCancelledOrder() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "已取消拒收商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("3"), new BigDecimal("10.00")));
        purchaseOrderService.cancel(orderId);

        IllegalStateException ex = assertThrowsExactly(IllegalStateException.class,
                () -> purchaseOrderService.receive(orderId));
        assertEquals("只有已审核通过的订单才能入库", ex.getMessage());
        assertOrderAndInventoryUnchanged(orderId, 4, productId, null);
    }

    @Test
    void receiveShouldRejectAlreadyReceivedOrder() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "重复入库商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("4"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);
        purchaseOrderService.receive(orderId);

        IllegalStateException ex = assertThrowsExactly(IllegalStateException.class,
                () -> purchaseOrderService.receive(orderId));
        assertEquals("只有已审核通过的订单才能入库", ex.getMessage());
        assertEquals(3, orderStatus(orderId));
        assertEquals(0, new BigDecimal("4.000").compareTo(inventoryQuantity(productId)));
        assertEquals(1, inventoryRowCount(productId));
        assertEquals(1, receiptCount(orderId));
    }

    @Test
    void receiveShouldRejectNonexistentOrder() {
        Long missingOrderId = 999999999L;
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM purchase_orders WHERE id = ?", Integer.class, missingOrderId));
        RuntimeException ex = assertThrowsExactly(RuntimeException.class,
                () -> purchaseOrderService.receive(missingOrderId));
        assertEquals("订单不存在", ex.getMessage());
        assertEquals(0, receiptCount(missingOrderId));
    }

    @Test
    void receiveShouldRejectOrderWithoutItems() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "无明细订单商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("3"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);

        // 仅对隔离测试数据移除明细，以构造已审核但无明细的边界场景
        assertEquals(1, jdbcTemplate.update(
                "DELETE FROM purchase_order_items WHERE order_id = ?", orderId));
        assertEquals(0, orderItems(orderId).size());

        IllegalStateException ex = assertThrowsExactly(IllegalStateException.class,
                () -> purchaseOrderService.receive(orderId));
        assertEquals("订单明细不能为空", ex.getMessage());
        assertOrderAndInventoryUnchanged(orderId, 2, productId, null);
    }

    @Test
    void receiveShouldRejectHistoryUnitMismatch() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "单位不一致商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("3"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);

        // 模拟历史明细单位快照与当前商品单位不一致
        assertEquals(1, jdbcTemplate.update(
                "UPDATE purchase_order_items SET unit = ? WHERE order_id = ?", "箱", orderId));

        IllegalStateException ex = assertThrowsExactly(IllegalStateException.class,
                () -> purchaseOrderService.receive(orderId));
        assertEquals("订单明细单位与当前商品单位不一致", ex.getMessage());
        assertOrderAndInventoryUnchanged(orderId, 2, productId, null);
    }

    @Test
    void receiveShouldAllowApprovedOrderWhenProductDeactivated() {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "审核后停用商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("6"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);
        assertEquals(1, productService.deactivate(productId));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT status FROM products WHERE id = ?", Integer.class, productId));

        purchaseOrderService.receive(orderId);
        assertEquals(3, orderStatus(orderId));
        assertEquals(0, new BigDecimal("6.000").compareTo(inventoryQuantity(productId)));
        assertEquals(1, receiptCount(orderId));
    }

    // ========== 八、HTTP接口测试 ==========

    @Test
    void httpPostReceiveShouldSucceedForApprovedOrder() throws Exception {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "HTTP入库商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("7"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);

        mockMvc.perform(post("/api/purchase-orders/{id}/receive", orderId))
                .andExpect(status().isOk());

        assertEquals(3, orderStatus(orderId));
        assertEquals(0, new BigDecimal("7.000").compareTo(inventoryQuantity(productId)));
        assertEquals(1, receiptCount(orderId));
    }

    @Test
    void httpGetReceiptShouldReturnReceipt() throws Exception {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "HTTP凭证商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("2"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);
        purchaseOrderService.receive(orderId);

        mockMvc.perform(get("/api/purchase-orders/{id}/receipt", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.receivedAt").isNotEmpty());
    }

    @Test
    void httpGetInventoryShouldReturnExistingStock() throws Exception {
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "HTTP库存商品", "个", "10.00");
        inventoryMapper.increaseStock(productId, new BigDecimal("12.500"));

        mockMvc.perform(get("/api/inventory/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(productId))
                .andExpect(jsonPath("$.quantity").value(12.500));
    }

    @Test
    void httpGetInventoryShouldReturnZeroWhenNoRecord() throws Exception {
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "HTTP零库存商品", "个", "10.00");
        assertEquals(0, inventoryRowCount(productId));

        mockMvc.perform(get("/api/inventory/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(productId))
                .andExpect(jsonPath("$.quantity").value(0));
        assertEquals(0, inventoryRowCount(productId), "查询零库存不应新增库存记录");
    }

    @Test
    void httpGetInventoryShouldRejectNonexistentProduct() throws Exception {
        Long missingProductId = 999999999L;
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE id = ?", Integer.class, missingProductId));

        ProductNotFoundException serviceEx = assertThrowsExactly(ProductNotFoundException.class,
                () -> inventoryService.findByProductId(missingProductId));
        assertEquals("商品不存在", serviceEx.getMessage());

        // 第15步才统一处理异常；当前MockMvc因无全局异常处理直接抛出ServletException，
        // 真实Servlet容器返回HTTP 500。此处核对真实异常类型与原因，不把500直接当通过。
        ServletException servletEx = assertThrows(ServletException.class,
                () -> mockMvc.perform(get("/api/inventory/{productId}", missingProductId)));
        assertInstanceOf(ProductNotFoundException.class, servletEx.getCause());
        assertEquals("商品不存在", servletEx.getCause().getMessage());
    }

    @Test
    void httpDuplicateReceiveShouldNotIncreaseStock() throws Exception {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "HTTP重复入库商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("5"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);
        purchaseOrderService.receive(orderId);

        IllegalStateException ex = assertThrowsExactly(IllegalStateException.class,
                () -> purchaseOrderService.receive(orderId));
        assertEquals("只有已审核通过的订单才能入库", ex.getMessage());

        mockMvc.perform(get("/api/inventory/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(5));
        assertEquals(1, inventoryRowCount(productId));
        assertEquals(1, receiptCount(orderId));
    }

    @Test
    void httpDuplicateReceiveRequestShouldBeRejectedWithoutDoubleCounting() throws Exception {
        Long supplierId = createSupplier();
        Long categoryId = createCategory();
        Long productId = createProduct(categoryId, "HTTP重复提交入库商品", "个", "10.00");
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productId, new BigDecimal("5"), new BigDecimal("10.00")));
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);

        // 第一次通过HTTP入库成功
        mockMvc.perform(post("/api/purchase-orders/{id}/receive", orderId))
                .andExpect(status().isOk());
        assertEquals(3, orderStatus(orderId));
        assertEquals(0, new BigDecimal("5.000").compareTo(inventoryQuantity(productId)));
        assertEquals(1, inventoryRowCount(productId));
        assertEquals(1, receiptCount(orderId));

        // 同一订单再次通过HTTP入库，业务层拒绝；当前无全局异常处理，
        // MockMvc抛出ServletException并包装真实业务异常，核对根因与消息
        ServletException servletEx = assertThrows(ServletException.class,
                () -> mockMvc.perform(post("/api/purchase-orders/{id}/receive", orderId)));
        assertInstanceOf(IllegalStateException.class, servletEx.getCause());
        assertEquals("只有已审核通过的订单才能入库", servletEx.getCause().getMessage());

        // 重复请求后再次核对订单状态、库存数量与凭证数量
        assertEquals(3, orderStatus(orderId));
        assertEquals(0, new BigDecimal("5.000").compareTo(inventoryQuantity(productId)));
        assertEquals(1, inventoryRowCount(productId));
        assertEquals(1, receiptCount(orderId));
        mockMvc.perform(get("/api/inventory/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(5));
    }

    // ========== 九、第11步：采购入库事务回滚测试 ==========

    @Test
    void receiveShouldRollbackWhenThirdInventoryUpdateFails() {
        // 1. 创建供应商和商品分类
        Long supplierId = createSupplier();
        Long categoryId = createCategory();

        // 2. 创建三种商品
        Long productA = createProduct(categoryId, "键盘", "个", "100.00");
        Long productB = createProduct(categoryId, "鼠标", "个", "50.00");
        Long productC = createProduct(categoryId, "耳机", "个", "80.00");

        // 3. 确认商品ID升序，与入库时按商品ID排序的写入顺序一致
        assertTrue(productA < productB && productB < productC);

        // 4. 创建采购订单
        Long orderId = createOrder(supplierId, "PO-" + unique(),
                new ItemSpec(productA, new BigDecimal("10"), new BigDecimal("100.00")),
                new ItemSpec(productB, new BigDecimal("20"), new BigDecimal("50.00")),
                new ItemSpec(productC, new BigDecimal("1"), new BigDecimal("80.00")));

        // 5. 通过真实提交、审核流程获得状态2的订单
        purchaseOrderService.submit(orderId);
        purchaseOrderService.approve(orderId);

        // 6. 准备初始库存，故意不给B创建库存记录
        inventoryMapper.increaseStock(productA, new BigDecimal("5.000"));
        inventoryMapper.increaseStock(productC, new BigDecimal("999999999.000"));

        // 7. 保存原始订单明细快照
        List<Map<String, Object>> originalItems = orderItems(orderId);

        // 8. 验证入库前的初始数据
        assertEquals(2, orderStatus(orderId));
        assertEquals(0, receiptCount(orderId));
        assertEquals(0, new BigDecimal("5.000").compareTo(inventoryQuantity(productA)));
        assertEquals(0, inventoryRowCount(productB));
        assertEquals(0, new BigDecimal("999999999.000").compareTo(inventoryQuantity(productC)));
        assertEquals(3, originalItems.size());

        // 9. 正式执行入库，A累加、B新增，C因DECIMAL(12,3)越界失败
        DataIntegrityViolationException ex = assertThrows(
                DataIntegrityViolationException.class,
                () -> purchaseOrderService.receive(orderId));
        DataTruncation cause = assertInstanceOf(DataTruncation.class, ex.getMostSpecificCause());
        assertEquals("22001", cause.getSQLState());
        assertEquals(1264, cause.getErrorCode());
        assertTrue(cause.getMessage().contains("Out of range value for column 'quantity'"));

        // 10. 事务退出后、清理数据前通过JdbcTemplate核实完整回滚
        assertEquals(2, orderStatus(orderId));
        assertEquals(0, receiptCount(orderId));
        assertEquals(0, new BigDecimal("5.000").compareTo(inventoryQuantity(productA)));
        assertEquals(0, inventoryRowCount(productB));
        assertEquals(0, new BigDecimal("999999999.000").compareTo(inventoryQuantity(productC)));
        assertEquals(originalItems, orderItems(orderId));

        // 11. 排除故障，仅将C的测试库存调整为7
        int affectedRows = jdbcTemplate.update(
                "UPDATE inventory SET quantity = ? WHERE product_id = ?",
                new BigDecimal("7.000"), productC);
        assertEquals(1, affectedRows);
        assertEquals(0, new BigDecimal("7.000").compareTo(inventoryQuantity(productC)));

        // 12. 使用同一订单重新入库
        purchaseOrderService.receive(orderId);

        // 13. 验证重新入库后的结果
        assertReceivedOrderAndInventory(orderId, originalItems, productA, productB, productC);

        // 14. 再次发起入库请求，验证重复入库被拒绝
        IllegalStateException duplicateEx = assertThrowsExactly(
                IllegalStateException.class,
                () -> purchaseOrderService.receive(orderId));
        assertEquals("只有已审核通过的订单才能入库", duplicateEx.getMessage());

        // 15. 确认重复请求没有造成数据变化
        assertReceivedOrderAndInventory(orderId, originalItems, productA, productB, productC);
    }

    private void assertReceivedOrderAndInventory(Long orderId,
                                                 List<Map<String, Object>> originalItems,
                                                 Long productA, Long productB, Long productC) {
        assertEquals(3, orderStatus(orderId));
        assertEquals(1, receiptCount(orderId));
        assertEquals(0, new BigDecimal("15.000").compareTo(inventoryQuantity(productA)));
        assertEquals(0, new BigDecimal("20.000").compareTo(inventoryQuantity(productB)));
        assertEquals(1, inventoryRowCount(productB));
        assertEquals(0, new BigDecimal("8.000").compareTo(inventoryQuantity(productC)));
        assertEquals(originalItems, orderItems(orderId));
    }

}
