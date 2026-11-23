package br.com.embarcai;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class EmbarcaiApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }
}
