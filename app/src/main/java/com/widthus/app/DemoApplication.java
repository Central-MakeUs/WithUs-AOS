package com.widthus.app;


import android.app.Application;
import android.content.Context;

import com.kakao.sdk.common.KakaoSdk;
import com.withus.app.BuildConfig;

import dagger.hilt.android.HiltAndroidApp;
import timber.log.Timber;

@HiltAndroidApp
public class DemoApplication extends Application {
    private static DemoApplication instance;

    public DemoApplication() {
        super();
        instance = this;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        KakaoSdk.init(this, "6b31fa2ec8c3f03f01844c279953f769");

//        if (BuildConfig.DEBUG) {
//            Timber.plant(new Timber.DebugTree());
//        }

        Timber.plant(new Timber.DebugTree());

    }

    public static Context getKoiAppContext() {
        return instance.getApplicationContext();
    }
}