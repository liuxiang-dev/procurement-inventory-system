package com.procurement.procurementinventorysystem.mapper;

import com.procurement.procurementinventorysystem.entity.PurchaseOrder;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
@Mapper
public interface PurchaseOrderMapper {

    @Insert("""
            INSERT INTO purchase_orders
            (order_code, supplier_id, status, remark)
            VALUES(#{orderCode}, #{supplierId}, #{status},#{remark})""")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(PurchaseOrder purchaseOrder);
    //	检查订单编号重复
    @Select("""        
            SELECT COUNT(*)
            FROM purchase_orders
            WHERE order_code = #{orderCode}
            """)
    int countByCode(String orderCode);

    @Select("""
            SELECT * FROM purchase_orders
            ORDER BY id DESC 
            """)
    List<PurchaseOrder> findAll();

    @Select("""
            SELECT * FROM purchase_orders
            WHERE id = #{id}
            """)
    PurchaseOrder findById(Long id);

    @Update("""
            UPDATE purchase_orders
            SET remark = #{remark}
            WHERE id = #{id}
            AND status = 0
            """)
    int updateRemark(@Param("id") Long id,
                     @Param("remark") String remark);

    // 编辑订单前锁定订单主记录
    @Select("""
        SELECT *
        FROM purchase_orders
        WHERE id = #{id}
        FOR UPDATE
        """)
    PurchaseOrder findByIdForUpdate(@Param("id") Long id);
    //更新状态
    @Update("""
            UPDATE purchase_orders
            SET status = #{targetStatus}
            WHERE id = #{id}
            AND status = #{expectedStatus}
            """)
    int updateStatus(@Param("id") Long id, @Param("expectedStatus") Integer expectedStatus, @Param("targetStatus") Integer targetStatus);

}
