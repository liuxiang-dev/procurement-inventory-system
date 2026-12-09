package com.procurement.procurementinventorysystem.mapper;

import com.procurement.procurementinventorysystem.entity.Supplier;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;


@Mapper
public interface SupplierMapper {
    @Select("""
            SELECT *
            FROM suppliers
            ORDER BY id ASC
            """)
    List<Supplier> findAll();
    @Select("""
            SELECT *
            FROM suppliers
            WHERE id = #{id}
            
            """)
    Supplier findById(Long id);

    @Insert("""
            INSERT INTO suppliers(
            supplier_code, name, contact_person, phone,address)
            VALUES (#{supplierCode}, #{name}, #{contactPerson},#{phone}, #{address})
            """)
    int insert(Supplier supplier);

    @Update("""
            UPDATE suppliers
            SET name = #{name}, contact_person = #{contactPerson}, phone = #{phone}, address = #{address}
            WHERE id = #{id}
            """)
    int update(Supplier supplier);

    @Update ("""
            UPDATE suppliers
            SET status = 0
            WHERE id = #{id}
            AND status  = 1
            """)
    int deactivate(Long id);

    @Select("""
            SELECT COUNT(*)
            FROM suppliers
            WHERE supplier_code = #{supplierCode}
            
            """)
    int countByCode(String supplierCode);
}
