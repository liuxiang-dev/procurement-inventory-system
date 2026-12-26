package com.procurement.procurementinventorysystem.mapper;

import com.procurement.procurementinventorysystem.entity.Inventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface InventoryMapper {
    //执行库存插入或者更新,返回值若执行插入则返回1，更新则返回2
    @Insert("""
            INSERT INTO inventory (product_id,quantity)
            VALUES (#{productId}, #{quantity})
            ON DUPLICATE KEY UPDATE
            quantity = quantity + #{quantity}
            """)
    int increaseStock(@Param("productId") Long productId,
                      @Param("quantity") BigDecimal quantity);

    //根据商品ID查询库存。
    @Select("""
            SELECT *
            FROM inventory
            WHERE product_id = #{productId}
            """)
    Inventory findByProductId(@Param("productId") Long productId);
}