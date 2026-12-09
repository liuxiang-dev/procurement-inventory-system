package com.procurement.procurementinventorysystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SupplierCreateRequest {

    @NotBlank(message = "供应商编码不能为空")
    @Size(max = 50,message = "供应商编码不能超过50个字符")
    private String supplierCode;

    @NotBlank(message = "供应商名称不能为空")
    @Size(max = 100,message = "供应商名字不能超过100个字符")
    private String name;

    @Size(max = 50,message = "供应商人员不能超过50个字符")
    private String contactPerson;

    @Size(max = 30,message = "供应商联系号码不能超过30个字符")
    private String phone;

    @Size(max = 255,message = "供应商地址不能超过255个字符")
    private String address;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getSupplierCode() {
        return supplierCode;
    }

    public void setSupplierCode(String supplierCode) {
        this.supplierCode = supplierCode;
    }
}
