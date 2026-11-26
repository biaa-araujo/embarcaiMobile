package br.com.embarcai.data;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.core.content.ContextCompat;
import br.com.embarcai.R;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

public final class Localizador {
    private static final long FRESCURA_MS = 45_000;
    private static final long ACEITAVEL_MS = 5 * 60_000;
    private static final long ANTIGA_MS = 30 * 60_000;
    private static final long ESPERA_MS = 12_000;
    private static final float PRECISAO_BOA = 80f;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService GEO = Executors.newCachedThreadPool();

    private static int geracao;
    private static LocationManager managerAtivo;
    private static LocationListener ouvinte;
    private static Runnable espera;

    public interface Ponto {
        void onPonto(double lat, double lng);
        void onErro(String mensagem);
    }

    private Localizador() {}

    public static boolean permitido(Context context) {
        return concedida(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
            || concedida(context, android.Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    public static void parar() {
        geracao++;
        cancelarEscuta();
    }

    public static String rotulo(Context context, double lat, double lng) {
        String coords = String.format(Locale.US, "%.5f, %.5f", lat, lng);
        return context.getString(R.string.local_capturado) + " (" + coords + ")";
    }

    @SuppressLint("MissingPermission")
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
        boolean fino = concedida(context, android.Manifest.permission.ACCESS_FINE_LOCATION);
        boolean gps = fino && ligado(manager, LocationManager.GPS_PROVIDER);
        boolean rede = ligado(manager, LocationManager.NETWORK_PROVIDER);
        if (!gps && !rede) {
            ponto.onErro(context.getString(R.string.ative_local));
            return;
        }

        parar();
        final int pedido = geracao;
        Location cache = conhecida(manager, fino);
        final Location[] entregue = new Location[1];
        final Location[] melhor = new Location[] {cache};
        if (util(cache, ACEITAVEL_MS)) {
            entregue[0] = cache;
            ponto.onPonto(cache.getLatitude(), cache.getLongitude());
            if (util(cache, FRESCURA_MS) && precisa(cache)) return;
        }

        ouvinte = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (pedido != geracao || !preferivel(location, melhor[0])) return;
                melhor[0] = location;
                Location anterior = entregue[0];
                boolean melhorou = anterior != null
                    && location.getAccuracy() > 0
                    && (anterior.getAccuracy() <= 0 || location.getAccuracy() < anterior.getAccuracy() * 0.7f);
                if (anterior == null || melhorou) {
                    entregue[0] = location;
                    ponto.onPonto(location.getLatitude(), location.getLongitude());
                }
                if (precisa(location)) MAIN.post(Localizador::cancelarEscuta);
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {}

            @Override
            public void onProviderEnabled(String provider) {}

            @Override
            public void onProviderDisabled(String provider) {}
        };
        managerAtivo = manager;
        boolean escutando = false;
        if (gps) escutando = registrar(manager, LocationManager.GPS_PROVIDER, ouvinte);
        if (rede) escutando = registrar(manager, LocationManager.NETWORK_PROVIDER, ouvinte) || escutando;
        if (!escutando) {
            ouvinte = null;
            managerAtivo = null;
            if (entregue[0] == null) ponto.onErro(falha(context));
            return;
        }

        espera = () -> {
            if (pedido != geracao) return;
            if (entregue[0] == null) {
                Location ultima = melhor[0] != null ? melhor[0] : conhecida(manager, fino);
                if (util(ultima, ANTIGA_MS)) ponto.onPonto(ultima.getLatitude(), ultima.getLongitude());
                else ponto.onErro(falha(context));
            }
            cancelarEscuta();
        };
        MAIN.postDelayed(espera, ESPERA_MS);
    }

    public static void nome(Context context, double lat, double lng, Api.Callback<String> callback) {
        GEO.execute(() -> {
            String achado = geocoder(context, lat, lng);
            if (!tem(achado)) achado = nominatim(lat, lng);
            if (!tem(achado)) achado = rotulo(context, lat, lng);
            String nome = achado;
            MAIN.post(() -> callback.onSuccess(nome));
        });
    }

    private static void cancelarEscuta() {
        if (espera != null) {
            MAIN.removeCallbacks(espera);
            espera = null;
        }
        if (managerAtivo != null && ouvinte != null) {
            try {
                managerAtivo.removeUpdates(ouvinte);
            } catch (Exception ignored) {
                // o provedor já foi desligado
            }
        }
        managerAtivo = null;
        ouvinte = null;
    }

    @SuppressLint("MissingPermission")
    @SuppressWarnings("deprecation")
    private static boolean registrar(LocationManager manager, String provider, LocationListener listener) {
        try {
            if (!manager.isProviderEnabled(provider)) return false;
            manager.requestLocationUpdates(provider, 1000, 0, listener, Looper.getMainLooper());
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    @SuppressLint("MissingPermission")
    private static Location conhecida(LocationManager manager, boolean fino) {
        String[] provedores = fino
            ? new String[] {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}
            : new String[] {LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER};
        Location melhorLocal = null;
        for (String provedor : provedores) {
            try {
                Location local = manager.getLastKnownLocation(provedor);
                if (preferivel(local, melhorLocal)) melhorLocal = local;
            } catch (Exception ignored) {
                // provedor ausente neste aparelho
            }
        }
        return melhorLocal;
    }

    private static String geocoder(Context context, double lat, double lng) {
        ExecutorService tentativa = Executors.newSingleThreadExecutor();
        try {
            Future<String> futuro = tentativa.submit(() -> {
                if (!Geocoder.isPresent()) return null;
                Geocoder geocoder = new Geocoder(context, Locale.forLanguageTag("pt-BR"));
                List<Address> lista = enderecos(geocoder, lat, lng);
                if (lista == null || lista.isEmpty()) return null;
                return deEndereco(lista.get(0));
            });
            return futuro.get(5, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            return null;
        } finally {
            tentativa.shutdownNow();
        }
    }

    @SuppressWarnings("deprecation")
    private static List<Address> enderecos(Geocoder geocoder, double lat, double lng) throws Exception {
        return geocoder.getFromLocation(lat, lng, 1);
    }

    private static String deEndereco(Address endereco) {
        if (endereco == null) return null;
        String rua = limpo(endereco.getThoroughfare());
        String bairro = limpo(endereco.getSubLocality());
        if (rua == null) {
            String nome = limpo(endereco.getFeatureName());
            if (nome != null && !nome.matches("\\d+")) rua = nome;
        }
        if (rua != null && bairro != null && !rua.equals(bairro)) return rua + ", " + bairro;
        if (rua != null) return rua;
        if (bairro != null) return bairro;
        return limpo(endereco.getLocality());
    }

    private static String nominatim(double lat, double lng) {
        HttpURLConnection conexao = null;
        try {
            String url = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&accept-language=pt-BR&zoom=18&lat=%.6f&lon=%.6f",
                lat,
                lng
            );
            conexao = (HttpURLConnection) new URL(url).openConnection();
            conexao.setConnectTimeout(5000);
            conexao.setReadTimeout(6000);
            conexao.setRequestProperty("User-Agent", "Embarcai/1.0 (projeto academico, Grande Recife)");
            conexao.setRequestProperty("Accept", "application/json");
            if (conexao.getResponseCode() != 200) return null;
            JSONObject json = new JSONObject(ler(conexao.getInputStream()));
            JSONObject address = json.optJSONObject("address");
            if (address == null) return null;
            String rua = primeiro(address, "road", "pedestrian", "residential");
            String bairro = primeiro(address, "suburb", "neighbourhood", "quarter", "city_district");
            if (rua != null && bairro != null) return rua + ", " + bairro;
            if (rua != null) return rua;
            if (bairro != null) return bairro;
            return primeiro(address, "city", "town", "village");
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conexao != null) conexao.disconnect();
        }
    }

    private static String ler(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String primeiro(JSONObject json, String... chaves) {
        for (String chave : chaves) {
            String valor = limpo(json.optString(chave, ""));
            if (valor != null) return valor;
        }
        return null;
    }

    private static boolean preferivel(Location nova, Location atual) {
        if (nova == null) return false;
        if (atual == null) return true;
        if (idade(atual) - idade(nova) > 30_000) return true;
        float precisaoNova = nova.getAccuracy();
        float precisaoAtual = atual.getAccuracy();
        if (precisaoNova <= 0) return false;
        if (precisaoAtual <= 0) return true;
        return precisaoNova < precisaoAtual;
    }

    private static boolean util(Location local, long maxIdade) {
        return local != null && idade(local) <= maxIdade;
    }

    private static boolean precisa(Location local) {
        return local != null && local.getAccuracy() > 0 && local.getAccuracy() <= PRECISAO_BOA;
    }

    private static long idade(Location local) {
        long quando = local.getTime();
        if (quando <= 0) return ANTIGA_MS;
        return Math.max(0, System.currentTimeMillis() - quando);
    }

    private static boolean ligado(LocationManager manager, String provider) {
        try {
            return manager.isProviderEnabled(provider);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String falha(Context context) {
        if (emulador()) return context.getString(R.string.gps_emulador);
        return context.getString(R.string.gps_falhou);
    }

    private static boolean emulador() {
        String fingerprint = Build.FINGERPRINT == null ? "" : Build.FINGERPRINT;
        String hardware = Build.HARDWARE == null ? "" : Build.HARDWARE;
        String model = Build.MODEL == null ? "" : Build.MODEL;
        return fingerprint.contains("generic")
            || fingerprint.contains("emulator")
            || hardware.contains("ranchu")
            || hardware.contains("goldfish")
            || model.contains("Emulator")
            || model.contains("Android SDK");
    }

    private static boolean concedida(Context context, String permissao) {
        return ContextCompat.checkSelfPermission(context, permissao) == PackageManager.PERMISSION_GRANTED;
    }

    private static String limpo(String valor) {
        if (valor == null) return null;
        String texto = valor.trim();
        return texto.isEmpty() ? null : texto;
    }

    private static boolean tem(String valor) {
        return limpo(valor) != null;
    }
}
