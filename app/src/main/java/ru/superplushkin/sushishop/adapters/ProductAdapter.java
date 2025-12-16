package ru.superplushkin.sushishop.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import ru.superplushkin.sushishop.R;
import ru.superplushkin.sushishop.managers.ProductsManager;
import ru.superplushkin.sushishop.models.Product;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    private final ProductsManager productsManager;
    private final List<Product> productList;
    private final OnProductClickListener listener;

    public ProductAdapter(List<Product> productList, OnProductClickListener listener, ProductsManager productsManager) {
        this.productList = productList;
        this.listener = listener;
        this.productsManager = productsManager;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = productList.get(position);
        productsManager.loadProductImage(holder.productImage, product.getImageUrl());

        holder.productName.setText(product.getTitle());
        holder.productWeight.setText(product.getQuantityInfo());
        holder.productDescription.setText(product.getDescription());
        holder.productPrice.setText(product.getFormattedPrice());

        holder.productCard.setOnClickListener(v -> {
            if (listener != null)
                listener.onProductClick(product);
        });

        holder.addToCartButton.setOnClickListener(v -> {
            if (listener != null)
                listener.onAddToCartClick(product);
        });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public interface OnProductClickListener {
        void onProductClick(Product product);
        void onAddToCartClick(Product product);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        View productCard;
        ImageView productImage;
        TextView productName;
        TextView productDescription;
        TextView productWeight;
        TextView productPrice;
        View addToCartButton;

        ViewHolder(View itemView) {
            super(itemView);
            productCard = itemView.findViewById(R.id.productCard);
            productImage = itemView.findViewById(R.id.productImage);
            productName = itemView.findViewById(R.id.productName);
            productDescription = itemView.findViewById(R.id.productDescription);
            productWeight = itemView.findViewById(R.id.productWeight);
            productPrice = itemView.findViewById(R.id.productPrice);
            addToCartButton = itemView.findViewById(R.id.addToCartButton);
        }
    }
}