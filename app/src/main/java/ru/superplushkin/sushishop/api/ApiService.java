package ru.superplushkin.sushishop.api;

import com.google.gson.JsonObject;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import ru.superplushkin.sushishop.models.CartItem;
import ru.superplushkin.sushishop.models.CartResponse;
import ru.superplushkin.sushishop.models.Product;
import ru.superplushkin.sushishop.models.ProductsResponse;

public interface ApiService {

    @POST("login")
    @Headers("Content-Type: application/json")
    Call<ResponseBody> login(@Body JsonObject body);

    @POST("reg")
    @Headers("Content-Type: application/json")
    Call<ResponseBody> register(@Body JsonObject body);

    @GET("products")
    Call<ProductsResponse> getProductsFiltered(
        @Query("category") String category,
        @Query("filter") String filter,
        @Query("limited") Integer limited,
        @Query("offset") Integer offset
    );

    @GET("product/{id}")
    Call<Product> getProduct(@Path("id") int productId);

    @GET("basket/get")
    Call<CartResponse> getCart();

    @POST("basket/add/{id}")
    Call<Void> addToCart(@Path("id") int productId);

    @PUT("basket/update/{id}")
    Call<ResponseBody> updateCartItem(
        @Path("id") int productId,
        @Query("quantity") int quantity
    );

    @POST("basket/delete/{id}")
    Call<ResponseBody> removeFromCart(@Path("id") int productId);
}