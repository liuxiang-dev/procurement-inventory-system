package com.procurement.procurementinventorysystem.mapper;

import com.procurement.procurementinventorysystem.entity.PurchaseReceipt;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PurchaseReceiptMapper {
    @Insert("""
            INSERT INTO purchase_receipts (order_id)
            VALUES (#{orderId})
            """)
    int insert(@Param("orderId") Long orderId);//新增入库凭证

    //根据订单ID查询入库凭证
    @Select("""
        SELECT id,
               order_id AS orderId,
               received_at AS receivedAt
        FROM purchase_receipts
        WHERE order_id = #{orderId}
        """)
    PurchaseReceipt findByOrderId(
            @Param("orderId") Long orderId);
}