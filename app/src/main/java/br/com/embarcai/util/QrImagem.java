package br.com.embarcai.util;

import android.graphics.Bitmap;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

public final class QrImagem {
    private QrImagem() {}

    public static Bitmap criar(String conteudo, int tamanho) throws WriterException {
        BitMatrix matrix = new QRCodeWriter().encode(conteudo, BarcodeFormat.QR_CODE, tamanho, tamanho);
        Bitmap bitmap = Bitmap.createBitmap(tamanho, tamanho, Bitmap.Config.ARGB_8888);
        for (int x = 0; x < tamanho; x++) {
            for (int y = 0; y < tamanho; y++) {
                bitmap.setPixel(x, y, matrix.get(x, y) ? 0xFF1B2430 : 0xFFFFFFFF);
            }
        }
        return bitmap;
    }
}
