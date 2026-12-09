package com.procurement.procurementinventorysystem.mapper;

import com.procurement.procurementinventorysystem.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;
import java.util.List;
@Mapper
public interface ProductMapper {
    @Select("""
            SELECT id,
            product_code AS productCode,
            name,
            category_id AS categoryId,
            unit,
            reference_price AS referencePrice,
            status
            FROM products
            """)
    List<Product> findAll();

    @Select("SELECT COUNT(*) FROM products WHERE product_code = #{productCode}")
    int countByProductCode(String productCode);
    @Insert("""
            INSERT INTO products
            (product_code, name, category_id,unit, reference_price)
            VALUES
            (#{productCode}, #{name}, #{categoryId}, #{unit}, #{referencePrice})
            """)
    int insert(Product product);

    @Select("""
            SELECT id,
                   product_code AS productCode,
                   name,
                   category_id AS categoryId,
                    unit,
                    reference_price AS referencePrice,
                    status 
            FROM products
            WHERE   id = #{id}
            """)
    Product findById(Long id);

    @Select("""
            SELECT COUNT(*) FROM products
                WHERE product_code = #{productCode}
                AND id <> #{id}
            """)
    int countByProductCodeExcludingId(Product product);

    @Update("""
            UPDATE products
            SET product_code = #{productCode},
                name = #{name},
                category_id = #{categoryId},
                unit = #{unit},
                reference_price = #{referencePrice}
            WHERE id = #{id}
            """)
    int update(Product product);

    @Update("""
            UPDATE products
            SET status = 0
            WHERE id = #{id}
            AND status = 1
            """)
    int deactivate(Long id);

    @Select("""
        <script>
        SELECT id,
               product_code AS productCode,
               name,
               category_id AS categoryId,
               unit,
               reference_price AS referencePrice,
               status
        FROM products
        <where>
            <if test="name != null and name != ''">
                AND name LIKE CONCAT('%', #{name}, '%')
            </if>
            <if test="categoryId != null">
                AND category_id = #{categoryId}
            </if>
            <if test="status != null">
                AND status = #{status}
            </if>
        </where>
        ORDER BY id ASC
        </script>
        """)
    List<Product> findByConditions(
            @Param("name") String name,
            @Param("categoryId") Long categoryId,
            @Param("status") Integer status
    );

    @Select("""
        <script>
        SELECT id,
               product_code AS productCode,
               name,
               category_id AS categoryId,
               unit,
               reference_price AS referencePrice,
               status
        FROM products
        <where>
            <if test="name != null and name != ''">
                AND name LIKE CONCAT('%', #{name}, '%')
            </if>
            <if test="categoryId != null">
                AND category_id = #{categoryId}
            </if>
            <if test="status != null">
                AND status = #{status}
            </if>
        </where>
        ORDER BY id ASC
        LIMIT #{size} OFFSET #{offset}
        </script>
        """)
    List<Product> findByPage(
            @Param("name") String name,
            @Param("categoryId") Long categoryId,
            @Param("status") Integer status,
            @Param("size") Integer size,
            @Param("offset") Long offset
    );

    @Select("""
        <script>
        SELECT COUNT(*)
        FROM products
        <where>
            <if test="name != null and name != ''">
                AND name LIKE CONCAT('%', #{name}, '%')
            </if>
            <if test="categoryId != null">
                AND category_id = #{categoryId}
            </if>
            <if test="status != null">
                AND status = #{status}
            </if>
        </where>
        </script>
        """)
    long countByConditions(
            @Param("name") String name,
            @Param("categoryId") Long categoryId,
            @Param("status") Integer status
    );

}
