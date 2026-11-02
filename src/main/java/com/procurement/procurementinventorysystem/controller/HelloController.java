
package com.procurement.procurementinventorysystem.controller;
import com.procurement.procurementinventorysystem.service.HelloService;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
@RestController
public class HelloController {
    @GetMapping("/api/hello")

    public String hello(){
        return test_1.getMessage();
    }


    HelloService test_1;
    public HelloController(HelloService test_1){
        this.test_1 = test_1;
    }
}
