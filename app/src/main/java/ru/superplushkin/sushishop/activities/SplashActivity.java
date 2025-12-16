package ru.superplushkin.sushishop.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.OvershootInterpolator;
import android.view.animation.ScaleAnimation;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import ru.superplushkin.sushishop.R;
import ru.superplushkin.sushishop.managers.ApiManager;
import ru.superplushkin.sushishop.managers.AuthManager;
import ru.superplushkin.sushishop.managers.ProductsManager;
import ru.superplushkin.sushishop.models.PreloadedData;
import ru.superplushkin.sushishop.models.Product;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private AuthManager authManager;
    private ProductsManager productsManager;

    private ProgressBar progressBar;
    private TextView percentageTextView;
    private MaterialCardView welcomeCard;

    private volatile boolean speedUpProgress = false;
    private final Handler progressHandler = new Handler();

    private final AtomicInteger imagesLoadedCount = new AtomicInteger(0);
    private double imagesToLoad = 0;

    private final PreloadedData preloadedData = new PreloadedData();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        authManager = AuthManager.getInstance();
        productsManager = ProductsManager.getInstance();

        progressBar = findViewById(R.id.loadingProgressBar);
        percentageTextView = findViewById(R.id.percentageTextView);
        welcomeCard = findViewById(R.id.welcomeCard);

        startProgressAnimation();
        authManager.tryAutoLogin(this::loadProducts);
    }

    private void startProgressAnimation() {
        var progressStatus = new AtomicInteger();

        new Thread(() -> {
            while (progressStatus.get() < 100) {
                int increment = speedUpProgress ? 5 : 1;
                progressStatus.set(Math.min(100, progressStatus.get() + increment));

                progressHandler.post(() -> {
                    progressBar.setProgress(progressStatus.get());
                    percentageTextView.setText(progressStatus + "%");
                });

                try {
                    Thread.sleep(speedUpProgress ? 20 : 50);
                } catch (InterruptedException e) {
                    break;
                }
            }

            progressHandler.post(() -> {
                progressBar.setProgress(100);
                percentageTextView.setText("100%");
                showWelcomeAnimation();
            });
        }).start();
    }

    private void loadProducts() {
        productsManager.getProductsFiltered("", "", MainActivity.pageSize, 0, new ProductsManager.ProductsFilteredListener() {
            @Override
            public void onSuccess(List<Product> products, double size, boolean hasNext) {
                runOnUiThread(() -> {
                    if (products != null && !products.isEmpty()) {
                        preloadedData.setProducts(products);
                        preloadedData.setTotalProducts(size);
                        preloadedData.setHasMore(hasNext);

                        imagesToLoad = size;
                        loadImages(products);
                        return;
                    }

                    speedUpProgress = true;
                });
            }

            @Override
            public void onError(String errorMessage) {
                speedUpProgress = true;
            }
        });
    }
    private void loadImages(List<Product> products) {
        productsManager.preloadImages(products, new ApiManager.ImageLoaderCallback() {
            @Override
            public void onImageLoaded() {
                imagesLoadedCount.incrementAndGet();
                if (!speedUpProgress && imagesLoadedCount.get() > imagesToLoad / 2)
                    speedUpProgress = true;
            }

            @Override
            public void onPreloadComplete() {
                speedUpProgress = true;
            }
        });
    }

    private void showWelcomeAnimation() {
        LinearLayout progressContainer = findViewById(R.id.progressContainer);
        progressContainer.setVisibility(View.GONE);

        welcomeCard.setVisibility(View.VISIBLE);

        AlphaAnimation fadeIn = new AlphaAnimation(0.0f, 1.0f);
        fadeIn.setDuration(800);
        fadeIn.setFillAfter(true);

        ScaleAnimation scaleIn = new ScaleAnimation(
            0.8f, 1.0f, 0.8f, 1.0f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        );
        scaleIn.setDuration(800);

        AnimationSet animationSet = new AnimationSet(true);
        animationSet.addAnimation(fadeIn);
        animationSet.addAnimation(scaleIn);
        animationSet.setInterpolator(new OvershootInterpolator());

        welcomeCard.startAnimation(animationSet);

        progressHandler.postDelayed(this::endAppLoading, 800);
    }
    private void endAppLoading() {
        progressHandler.post(() -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            intent.putExtra("preloaded_data", preloadedData);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        progressHandler.removeCallbacksAndMessages(null);
    }
}