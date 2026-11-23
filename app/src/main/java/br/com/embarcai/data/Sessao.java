package br.com.embarcai.data;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;

public final class Sessao {
    private static final String ARQUIVO = "embarcai_sessao";
    private static final String CHAVE = "json";

    private Sessao() {}

    public static void salvar(Context context, Modelos.SessaoAuth auth) {
        try {
            JSONObject json = new JSONObject();
            json.put("token", auth.token);
            json.put("usuario", auth.usuario.json());
            prefs(context).edit().putString(CHAVE, json.toString()).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Modelos.Usuario usuario(Context context) {
        JSONObject json = ler(context);
        if (json == null || !json.has("usuario")) return null;
        try {
            return Modelos.Usuario.de(json.getJSONObject("usuario"));
        } catch (JSONException e) {
            return null;
        }
    }

    public static String token(Context context) {
        JSONObject json = ler(context);
        if (json == null) return "";
        return json.optString("token", "");
    }

    public static boolean logado(Context context) {
        return !token(context).isEmpty();
    }

    public static void limpar(Context context) {
        prefs(context).edit().remove(CHAVE).apply();
    }

    private static JSONObject ler(Context context) {
        String raw = prefs(context).getString(CHAVE, "");
        if (raw == null || raw.isEmpty()) return null;
        try {
            return new JSONObject(raw);
        } catch (JSONException e) {
            return null;
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }
}
