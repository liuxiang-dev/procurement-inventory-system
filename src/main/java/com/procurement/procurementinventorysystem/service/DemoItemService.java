package com.procurement.procurementinventorysystem.service;
import org.springframework.stereotype.Service;
import com.procurement.procurementinventorysystem.mapper.DemoItemMapper;
import java.util.List;
import com.procurement.procurementinventorysystem.entity.DemoItem;

@Service
public class DemoItemService {
    private final DemoItemMapper demoItemMapper;
    public DemoItemService(DemoItemMapper demoItemMapper){
        this.demoItemMapper = demoItemMapper;
    }
    public List<DemoItem> getAllItems(){
        return demoItemMapper.findAll();
    }
}
