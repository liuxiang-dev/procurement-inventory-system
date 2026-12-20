package com.procurement.procurementinventorysystem.mapper;


import com.procurement.procurementinventorysystem.entity.PurchaseOrder;
import com.procurement.procurementinventorysystem.entity.PurchaseOrderItem;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface PurchaseOrderItemMapper {

    @Insert("""
        INSERT INTO purchase_order_items
        (order_id, product_id, product_name, unit, quantity, unit_price)
        VALUES (#{orderId}, #{productId}, #{productName}, #{unit}, #{quantity}, #{unitPrice})
        """)
    int insert(PurchaseOrderItem item);

    @Select("""
            SELECT * FROM purchase_order_items
            WHERE order_id = #{orderId}
            """)
    List<PurchaseOrderItem> findByOrderId(Long orderId);

    // 检查指定订单中是否已经存在该商品
    @Select("""
            SELECT COUNT(*) FROM purchase_order_items
            WHERE order_id = #{orderId} AND product_id = #{productId}
            """)
    int countByOrderIdAndProductId(
            @Param("orderId") Long orderId, @Param("productId") Long productId
    );

    // 修改指定订单明细的采购数量及单价
    @Update("""
            UPDATE purchase_order_items
            SET quantity = #{quantity},
            unit_price = #{unitPrice}
            WHERE id = #{itemId}
            AND order_id = #{orderId}
            """)
    int updateItem(@Param("orderId") Long orderId,
                   @Param("itemId") Long itemId,
                   @Param("quantity") BigDecimal quantity,
                   @Param("unitPrice") BigDecimal unitPrice);

    // 统计指定订单的明细数量
    @Select("""
        SELECT COUNT(*)
        FROM purchase_order_items
        WHERE order_id = #{orderId}
        """)
    int countByOrderId(Long orderId);


    // 删除指定订单中的某条明细
    @Delete("""
        DELETE FROM purchase_order_items
        WHERE order_id = #{orderId}
        AND id = #{itemId}
        """)
    int deleteItem(@Param("orderId") Long orderId,
                   @Param("itemId") Long itemId);


}
