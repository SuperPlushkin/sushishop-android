package ru.superplushkin.sushishop.managers;

import android.widget.ImageView;

import java.util.List;

import ru.superplushkin.sushishop.adapters.ImagePagerAdapter;
import ru.superplushkin.sushishop.models.Product;
import ru.superplushkin.sushishop.models.ProductsResponse;

public class ProductsManager implements ImagePagerAdapter.IImageLoader {

    private static ProductsManager instance;
    private final ApiManager apiManager;

    private ProductsManager() {
        this.apiManager = ApiManager.getInstance();
    }

    public static synchronized ProductsManager getInstance() {
        if (instance == null)
            instance = new ProductsManager();
        return instance;
    }

    public void getProduct(int productId, ProductListener listener) {
        apiManager.getProduct(productId, new ApiManager.GetProductCallback() {
            @Override
            public void onSuccess(Product product) {
                if (listener != null)
                    listener.onSuccess(product);
            }

            @Override
            public void onError(String errorMessage, boolean isProductNotExist) {
                if (listener != null)
                    listener.onError(errorMessage, isProductNotExist);
            }
        });
    }
    public void getProductsFiltered(String category, String filter, Integer limited, Integer offset, ProductsFilteredListener listener) {
        apiManager.getProductsFiltered(category, filter, limited, offset, new ApiManager.GetFilteredProductsCallback() {
            @Override
            public void onSuccess(ProductsResponse productsResponse) {
                if (listener != null){
                    List<Product> products = productsResponse.getProducts();
                    int count = productsResponse.getSize();
                    boolean hasMore = productsResponse.isHasNext();
                    listener.onSuccess(products, count, hasMore);
                }

            }

            @Override
            public void onError(String errorMessage) {
                if (listener != null)
                    listener.onError(errorMessage);
            }
        });
    }

    public void preloadImages(List<Product> products, ApiManager.ImageLoaderCallback callback){
        apiManager.preloadImages(products, callback);
    }
    public void loadProductImage(ImageView imageView, String imageUrl){
        apiManager.loadProductImage(imageView, imageUrl);
    }

    public interface ProductsFilteredListener {
        void onSuccess(List<Product> items, double totalAmount, boolean hasMore);
        void onError(String message);
    }
    public interface ProductListener {
        void onSuccess(Product item);
        void onError(String message, boolean isProductNotExist);
    }
}
