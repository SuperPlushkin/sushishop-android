package ru.superplushkin.sushishop.managers;

import ru.superplushkin.sushishop.models.CartItem;

import java.util.List;

public class CartManager {

    private static CartManager instance;
    private final ApiManager apiManager;

    private CartManager() {
        this.apiManager = ApiManager.getInstance();
    }

    public static synchronized CartManager getInstance() {
        if (instance == null)
            instance = new CartManager();
        return instance;
    }

    public void getCartItems(CartItemsListener listener) {
        apiManager.getCart(new ApiManager.GetCartItemsCallback() {
            @Override
            public void onSuccess(List<CartItem> cartItems, double totalAmount) {
                if (listener != null)
                    listener.onSuccess(cartItems, totalAmount);
            }

            @Override
            public void onError(String errorMessage) {
                if (listener != null)
                    listener.onError("Ошибка загрузки корзины: " + errorMessage);
            }
        });
    }
    public void addToCart(int productId, CartUpdateListener listener) {
        apiManager.addToCart(productId, new ApiManager.BaseCallback() {
            @Override
            public void onSuccess(String message) {
                apiManager.getCart(new ApiManager.GetCartItemsCallback() {
                    @Override
                    public void onSuccess(List<CartItem> cartItems, double totalAmount) {
                        if (listener != null)
                            listener.onSuccess(cartItems, totalAmount);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        if (listener != null)
                            listener.onError(errorMessage);
                    }
                });
            }

            @Override
            public void onError(String errorMessage) {
                if (listener != null)
                    listener.onError(errorMessage);
            }
        });
    }

    public void updateCartItemQuantity(int productId, int newQuantity, CartUpdateListener listener) {
        apiManager.updateCartItem(productId, newQuantity, new ApiManager.BaseCallback() {
            @Override
            public void onSuccess(String message) {
                apiManager.getCart(new ApiManager.GetCartItemsCallback() {
                    @Override
                    public void onSuccess(List<CartItem> cartItems, double totalAmount) {
                        if (listener != null)
                            listener.onSuccess(cartItems, totalAmount);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        if (listener != null)
                            listener.onError(errorMessage);
                    }
                });
            }

            @Override
            public void onError(String errorMessage) {
                if (listener != null)
                    listener.onError(errorMessage);
            }
        });
    }
    public void removeFromCart(int productId, CartUpdateListener listener) {
        apiManager.removeFromCart(productId, new ApiManager.BaseCallback() {
            @Override
            public void onSuccess(String message) {
                apiManager.getCart(new ApiManager.GetCartItemsCallback() {
                    @Override
                    public void onSuccess(List<CartItem> cartItems, double totalAmount) {
                        if (listener != null)
                            listener.onSuccess(cartItems, totalAmount);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        if (listener != null)
                            listener.onError(errorMessage);
                    }
                });
            }

            @Override
            public void onError(String errorMessage) {
                if (listener != null)
                    listener.onError(errorMessage);
            }
        });
    }


    public interface CartUpdateListener {
        void onSuccess(List<CartItem> updatedItems, double totalAmount);
        void onError(String message);
    }
    public interface CartItemsListener {
        void onSuccess(List<CartItem> items, double totalAmount);
        void onError(String message);
    }
}