package ru.superplushkin.sushishop;

import android.app.Application;

import ru.superplushkin.sushishop.managers.AuthManager;

public class SushiShopApp extends Application {

    @lombok.Getter
    private static SushiShopApp instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        AuthManager.getInstance().init(instance);
    }
}