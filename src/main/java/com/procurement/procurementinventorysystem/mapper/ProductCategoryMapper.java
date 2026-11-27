package com.procurement.procurementinventorysystem.mapper;

import com.procurement.procurementinventorysystem.entity.ProductCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Update;
import java.util.List;

@Mapper
public interface ProductCategoryMapper {
    @Select("SELECT id,name,status FROM product_categories")
    List<ProductCategory> findAll();

    @Insert("INSERT INTO product_categories (name) VALUES (#{name})")
    int insert(ProductCategory category);
    @Select("SELECT COUNT(*) FROM product_categories WHERE name = #{name}")
    int countByName(String name);

    @Select("SELECT id,name,status FROM product_categories WHERE id = #{id}" )
    ProductCategory findById(Long id);
    @Update("UPDATE product_categories SET name = #{name} WHERE id = #{id}")
    int update(ProductCategory category);
    @Update("UPDATE product_categories SET status = 0 " +
            "WHERE id = #{id} AND status = 1")
    int deactivate(Long id);

    @Select("SELECT COUNT(*) FROM product_categories "+ "WHERE name = #{name} AND id<> #{id}")
    int countByNameExcludingId(ProductCategory category);


}


