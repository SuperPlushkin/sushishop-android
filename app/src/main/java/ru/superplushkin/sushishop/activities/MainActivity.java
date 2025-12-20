package ru.superplushkin.sushishop.activities;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;

import ru.superplushkin.sushishop.R;
import ru.superplushkin.sushishop.adapters.CartAdapter;
import ru.superplushkin.sushishop.adapters.ProductAdapter;
import ru.superplushkin.sushishop.managers.AuthManager;
import ru.superplushkin.sushishop.managers.CartManager;
import ru.superplushkin.sushishop.managers.ProductsManager;
import ru.superplushkin.sushishop.models.CartItem;
import ru.superplushkin.sushishop.models.Category;
import ru.superplushkin.sushishop.models.PreloadedData;
import ru.superplushkin.sushishop.models.Product;

import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ProductAdapter.OnProductClickListener {

    private AuthManager authManager;
    private ProductsManager productsManager;
    private CartManager cartManager;

    private ActivityResultLauncher<Intent> loginLauncher;
    private ActivityResultLauncher<Intent> registerLauncher;
    private ActivityResultLauncher<Intent> productDetailLauncher;

    private CartAdapter cartAdapter;

    private RecyclerView productsRecyclerView;
    private ProductAdapter productAdapter;
    private final List<Product> allProducts = new ArrayList<>();
    private LinearLayout categoriesContainer;
    private final List<Category> categories = new ArrayList<>();
    private String selectedCategoryId = "all";
    private TextView emptyStateText;
    private EditText searchEditText;


    // Для навигации между экранами
    private View mainScreen;
    private View cartScreen;
    private View profileScreen;


    // Для профиля
    private TextView userNameTextView;
    private TextView userEmailTextView;
    private TextView loginInfoTextView;
    private TextView emailInfoTextView;
    private LinearLayout guestLayout;
    private LinearLayout userInfoLayout;


    // Для корзины
    private TextView cartEmptyText;
    private View totalCard;
    private TextView totalPrice;
    private MaterialButton checkoutButton;


    private int currentPage = 0;
    public static final int pageSize = 10;
    private boolean isLoading = false;
    private boolean hasMore = true;
    private final Handler searchHandler = new Handler();
    private static final int SEARCH_DELAY_MS = 500;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        productsManager = ProductsManager.getInstance();
        authManager = AuthManager.getInstance();
        cartManager = CartManager.getInstance();

        setupActivityResultLaunchers();
        initializeViews();
        setupBottomNavigation();
        setupCategories();
        setupRecyclerView();
        setupSearch();
        setupProfileViews();
        setupCartViews();

        showMainScreen();
        checkPreloadedData();
    }

    private void checkPreloadedData(){
        PreloadedData preloadedData = getIntent().getParcelableExtra("preloaded_data");


        if (preloadedData != null) {

            List<Product> products = preloadedData.getProducts();

            if(products != null && !products.isEmpty()) {

                allProducts.clear();
                allProducts.addAll(products);
                productAdapter.notifyItemRangeInserted(0, products.size());

                showProductsCatalogErrorText(false, "");

                hasMore = preloadedData.isHasMore();
                currentPage = 1;
                return;
            }
        }

        loadFirstPage();
    }

    private void initializeViews() {
        productsRecyclerView = findViewById(R.id.productsRecyclerView);
        categoriesContainer = findViewById(R.id.categoriesContainer);
        emptyStateText = findViewById(R.id.emptyStateText);
        searchEditText = findViewById(R.id.searchEditText);

        mainScreen = findViewById(R.id.mainScreen);
        cartScreen = findViewById(R.id.cartScreen);
        profileScreen = findViewById(R.id.profileScreen);

        SwipeRefreshLayout swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        swipeRefreshLayout.setOnRefreshListener(() -> {
            if (mainScreen.getVisibility() == View.VISIBLE) {
                resetAndLoadFirstPage();
            } else if (cartScreen.getVisibility() == View.VISIBLE) {
                loadCartData();
            }
            new Handler().postDelayed(() -> {
                if (swipeRefreshLayout.isRefreshing())
                    swipeRefreshLayout.setRefreshing(false);
            }, 2000);
        });
    }

    private void setupProfileViews() {
        userNameTextView = findViewById(R.id.userNameTextView);
        userEmailTextView = findViewById(R.id.userEmailTextView);
        loginInfoTextView = findViewById(R.id.loginInfoTextView);
        emailInfoTextView = findViewById(R.id.emailInfoTextView);

        guestLayout = findViewById(R.id.guestLayout);
        userInfoLayout = findViewById(R.id.userInfoLayout);

        MaterialButton loginButtonProfile = findViewById(R.id.loginButtonProfile);
        MaterialButton registerButtonProfile = findViewById(R.id.registerButtonProfile);
        MaterialButton logoutButton = findViewById(R.id.logoutButton);

        loginButtonProfile.setOnClickListener(v -> openLoginActivity());
        registerButtonProfile.setOnClickListener(v -> openRegisterActivity());
        logoutButton.setOnClickListener(v -> logout());

        checkAuthState();
    }
    private void setupCartViews() {
        cartEmptyText = findViewById(R.id.cartEmptyText);
        totalCard = findViewById(R.id.totalCard);
        totalPrice = findViewById(R.id.totalPrice);
        checkoutButton = findViewById(R.id.checkoutButton);

        RecyclerView cartRecyclerView = findViewById(R.id.cartRecyclerView);
        cartRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        cartAdapter = new CartAdapter(new CartAdapter.CartChangeListener() {
            @Override
            public void onCartChanged() {
                updateTotalAmountFromAdapter();
                updateCartVisibility();
            }
            @Override
            public void onError(String message) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
        cartRecyclerView.setAdapter(cartAdapter);

        checkoutButton.setOnClickListener(v -> {
            Toast.makeText(this, "Оформление заказа (в разработке)", Toast.LENGTH_SHORT).show();
        });
    }
    private void setupCategories() {
        categories.add(new Category("all", "Все", R.drawable.ic_cart));
        categories.add(new Category("rolls", "Роллы", R.drawable.ic_rolls));
        categories.add(new Category("sushi", "Суши", R.drawable.ic_sushi));
        categories.add(new Category("desserts", "Десерты", R.drawable.ic_desserts));
        categories.add(new Category("drinks", "Напитки", R.drawable.ic_drinks));
        categories.add(new Category("extra", "Дополнения", R.drawable.ic_extra));

        var map = new HashMap<Integer, String>();
        MaterialButtonToggleGroup toggleGroup = findViewById(R.id.categoriesContainer);

        for (Category category : categories) {
            MaterialButton button = (MaterialButton) getLayoutInflater().inflate(R.layout.item_category, categoriesContainer, false);
            button.setId(View.generateViewId());
            button.setText(category.getName());
            button.setIconResource(category.getIconResource());

            map.put(button.getId(), category.getId());
            categoriesContainer.addView(button);
        }

        int id = toggleGroup.getChildAt(0).getId();
        toggleGroup.check(id);
        selectedCategoryId = map.get(id);

        toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked && mainScreen.getVisibility() == View.VISIBLE) {
                selectedCategoryId = map.get(checkedId);
                resetAndLoadFirstPage();
            }
        });
    }
    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigationView);
        bottomNav.setOnNavigationItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.navigation_home) {
                showMainScreen();
                return true;
            } else if (itemId == R.id.navigation_cart) {
                showCartScreen();
                return true;
            } else if (itemId == R.id.navigation_profile) {
                showProfileScreen();
                return true;
            }
            return false;
        });
    }
    private void setupRecyclerView() {
        productAdapter = new ProductAdapter(allProducts, this, productsManager);

        GridLayoutManager layoutManager = new GridLayoutManager(this, 2);
        productsRecyclerView.setLayoutManager(layoutManager);
        productsRecyclerView.setAdapter(productAdapter);
        productsRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {

            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);

                GridLayoutManager layoutManager = (GridLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager == null)
                    return;

                if(newState != RecyclerView.SCROLL_STATE_IDLE || isLoading || !hasMore)
                    return;

                int totalItemCount = layoutManager.getItemCount();

                if(layoutManager.findFirstVisibleItemPosition() + layoutManager.getChildCount() < totalItemCount)
                    return;

                if (totalItemCount <= 0 || totalItemCount % pageSize != 0)
                    return;

                loadNextPage();
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
            }
        });
    }
    private void setupSearch() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                searchHandler.removeCallbacksAndMessages(null);
                searchHandler.postDelayed(() -> resetAndLoadFirstPage(), SEARCH_DELAY_MS);
            }
        });
    }
    private void setupActivityResultLaunchers() {
        productDetailLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result ->
            {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    if (data.hasExtra("product_added") && data.hasExtra("title") && data.hasExtra("quantity")) {
                        String title = data.getStringExtra("title");
                        int quantity = data.getIntExtra("quantity", -1);

                        Toast.makeText(MainActivity.this, quantity + " × " + title + " добавлено в корзину!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        );

        loginLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> handleAuthResult(result.getResultCode(), result.getData())
        );

        registerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> handleAuthResult(result.getResultCode(), result.getData())
        );
    }

    private void showMainScreen() {
        mainScreen.setVisibility(View.VISIBLE);
        cartScreen.setVisibility(View.GONE);
        profileScreen.setVisibility(View.GONE);

        findViewById(R.id.searchInputLayout).setVisibility(View.VISIBLE);

        TextView titleTextView = findViewById(R.id.titleTextView);
        titleTextView.setText(getString(R.string.app_name_russian));
    }
    private void showCartScreen() {
        mainScreen.setVisibility(View.GONE);
        cartScreen.setVisibility(View.VISIBLE);
        profileScreen.setVisibility(View.GONE);

        findViewById(R.id.searchInputLayout).setVisibility(View.GONE);

        TextView titleTextView = findViewById(R.id.titleTextView);
        titleTextView.setText("Корзина");

        updateCartVisibility();
        loadCartData();
    }
    private void showProfileScreen() {
        mainScreen.setVisibility(View.GONE);
        cartScreen.setVisibility(View.GONE);
        profileScreen.setVisibility(View.VISIBLE);

        findViewById(R.id.searchInputLayout).setVisibility(View.GONE);

        TextView titleTextView = findViewById(R.id.titleTextView);
        titleTextView.setText("Профиль");

        checkAuthState();
    }
    private void showCartWithItems(List<CartItem> items, double totalAmount) {
        cartEmptyText.setVisibility(View.GONE);
        totalCard.setVisibility(View.VISIBLE);
        checkoutButton.setVisibility(View.VISIBLE);

        updateTotalAmount(totalAmount);

        if (cartAdapter != null) {
            cartAdapter.submitList(items);
            updateCartVisibility();
        }
    }
    private void showCartErrorText(String infoText) {
        cartEmptyText.setText(infoText);
        cartEmptyText.setVisibility(View.VISIBLE);
        totalCard.setVisibility(View.GONE);
        checkoutButton.setVisibility(View.GONE);
        cartAdapter.submitList(new ArrayList<>());
    }
    private void showProductsCatalogErrorText(boolean show, String message) {
        if (emptyStateText != null && mainScreen.getVisibility() == View.VISIBLE) {
            emptyStateText.setVisibility(show ? View.VISIBLE : View.GONE);
            emptyStateText.setText(message);
            productsRecyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
            Log.e("MainActivity", message);
        }
    }
    private void showProductsCatalogErrorAndKeepMenu() {
        if (emptyStateText != null && mainScreen.getVisibility() == View.VISIBLE) {
            emptyStateText.setVisibility(View.VISIBLE);
            emptyStateText.setText("Нет подключения к интернету");
            productsRecyclerView.setVisibility(View.VISIBLE);
            Log.w("MainActivity", "Нет подключения к интернету");
        }
    }

    private void loadFirstPage() {
        currentPage = 0;
        hasMore = true;
        loadProducts();
    }
    private void loadNextPage() {
        if (allProducts.isEmpty())
            return;

        currentPage++;
        loadProducts();
    }
    private void resetAndLoadFirstPage() {
        int oldSize = allProducts.size();
        allProducts.clear();
        if (oldSize > 0)
            productAdapter.notifyItemRangeRemoved(0, oldSize);
        loadFirstPage();
    }

    private void loadProducts() {
        if (isLoading)
            return;

        isLoading = true;
        String lastSearchQuery = searchEditText.getText().toString().trim();

        if (!isNetworkAvailable()) {
            showProductsCatalogErrorAndKeepMenu();
            isLoading = false;
            return;
        }

        productsManager.getProductsFiltered(
                selectedCategoryId.equals("all") ? "" : selectedCategoryId,
                lastSearchQuery.isEmpty() ? "" : lastSearchQuery,
                pageSize,
                currentPage * pageSize,
                new ProductsManager.ProductsFilteredListener() {
                    @Override
                    public void onSuccess(List<Product> newProducts, double totalAmount, boolean hasNext ) {
                        runOnUiThread(() -> {
                            isLoading = false;

                            if (newProducts != null && !newProducts.isEmpty()) {
                                if (currentPage == 0) {
                                    int oldSize = allProducts.size();
                                    allProducts.clear();
                                    if (oldSize > 0)
                                        productAdapter.notifyItemRangeRemoved(0, oldSize);

                                    allProducts.addAll(newProducts);
                                    productAdapter.notifyItemRangeInserted(0, newProducts.size());
                                } else {
                                    int startPosition = allProducts.size();
                                    allProducts.addAll(newProducts);
                                    productAdapter.notifyItemRangeInserted(startPosition, newProducts.size());
                                }

                                hasMore = hasNext;

                                if (allProducts.isEmpty())
                                    showProductsCatalogErrorText(true, "Товары не найдены");
                                else
                                    showProductsCatalogErrorText(false, "");

                                SwipeRefreshLayout swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
                                if (swipeRefreshLayout.isRefreshing() && currentPage == 0)
                                    Toast.makeText(MainActivity.this, "Товары обновлены", Toast.LENGTH_SHORT).show();

                            } else if (currentPage == 0) {
                                int oldSize = allProducts.size();
                                allProducts.clear();
                                if (oldSize > 0)
                                    productAdapter.notifyItemRangeRemoved(0, oldSize);
                                showProductsCatalogErrorText(true, "Товары не найдены");
                                hasMore = false;
                            }
                        });
                    }

                    @Override
                    public void onError(String errorMessage) {
                        runOnUiThread(() -> {
                            isLoading = false;
                            hasMore = false;
                            showProductsCatalogErrorText(true, errorMessage);
                        });
                    }
                });
    }
    private void loadCartData() {
        if (!authManager.isLoggedIn()) {
            showCartErrorText("Войдите в аккаунт для просмотра корзины");
            return;
        }

        totalCard.setVisibility(View.GONE);
        checkoutButton.setVisibility(View.GONE);

        cartManager.getCartItems(new CartManager.CartItemsListener() {
            @Override
            public void onSuccess(List<CartItem> items, double totalAmount) {
                runOnUiThread(() -> {
                    showCartWithItems(items, totalAmount);
                    updateCartVisibility();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();

                    showCartErrorText("Ошибка загрузки корзины");
                });
            }
        });
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager == null)
            return false;

        Network network = connectivityManager.getActiveNetwork();
        if (network == null)
            return false;

        NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(network);
        return networkCapabilities != null &&
                (networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                        networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN));
    }

    private void openLoginActivity() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        loginLauncher.launch(intent);
    }
    private void openRegisterActivity() {
        Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        registerLauncher.launch(intent);
    }

    private void checkAuthState() {
        if (authManager.isLoggedIn()) {

            guestLayout.setVisibility(View.GONE);
            userInfoLayout.setVisibility(View.VISIBLE);

            String savedLogin = authManager.getSavedLogin();
            if (savedLogin != null) {
                userNameTextView.setText(savedLogin);
                loginInfoTextView.setText(savedLogin);
                userEmailTextView.setText(String.format("%s@example.com", savedLogin));
                emailInfoTextView.setText(String.format("%s@example.com", savedLogin));
            }
        } else {
            guestLayout.setVisibility(View.VISIBLE);
            userInfoLayout.setVisibility(View.GONE);

            userNameTextView.setText("Гость");
            userEmailTextView.setText("Не авторизован");
        }
    }
    private void handleAuthResult(int resultCode, Intent data) {
        if (resultCode == RESULT_OK && data != null) {
            String temp_login = data.getStringExtra("user_login");
            String login = temp_login != null ? temp_login : data.getStringExtra("registered_login");

            if (login != null) {
                Toast.makeText(this, "Добро пожаловать, " + login, Toast.LENGTH_SHORT).show();

                if (profileScreen.getVisibility() == View.VISIBLE)
                    checkAuthState();
            }
        }
    }
    private void logout() {
        authManager.logout();
        Toast.makeText(this, "Вы вышли из аккаунта", Toast.LENGTH_SHORT).show();
        checkAuthState();
    }

    @Override
    public void onProductClick(Product product) {
        Intent intent = new Intent(MainActivity.this, ProductDetailActivity.class);
        intent.putExtra("product_id", product.getId());
        productDetailLauncher.launch(intent);
    }

    @Override
    public void onAddToCartClick(Product product) {
        if (!authManager.isLoggedIn()) {
            runOnUiThread(() -> Toast.makeText(this, "Войдите в аккаунт", Toast.LENGTH_SHORT).show());
            return;
        }

        cartManager.addToCart(product.getId(), new CartManager.CartUpdateListener() {
            @Override
            public void onSuccess(List<CartItem> updatedItems, double totalAmount) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, product.getTitle() + " добавлен в корзину!", Toast.LENGTH_SHORT).show();

                    cartAdapter.submitList(updatedItems);
                    totalPrice.setText(String.format("%.0f ₽", totalAmount));

                    updateCartVisibility();
                });
            }

            @Override
            public void onError(String errorMessage) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_SHORT).show());
            }
        });
    }
    private void updateTotalAmountFromAdapter() {
        if (cartAdapter == null || cartScreen.getVisibility() != View.VISIBLE)
            return;

        double total;
        List<CartItem> items = cartAdapter.getItems();

        total = items.stream().mapToDouble(item -> item.getPrice() * item.getQuantity()).sum();

        runOnUiThread(() -> {
            if (totalPrice != null)
                totalPrice.setText(String.format("%.0f ₽", total));

            updateCartVisibility();
        });
    }
    private void updateTotalAmount(double totalAmount) {
        if (cartAdapter == null || cartScreen.getVisibility() != View.VISIBLE)
            return;

        runOnUiThread(() -> {
            if (totalPrice != null)
                totalPrice.setText(String.format("%.0f ₽", totalAmount));

            updateCartVisibility();
        });
    }
    private void updateCartVisibility() {
        if (cartScreen.getVisibility() != View.VISIBLE)
            return;

        boolean hasItems = cartAdapter != null && !cartAdapter.getItems().isEmpty();

        runOnUiThread(() -> {
            if (hasItems) {
                cartEmptyText.setVisibility(View.GONE);
                totalCard.setVisibility(View.VISIBLE);
                checkoutButton.setVisibility(View.VISIBLE);
            } else {
                cartEmptyText.setVisibility(View.VISIBLE);
                cartEmptyText.setText("Ваша корзина пуста");
                totalCard.setVisibility(View.GONE);
                checkoutButton.setVisibility(View.GONE);
            }
        });
    }
}