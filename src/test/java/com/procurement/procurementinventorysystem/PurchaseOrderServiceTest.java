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

        // 模拟订单已经进入待审核状态
        int rows = jdbcTemplate.update(
                "UPDATE purchase_orders SET status = 1 WHERE id = ?",
                orderId
        );

        assertEquals(1, rows);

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

}