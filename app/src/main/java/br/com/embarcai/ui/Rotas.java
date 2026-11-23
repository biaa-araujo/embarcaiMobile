package br.com.embarcai.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

public final class Rotas {
    private Rotas() {}

    public static void abrir(Context context, String rota) {
        Intent intent = intent(context, rota);
        if (!(context instanceof Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    public static void login(Context context, String destino) {
        abrir(context, "/login?next=" + Uri.encode(destino));
    }

    public static void voltarParaLinha(Activity activity, String codigo) {
        Intent intent = new Intent(activity, LinhaActivity.class);
        intent.putExtra("codigo", codigo);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
    }

    public static Intent intent(Context context, String rota) {
        String caminho = rota == null || rota.trim().isEmpty() ? "/" : rota;
        if (!caminho.startsWith("/")) caminho = "/" + caminho;
        Uri uri = Uri.parse("app://embarcai" + caminho);
        String path = uri.getPath() == null ? "/" : uri.getPath();
        if ("/".equals(path)) {
            Intent intent = new Intent(context, HomeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            return intent;
        }
        if ("/login".equals(path)) return comExtra(new Intent(context, LoginActivity.class), "next", uri);
        if ("/cadastro".equals(path)) return comExtra(new Intent(context, CadastroActivity.class), "next", uri);
        if ("/sobre".equals(path)) return new Intent(context, SobreActivity.class);
        if ("/privacidade".equals(path)) return new Intent(context, PrivacidadeActivity.class);
        if ("/conta".equals(path)) return new Intent(context, ContaActivity.class);
        if ("/admin".equals(path)) return new Intent(context, AdminActivity.class);
        if ("/assistente".equals(path)) return comExtra(new Intent(context, AssistenteActivity.class), "linha", uri);
        if ("/solicitar-linha".equals(path)) return comExtra(new Intent(context, SolicitarLinhaActivity.class), "codigo", uri);
        if (path.startsWith("/linha/")) {
            String[] partes = path.split("/");
            String codigo = partes.length > 2 ? Uri.decode(partes[2]) : "";
            String acao = partes.length > 3 ? partes[3] : "";
            Intent intent;
            if ("relatar".equals(acao)) intent = new Intent(context, RelatarActivity.class);
            else if ("sucesso".equals(acao)) intent = new Intent(context, SucessoActivity.class);
            else if ("qr".equals(acao)) intent = new Intent(context, QrActivity.class);
            else intent = new Intent(context, LinhaActivity.class);
            intent.putExtra("codigo", codigo);
            return intent;
        }
        Intent inicio = new Intent(context, HomeActivity.class);
        inicio.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return inicio;
    }

    private static Intent comExtra(Intent intent, String nome, Uri uri) {
        String valor = uri.getQueryParameter(nome);
        if (valor != null) intent.putExtra(nome, valor);
        return intent;
    }
}
