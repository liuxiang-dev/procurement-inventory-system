package com.procurement.procurementinventorysystem.exception;
import org.springframework.http.HttpStatus;
import com.procurement.procurementinventorysystem.exception.InvalidParameterException;
import org.springframework.web.bind.annotation.ResponseStatus;
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(String message) {
        super(message);
    }
}