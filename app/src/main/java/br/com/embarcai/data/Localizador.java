package br.com.embarcai.data;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import androidx.core.content.ContextCompat;
import br.com.embarcai.R;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public final class Localizador {
    public interface Ponto {
        void onPonto(double lat, double lng);
        void onErro(String mensagem);
    }

    private Localizador() {}

    public static boolean permitido(Context context) {
        return concedida(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
            || concedida(context, android.Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    public static void posicao(Context context, Ponto ponto) {
        if (!permitido(context)) {
            ponto.onErro(context.getString(R.string.permita_local));
            return;
        }
        LocationManager manager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (manager == null) {
            ponto.onErro(context.getString(R.string.sem_gps));
            return;
        }
        String provider = provider(manager);
        if (provider == null) {
            ponto.onErro(context.getString(R.string.ative_local));
            return;
        }
        pedir(manager, provider, ponto, context);
    }

    public static void nome(Context context, double lat, double lng, Api.Callback<String> callback) {
        Handler main = new Handler(Looper.getMainLooper());
        Executors.newSingleThreadExecutor().execute(() -> {
            String achado = context.getString(R.string.local_capturado);
            try {
                Geocoder geocoder = new Geocoder(context, Locale.forLanguageTag("pt-BR"));
                List<Address> lista = enderecos(geocoder, lat, lng);
                if (lista != null && !lista.isEmpty()) {
                    Address endereco = lista.get(0);
                    if (tem(endereco.getThoroughfare())) achado = endereco.getThoroughfare();
                    else if (tem(endereco.getSubLocality())) achado = endereco.getSubLocality();
                    else if (tem(endereco.getLocality())) achado = endereco.getLocality();
                }
            } catch (Exception ignored) {
                achado = context.getString(R.string.local_capturado);
            }
            String nome = achado;
            main.post(() -> callback.onSuccess(nome));
        });
    }

    @SuppressWarnings("deprecation")
    private static List<Address> enderecos(Geocoder geocoder, double lat, double lng) throws Exception {
        return geocoder.getFromLocation(lat, lng, 1);
    }

    @SuppressLint("MissingPermission")
    private static void pedir(LocationManager manager, String provider, Ponto ponto, Context context) {
        Handler main = new Handler(Looper.getMainLooper());
        if (Build.VERSION.SDK_INT >= 30) {
            manager.getCurrentLocation(provider, null, Executors.newSingleThreadExecutor(), location ->
                main.post(() -> entregar(location, ponto, context))
            );
            return;
        }
        manager.requestSingleUpdate(provider, new android.location.LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                main.post(() -> entregar(location, ponto, context));
            }

            @Override
            public void onProviderEnabled(String providerName) {}

            @Override
            public void onProviderDisabled(String providerName) {}
        }, Looper.getMainLooper());
    }

    private static void entregar(Location location, Ponto ponto, Context context) {
        if (location == null) ponto.onErro(context.getString(R.string.posicao_falhou));
        else ponto.onPonto(location.getLatitude(), location.getLongitude());
    }

    private static String provider(LocationManager manager) {
        if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) return LocationManager.GPS_PROVIDER;
        if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) return LocationManager.NETWORK_PROVIDER;
        return null;
    }

    private static boolean concedida(Context context, String permissao) {
        return ContextCompat.checkSelfPermission(context, permissao) == PackageManager.PERMISSION_GRANTED;
    }

    private static boolean tem(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }
}
