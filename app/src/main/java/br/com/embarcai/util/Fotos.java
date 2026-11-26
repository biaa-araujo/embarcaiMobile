package br.com.embarcai.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;

public final class Fotos {
    private Fotos() {}

    public static byte[] jpeg(Bitmap origem) {
        Bitmap menor = amostra(origem, 1280);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        menor.compress(Bitmap.CompressFormat.JPEG, 72, out);
        if (menor != origem) menor.recycle();
        return out.toByteArray();
    }

    public static Bitmap amostra(Bitmap origem, int maximo) {
        int maior = Math.max(origem.getWidth(), origem.getHeight());
        if (maior <= maximo || maior == 0) return origem;
        float escala = maximo / (float) maior;
        return Bitmap.createScaledBitmap(
            origem,
            Math.max(1, Math.round(origem.getWidth() * escala)),
            Math.max(1, Math.round(origem.getHeight() * escala)),
            true
        );
    }

    public static Bitmap decodificar(byte[] dados) {
        BitmapFactory.Options limites = new BitmapFactory.Options();
        limites.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(dados, 0, dados.length, limites);
        int maior = Math.max(limites.outWidth, limites.outHeight);
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inSampleSize = 1;
        while (maior / opcoes.inSampleSize > 1600) opcoes.inSampleSize *= 2;
        return BitmapFactory.decodeByteArray(dados, 0, dados.length, opcoes);
    }
}
