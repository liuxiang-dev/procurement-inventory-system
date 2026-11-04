package com.procurement.procurementinventorysystem.mapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import com.procurement.procurementinventorysystem.entity.DemoItem;

@Mapper


public interface DemoItemMapper {

    @Select("SELECT id ,name FROM demo_items")
    public List<DemoItem> findAll();
}
