package com.procurement.procurementinventorysystem.exception;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
public class DuplicateProductCodeException extends RuntimeException  {
    public DuplicateProductCodeException(String message) {
        super(message);
    }

}
