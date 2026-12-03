package com.example.catalog.batch;

import lombok.Data;

@Data
public class CatalogCsvRow {
    private String sku;
    private String title;
    private String authorName;
    private String categoryCode;
    private String price;
    private String stock;
}