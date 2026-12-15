package com.example.carnet;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.HashMap;
import java.util.Map;

// QR artistique : points ronds dégradés + logo au centre, lisible par les scanners
public class QrStyle {

    public static Bitmap make(String text, int size, Bitmap logo) throws Exception {
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
        hints.put(EncodeHintType.MARGIN, 1);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        BitMatrix m = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints);

        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(Color.WHITE);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        int modules = m.getWidth();
        float cell = (float) size / modules;
        float r = cell * 0.46f;
        int navy = 0xFF0B3C6C, teal = 0xFF159A8C;
        for (int y = 0; y < modules; y++) {
            for (int x = 0; x < modules; x++) {
                if (!m.get(x, y)) continue;
                float f = (x + y) / (2f * modules);
                p.setColor(lerp(navy, teal, f));
                c.drawCircle(x * cell + cell / 2f, y * cell + cell / 2f, r, p);
            }
        }

        if (logo != null) {
            float center = size / 2f;
            float ringR = size * 0.115f;
            p.setColor(Color.WHITE);
            c.drawCircle(center, center, ringR, p);
            p.setColor(teal);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(size * 0.008f);
            c.drawCircle(center, center, ringR, p);
            p.setStyle(Paint.Style.FILL);
            int ls = (int) (ringR * 1.55f);
            Bitmap scaled = Bitmap.createScaledBitmap(logo, ls, ls, true);
            c.drawBitmap(scaled, center - ls / 2f, center - ls / 2f, p);
        }
        return bmp;
    }

    private static int lerp(int a, int b, float f) {
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f);
        return Color.rgb(r, g, bl);
    }
}
