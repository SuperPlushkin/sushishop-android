package ru.superplushkin.sushishop.adapters;

import android.support.annotation.NonNull;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import ru.superplushkin.sushishop.R;
import ru.superplushkin.sushishop.managers.CartManager;
import ru.superplushkin.sushishop.managers.ProductsManager;
import ru.superplushkin.sushishop.models.CartItem;

public class CartAdapter extends ListAdapter<CartItem, CartAdapter.ViewHolder> {

    private final CartManager cartManager;
    private final ProductsManager productsManager;
    private final CartChangeListener cartChangeListener;

    public CartAdapter(CartChangeListener listener) {
        super(new CartItemDiffCallback());
        this.cartManager = CartManager.getInstance();
        this.productsManager = ProductsManager.getInstance();
        this.cartChangeListener = listener;

    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CartItem cartItem = getItem(position);
        holder.productName.setText(cartItem.getTitle());
        holder.productPrice.setText(cartItem.getFormattedPrice());
        holder.quantityText.setText(String.valueOf(cartItem.getQuantity()));
        holder.totalPrice.setText(cartItem.getFormattedTotalPrice());

        if (cartItem.getImageUrl() != null && !cartItem.getImageUrl().isEmpty())
            productsManager.loadProductImage(holder.productImage, cartItem.getImageUrl());

        holder.minusButton.setOnClickListener(v -> {
            int newQuantity = cartItem.getQuantity() - 1;
            updateQuantity(cartItem.getProductId(), newQuantity);
        });

        holder.plusButton.setOnClickListener(v -> {
            int newQuantity = cartItem.getQuantity() + 1;
            updateQuantity(cartItem.getProductId(), newQuantity);
        });

        holder.removeButton.setOnClickListener(v -> {
            removeItem(cartItem.getProductId());
        });
    }

    @Override
    public void submitList(List<CartItem> newList){
        assert newList != null;
        newList.sort(Comparator.comparing(CartItem::getTitle));
        super.submitList(newList);
    }

    private void updateQuantity(int productId, int newQuantity) {
        cartManager.updateCartItemQuantity(productId, newQuantity, new CartManager.CartUpdateListener() {
            @Override
            public void onSuccess(List<CartItem> updatedItems, double totalAmount) {
                submitList(updatedItems);

                if (cartChangeListener != null)
                    cartChangeListener.onCartChanged();
            }

            @Override
            public void onError(String message) {
                if (cartChangeListener != null)
                    cartChangeListener.onError(message);
            }
        });
    }
    private void removeItem(int productId) {
        cartManager.removeFromCart(productId, new CartManager.CartUpdateListener() {
            @Override
            public void onSuccess(List<CartItem> updatedItems, double totalAmount) {
                submitList(updatedItems);

                if (cartChangeListener != null)
                    cartChangeListener.onCartChanged();
            }

            @Override
            public void onError(String message) {
                if (cartChangeListener != null)
                    cartChangeListener.onError(message);
            }
        });
    }

    public List<CartItem> getItems() {
        return new ArrayList<>(getCurrentList());
    }

    public interface CartChangeListener {
        void onCartChanged();
        void onError(String message);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView productImage;
        TextView productName;
        TextView productPrice;
        TextView quantityText;
        TextView totalPrice;
        ImageView minusButton;
        ImageView plusButton;
        ImageButton removeButton;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            productImage = itemView.findViewById(R.id.productImage);
            productName = itemView.findViewById(R.id.productName);
            productPrice = itemView.findViewById(R.id.productPrice);
            quantityText = itemView.findViewById(R.id.quantityText);
            totalPrice = itemView.findViewById(R.id.totalPrice);
            minusButton = itemView.findViewById(R.id.minusButton);
            plusButton = itemView.findViewById(R.id.plusButton);
            removeButton = itemView.findViewById(R.id.removeButton);
        }
    }
}

class CartItemDiffCallback extends DiffUtil.ItemCallback<CartItem> {
    @Override
    public boolean areItemsTheSame(@NonNull CartItem oldItem, @NonNull CartItem newItem) {
        return oldItem.getProductId() == newItem.getProductId();
    }

    @Override
    public boolean areContentsTheSame(@NonNull CartItem oldItem, @NonNull CartItem newItem) {
        return oldItem.getQuantity() == newItem.getQuantity() &&
                Double.compare(oldItem.getPrice(), newItem.getPrice()) == 0 &&
                Double.compare(oldItem.getTotalPrice(), newItem.getTotalPrice()) == 0 &&
                Objects.equals(oldItem.getTitle(), newItem.getTitle());
    }
}