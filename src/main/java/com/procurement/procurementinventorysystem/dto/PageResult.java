package com.procurement.procurementinventorysystem.dto;
import java.util.List;


public class PageResult <T> {
    public List<T> getRecords() {
        return records;
    }

    public void setRecords(List<T> records) {
        this.records = records;
    }

    private List<T> records;//记录
    private  long total;//总记录数
    private int page;//当前页码
    private int size;//每页数量
    private long totalPages;//总页数


    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
    public long getTotal() {
        return total;
    }
    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public long getTotalPages() {
        return totalPages;
    }
    public void setTotalPages(long totalPages) {
        this.totalPages = totalPages;
    }

    public PageResult(List <T> records, long total, int page, int size, long totalPages) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
        this.totalPages = totalPages;
    }




}
