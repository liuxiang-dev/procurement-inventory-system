package com.procurement.procurementinventorysystem.controller;
import com.procurement.procurementinventorysystem.entity.DemoItem;
import com.procurement.procurementinventorysystem.service.DemoItemService;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DemoItemController {

    private final DemoItemService demoItemService;
    public DemoItemController(DemoItemService demoItemService){
        this.demoItemService = demoItemService;
    }
    @GetMapping("/api/items")
    public List<DemoItem> getItems(){
        return demoItemService.getAllItems();
    }
}
