package ru.superplushkin.sushishop.managers;

import android.widget.ImageView;

import androidx.annotation.NonNull;

import com.google.gson.JsonObject;
import com.squareup.picasso.NetworkPolicy;
import com.squareup.picasso.Picasso;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import ru.superplushkin.sushishop.R;
import ru.superplushkin.sushishop.subclasses.ApiEndpoints;
import ru.superplushkin.sushishop.models.CartItem;
import ru.superplushkin.sushishop.models.CartResponse;
import ru.superplushkin.sushishop.models.Product;
import ru.superplushkin.sushishop.models.ProductsResponse;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ApiManager {
    private final String BASE_URL = "http://95.154.89.8:9005/api/";

    private static ApiManager instance;
    private final ApiEndpoints apiEndpoints;
    private final AuthManager authManager;

    private ApiManager() {
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

        authManager = AuthManager.getInstance();

        Interceptor authInterceptor = chain -> {
            okhttp3.Request originalRequest = chain.request();

            String token = authManager.getToken();

            if (token != null && !token.isEmpty()) {
                okhttp3.Request.Builder requestBuilder = originalRequest.newBuilder().header("Authorization", "Bearer " + token);
                return chain.proceed(requestBuilder.build());
            }
            return chain.proceed(originalRequest);
        };

        Interceptor refreshTokenInterceptor = chain -> {
            okhttp3.Request originalRequest = chain.request();
            okhttp3.Response response = chain.proceed(originalRequest);

            if (response.code() == 401) { // 401 возможно токен истек

                login(authManager.getSavedLogin(), authManager.getSavedPassword(), new AuthCallback() {
                    @Override
                    public void onSuccess(String token) {
                        authManager.saveToken(token);
                    }

                    @Override
                    public void onError(String message) {
                        authManager.logout();
                    }
                });
            }
            return response;
        };

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(2, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .writeTimeout(8, TimeUnit.SECONDS)
                .addInterceptor(loggingInterceptor)
                .addInterceptor(authInterceptor)
                .addInterceptor(refreshTokenInterceptor)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        this.apiEndpoints = retrofit.create(ApiEndpoints.class);
    }

    public static synchronized ApiManager getInstance() {
        if (instance == null)
            instance = new ApiManager();
        return instance;
    }

    public void login(String login, String password, AuthCallback callback) {
        JsonObject body = new JsonObject();
        body.addProperty("login", login);
        body.addProperty("password", password);

        Call<ResponseBody> call = apiEndpoints.login(body);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        String responseBody = response.body().string();
                        AuthManager.getInstance().saveToken(responseBody);
                        callback.onSuccess(responseBody);
                    } else {
                        String error = response.errorBody() != null ?
                                response.errorBody().string() : "Ошибка " + response.code();
                        callback.onError(error);
                    }
                } catch (IOException e) {
                    callback.onError("Ошибка чтения ответа: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                callback.onError(getNetworkErrorMessage(t));
            }
        });
    }
    public void register(String login, String email, String password, BaseCallback callback) {
        JsonObject body = new JsonObject();
        body.addProperty("login", login);
        body.addProperty("email", email);
        body.addProperty("password", password);

        Call<ResponseBody> call = apiEndpoints.register(body);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                try {
                    if (response.isSuccessful()) {
                        assert response.body() != null;

                        String message = response.body().string();
                        callback.onSuccess(message);
                    } else {
                        String error = response.errorBody() != null ? response.errorBody().string() : "Ошибка " + response.code();
                        callback.onError(error);
                    }
                } catch (IOException e) {
                    callback.onError("Ошибка чтения ответа: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                callback.onError(getNetworkErrorMessage(t));
            }
        });
    }

    public void getProductsFiltered(String category, String filter, Integer limited, Integer offset, GetFilteredProductsCallback callback) {
        Call<ProductsResponse> call = apiEndpoints.getProductsFiltered(category, filter, limited, offset);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ProductsResponse> call, @NonNull Response<ProductsResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ProductsResponse products = response.body();
                    callback.onSuccess(products);
                } else {
                    String error = getErrorMessage(response);
                    callback.onError(error);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProductsResponse> call, @NonNull Throwable t) {
                callback.onError(getNetworkErrorMessage(t));
            }
        });
    }
    public void getProduct(int productId, GetProductCallback callback){
        Call<Product> call = apiEndpoints.getProduct(productId);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Product> call, @NonNull Response<Product> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Product product = response.body();
                    callback.onSuccess(product);
                } else {
                    String error = getErrorMessage(response);
                    callback.onError(error, true);
                }
            }

            @Override
            public void onFailure(@NonNull Call<Product> call, @NonNull Throwable t) {
                callback.onError(getNetworkErrorMessage(t), false);
            }
        });
    }
    public void preloadImages(List<Product> products, ApiManager.ImageLoaderCallback callback) {
        if (products == null || products.isEmpty()) {
            if (callback != null)
                callback.onPreloadComplete();
            return;
        }

        int imagesToLoad = 0;

        for (Product product : products) {
            String imageUrl = product.getImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                imagesToLoad++;
                String fullUrl = buildFullImageUrl(imageUrl);

                Picasso.get().load(fullUrl).fetch(new com.squareup.picasso.Callback() {
                    @Override
                    public void onSuccess() {
                        if (callback != null)
                            callback.onImageLoaded();
                    }

                    @Override
                    public void onError(Exception e) {
                        if (callback != null)
                            callback.onImageLoaded();
                    }
                });
            }
        }

        if (imagesToLoad == 0 && callback != null)
            callback.onPreloadComplete();
    }
    public void loadProductImage(ImageView imageView, String imageUrl) {
        imageView.setImageResource(R.drawable.sushi_sample);

        if (imageUrl == null || imageUrl.isEmpty())
            return;

        String fullUrl = buildFullImageUrl(imageUrl);

        Picasso.get().load(fullUrl)
                .networkPolicy(NetworkPolicy.OFFLINE)
                .placeholder(R.drawable.sushi_sample)
                .error(R.drawable.sushi_sample)
                .into(imageView, new com.squareup.picasso.Callback() {
                    @Override
                    public void onSuccess() { }

                    @Override
                    public void onError(Exception e) {
                        Picasso.get().load(fullUrl)
                                .placeholder(R.drawable.sushi_sample)
                                .error(R.drawable.sushi_sample)
                                .into(imageView);
                    }
                });
    }

    public void getCart(GetCartItemsCallback callback){
        Call<CartResponse> call = apiEndpoints.getCart();
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<CartResponse> call, @NonNull Response<CartResponse> response) {
                var body = response.body();

                if (response.isSuccessful() && body != null) {
                    callback.onSuccess(body.getItems(), body.getTotal());
                } else {
                    String error = getErrorMessage(response);
                    callback.onError(error);
                }
            }

            @Override
            public void onFailure(@NonNull Call<CartResponse> call, @NonNull Throwable t) {
                callback.onError(getNetworkErrorMessage(t));
            }
        });
    }
    public void addToCart(int productId, BaseCallback callback){
        Call<Void> call = apiEndpoints.addToCart(productId);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess("Успешно добавлен товар в корзину!");
                } else {
                    String error = getErrorMessage(response);
                    callback.onError(error);
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(getNetworkErrorMessage(t));
            }
        });
    }
    public void updateCartItem(int productId, int quantity, BaseCallback callback) {
        Call<ResponseBody> call = apiEndpoints.updateCartItem(productId, quantity);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        String message = response.body().string();
                        callback.onSuccess(message);
                    } else {
                        String error = response.errorBody() != null ?
                                response.errorBody().string() : "Ошибка " + response.code();
                        callback.onError(error);
                    }
                } catch (IOException e) {
                    callback.onError("Ошибка чтения ответа: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                callback.onError(getNetworkErrorMessage(t));
            }
        });
    }
    public void removeFromCart(int productId, BaseCallback callback) {
        Call<ResponseBody> call = apiEndpoints.removeFromCart(productId);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        String message = response.body().string();
                        callback.onSuccess(message);
                    } else {
                        String error = response.errorBody() != null && response.errorBody().string().isEmpty() ?
                                response.errorBody().string() : "Ошибка " + response.code();
                        callback.onError(error);
                    }
                } catch (IOException e) {
                    callback.onError("Ошибка чтения ответа: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                callback.onError(getNetworkErrorMessage(t));
            }
        });
    }

    private String getErrorMessage(Response<?> response) {
        try {
            return response.errorBody() != null ? response.errorBody().string() : "Ошибка сервера: " + response.code();
        } catch (IOException e) {
            return "Ошибка: " + response.code();
        }
    }
    private String getNetworkErrorMessage(Throwable t) {
        if (t instanceof SocketTimeoutException) {
            return "Время ожидания истекло";
        } else if (t instanceof IOException) {
            return "Проблемы с сетью";
        } else {
            return "Ошибка: " + t.getMessage();
        }
    }

    public String buildFullImageUrl(String imageUrl) {
        if (imageUrl.startsWith("http"))
            return imageUrl;
        else if (imageUrl.contains("image/"))
            return BASE_URL + imageUrl;
        else
            return BASE_URL + "image/" + imageUrl;
    }


    public interface ImageLoaderCallback {
        void onImageLoaded();
        void onPreloadComplete();
    }


    public interface BaseCallback {
        void onSuccess(String message);
        void onError(String message);
    }
    public interface AuthCallback {
        void onSuccess(String token);
        void onError(String message);
    }
    public interface GetCartItemsCallback {
        void onSuccess(List<CartItem> cartItems, double totalAmount);
        void onError(String message);
    }

    public interface GetFilteredProductsCallback {
        void onSuccess(ProductsResponse products);
        void onError(String message);
    }
    public interface GetProductCallback {
        void onSuccess(Product product);
        void onError(String message, boolean isProductNotExist);
    }
}