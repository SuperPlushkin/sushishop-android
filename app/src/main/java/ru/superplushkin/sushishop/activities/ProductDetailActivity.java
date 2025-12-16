package ru.superplushkin.sushishop.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.tbuonomo.viewpagerdotsindicator.DotsIndicator;

import ru.superplushkin.sushishop.R;
import ru.superplushkin.sushishop.adapters.ImagePagerAdapter;
import ru.superplushkin.sushishop.managers.AuthManager;
import ru.superplushkin.sushishop.managers.CartManager;
import ru.superplushkin.sushishop.managers.ProductsManager;
import ru.superplushkin.sushishop.models.CartItem;
import ru.superplushkin.sushishop.models.Product;

import java.util.ArrayList;
import java.util.List;

public class ProductDetailActivity extends AppCompatActivity {

    private ProductsManager productsManager;
    private CartManager cartManager;
    private AuthManager authManager;

    private Product product;
    private int quantity = 1;
    private int productId;
    private final List<String> productImages = new ArrayList<>();

    private SwipeRefreshLayout swipeRefreshLayout;
    private TextView productName;
    private TextView productPrice;
    private TextView productWeight;
    private TextView productDescription;
    private boolean isFirstLoad = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        productId = getIntent().getIntExtra("product_id", -1);
        if (productId == -1) {
            Toast.makeText(this, "Ошибка: неверный ID товара", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        productsManager = ProductsManager.getInstance();
        cartManager = CartManager.getInstance();
        authManager = AuthManager.getInstance();

        isFirstLoad = true;

        initializeViews();
        loadProductFromApi();
    }

    private void initializeViews() {
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        productName = findViewById(R.id.productName);
        productPrice = findViewById(R.id.productPrice);
        productDescription = findViewById(R.id.productDescription);
        productWeight = findViewById(R.id.productWeight);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        ImageButton backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> finish());

        setupQuantitySelector();

        swipeRefreshLayout.setOnRefreshListener(this::loadProductFromApi);
    }

    private void setupImagePager() {
        ViewPager2 imagePager = findViewById(R.id.imagePager);

        MaterialCardView dotsCard = findViewById(R.id.dotsCard);
        DotsIndicator dotsIndicator = findViewById(R.id.dotsIndicator);

        ImagePagerAdapter adapter = new ImagePagerAdapter(productImages, productsManager);
        imagePager.setAdapter(adapter);

        if (productImages != null && productImages.isEmpty())
            productImages.add("");

        if (productImages != null) {
            LinearLayout dotsContainer = findViewById(R.id.dotsContainer);
            dotsContainer.setVisibility(View.VISIBLE);

            dotsCard.setVisibility(View.VISIBLE);
            dotsIndicator.setVisibility(View.VISIBLE);
            dotsIndicator.attachTo(imagePager);
        } else {
            dotsCard.setVisibility(View.GONE);
            dotsIndicator.setVisibility(View.GONE);
        }
    }
    private void setupQuantitySelector() {
        TextView quantityText = findViewById(R.id.quantityText);
        View minusButton = findViewById(R.id.minusButton);
        View plusButton = findViewById(R.id.plusButton);

        minusButton.setOnClickListener(v -> {
            if (quantity > 1) {
                quantity--;
                quantityText.setText(String.valueOf(quantity));
                updateTotalPrice();
            }
        });
        plusButton.setOnClickListener(v -> {
            quantity++;
            quantityText.setText(String.valueOf(quantity));
            updateTotalPrice();
        });

        MaterialButton addToCartButton = findViewById(R.id.addToCartButton);
        addToCartButton.setOnClickListener(v -> addToCart());
    }
    private void setupViewsWithProductData() {
        if (product != null) {
            productName.setText(product.getTitle());
            productPrice.setText(product.getFormattedPrice());
            productDescription.setText(product.getDescription());
            productWeight.setText(product.getQuantityInfo());
        }

        updateTotalPrice();
    }

    private void loadProductFromApi() {
        if (isFirstLoad)
            swipeRefreshLayout.setRefreshing(true);

        productsManager.getProduct(productId, new ProductsManager.ProductListener() {
            @Override
            public void onSuccess(Product productResp) {
                runOnUiThread(() -> {
                    swipeRefreshLayout.setRefreshing(false);

                    product = productResp;

                    setupViewsWithProductData();
                    loadProductImages();

                    if (!isFirstLoad)
                        Toast.makeText(ProductDetailActivity.this, "Товар обновлен", Toast.LENGTH_SHORT).show();
                    else
                        isFirstLoad = false;
                });
            }

            @Override
            public void onError(String errorMessage, boolean isProductNotExist) {
                runOnUiThread(() -> {
                    swipeRefreshLayout.setRefreshing(false);

                    if (isProductNotExist) {
                        Toast.makeText(ProductDetailActivity.this, "Товар не найден", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    setupImagePager();
                    Toast.makeText(ProductDetailActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    private void loadProductImages() {
        productImages.clear();

        if (product.getMainImage() != null && !product.getMainImage().isEmpty())
            productImages.add(product.getMainImage());

        if (product.getImages() != null && !product.getImages().isEmpty()) {
            for (String imageUrl : product.getImages())
                if (!productImages.contains(imageUrl))
                    productImages.add(imageUrl);
        }

        setupImagePager();
    }

    private void updateTotalPrice() {
        TextView totalPrice = findViewById(R.id.totalPrice);
        if (product != null)
            totalPrice.setText(String.format("Итого: %.0f ₽", product.getPrice() * quantity));
    }

    private void addToCart() {
        if (product == null)
            return;

        if (!authManager.isLoggedIn()) {
            runOnUiThread(() -> Toast.makeText(this, "Войдите в аккаунт", Toast.LENGTH_SHORT).show());
            return;
        }

        cartManager.addToCart(product.getId(), new CartManager.CartUpdateListener() {
            @Override
            public void onSuccess(List<CartItem> updatedItems, double totalAmount) {
                runOnUiThread(() -> {
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("product_added", true);
                    resultIntent.putExtra("title", product.getTitle());
                    resultIntent.putExtra("quantity", quantity);
                    setResult(RESULT_OK, resultIntent);
                    finish();
                });
            }

            @Override
            public void onError(String errorMessage) {
                runOnUiThread(() -> Toast.makeText(ProductDetailActivity.this, errorMessage, Toast.LENGTH_SHORT).show());
            }
        });
    }
}