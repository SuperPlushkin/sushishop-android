package ru.superplushkin.sushishop.models;

import java.util.List;

@lombok.Getter
@lombok.Setter
public class CartResponse {
    private List<CartItem> items;
    private double subtotal;
    private double total;
    private int totalItems;
}
