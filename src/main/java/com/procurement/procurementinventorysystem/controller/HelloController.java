
package com.procurement.procurementinventorysystem.controller;
import com.procurement.procurementinventorysystem.service.HelloService;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
@RestController
public class HelloController {
    @GetMapping("/api/hello")

    public String hello(){
        return helloController.getMessage();
    }


    private final HelloService helloController;
    public HelloController(HelloService helloController){
        this.helloController= helloController;
    }
}
