package ru.superplushkin.sushishop.models;

import java.util.List;

@lombok.Getter
@lombok.Setter
public class ProductsResponse {
    private List<Product> products;
    private int total;
    private int page;
    private int size;
    private int totalPages;
    private boolean hasNext;
    private boolean hasPrevious;
}
