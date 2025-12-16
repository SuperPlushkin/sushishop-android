package ru.superplushkin.sushishop.models;

import com.google.gson.annotations.SerializedName;

@lombok.Getter
@lombok.Setter
public class CartItem {
    @SerializedName("productId")
    private int productId;

    @SerializedName("title")
    private String title;

    @SerializedName("price")
    private double price;

    @SerializedName("imageUrl")
    private String imageUrl;

    @SerializedName("quantity")
    private int quantity;

    @SerializedName("totalPrice")
    private double totalPrice;

    public String getFormattedPrice() {
        return String.format("%.0f ₽", price);
    }
    public String getFormattedTotalPrice() {
        return String.format("Итого: %.0f ₽", totalPrice);
    }
}
