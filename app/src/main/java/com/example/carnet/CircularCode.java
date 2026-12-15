package com.example.carnet;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import com.google.zxing.common.reedsolomon.GenericGF;
import com.google.zxing.common.reedsolomon.ReedSolomonDecoder;
import com.google.zxing.common.reedsolomon.ReedSolomonEncoder;
import com.google.zxing.common.reedsolomon.ReedSolomonException;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

// Code circulaire propre à l'application : anneaux concentriques de cellules,
// anneau de synchronisation, correction d'erreurs Reed-Solomon, CRC16.
public class CircularCode {

    private static final int PARITY = 24;
    private static final double R0_FRAC = 0.36;
    private static final double RMAX_FRAC = 0.96;
    private static final double LOGO_FRAC = 0.30;

    private static int ringCount(double R) {
        double spacing = R * 0.060;
        int n = 0;
        for (double r = R * R0_FRAC; r <= R * RMAX_FRAC; r += spacing) n++;
        return n;
    }

    private static double ringRadius(double R, int ring) {
        return R * R0_FRAC + ring * R * 0.060;
    }

    private static int cellsInRing(double R, int ring) {
        double r = ringRadius(R, ring);
        return (int) Math.floor(2 * Math.PI * r / (R * 0.035));
    }

    private static int dataCapacityBits(double R) {
        int bits = 0;
        for (int ring = 1; ring < ringCount(R); ring++) bits += cellsInRing(R, ring);
        return bits;
    }

    private static int crc16(byte[] data, int off, int len) {
        int crc = 0xFFFF;
        for (int i = off; i < off + len; i++) {
            crc ^= (data[i] & 0xFF) << 8;
            for (int b = 0; b < 8; b++) crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
            crc &= 0xFFFF;
        }
        return crc;
    }

    private static byte[] buildStream(String payload) {
        byte[] p = payload.getBytes(StandardCharsets.UTF_8);
        if (p.length > 120) p = Arrays.copyOf(p, 120);
        int total = 1 + p.length + 2 + PARITY;
        int[] data = new int[total];
        data[0] = p.length;
        for (int i = 0; i < p.length; i++) data[1 + i] = p[i] & 0xFF;
        int crc = crc16(p, 0, p.length);
        data[1 + p.length] = (crc >> 8) & 0xFF;
        data[2 + p.length] = crc & 0xFF;
        new ReedSolomonEncoder(GenericGF.QR_CODE_FIELD_256).encode(data, PARITY);
        byte[] out = new byte[total];
        for (int i = 0; i < total; i++) out[i] = (byte) data[i];
        return out;
    }

    public static Bitmap make(String payload, int size, Bitmap logo) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFFFFFFFF);
        float cx = size / 2f, cy = size / 2f, R = size * 0.48f;
        Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
        disc.setColor(0xFF0B3C6C);
        c.drawCircle(cx, cy, R, disc);
        Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        arc.setColor(0xFFFFFFFF);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth((float) (R * 0.060 * 0.62));
        arc.setStrokeCap(Paint.Cap.BUTT);

        byte[] stream = buildStream(payload);
        int rings = ringCount(R);
        int bitPos = 0;
        int totalBits = stream.length * 8;
        for (int ring = 0; ring < rings; ring++) {
            double r = ringRadius(R, ring);
            int n = cellsInRing(R, ring);
            double cellDeg = 360.0 / n;
            RectF oval = new RectF((float) (cx - r), (float) (cy - r), (float) (cx + r), (float) (cy + r));
            for (int i = 0; i < n; i++) {
                boolean bit;
                if (ring == 0) {
                    bit = i >= 3 && (i % 2 == 1);
                } else {
                    if (bitPos >= totalBits) bit = false;
                    else bit = ((stream[bitPos / 8] >> (7 - (bitPos % 8))) & 1) == 1;
                    bitPos++;
                }
                if (bit) {
                    float start = (float) (-90 + i * cellDeg + cellDeg * 0.14);
                    float sweep = (float) (cellDeg * 0.72);
                    c.drawArc(oval, start, sweep, false, arc);
                }
            }
        }
        float lr = (float) (R * LOGO_FRAC);
        Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
        white.setColor(0xFFFFFFFF);
        c.drawCircle(cx, cy, lr, white);
        Paint ringP = new Paint(Paint.ANTI_ALIAS_FLAG);
        ringP.setColor(0xFF159A8C);
        ringP.setStyle(Paint.Style.STROKE);
        ringP.setStrokeWidth(R * 0.02f);
        c.drawCircle(cx, cy, lr, ringP);
        if (logo != null) {
            float s = lr * 1.5f;
            RectF dst = new RectF(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2);
            c.drawBitmap(logo, null, dst, new Paint(Paint.FILTER_BITMAP_FLAG));
        }
        return bmp;
    }

    private static int otsu(byte[] lum) {
        int[] hist = new int[256];
        for (byte b : lum) hist[b & 0xFF]++;
        int total = lum.length;
        long sum = 0;
        for (int i = 0; i < 256; i++) sum += (long) i * hist[i];
        long sumB = 0;
        int wB = 0, best = 127;
        double maxVar = -1;
        for (int i = 0; i < 256; i++) {
            wB += hist[i];
            if (wB == 0) continue;
            int wF = total - wB;
            if (wF == 0) break;
            sumB += (long) i * hist[i];
            double mB = (double) sumB / wB;
            double mF = (double) (sum - sumB) / wF;
            double var = (double) wB * wF * (mB - mF) * (mB - mF);
            if (var > maxVar) { maxVar = var; best = i; }
        }
        return best;
    }

    // Échantillon bilinéaire avec petite moyenne locale proportionnelle à R.
    private static double sampleAt(byte[] lum, int w, int h, double x, double y, double rad) {
        double sum = 0;
        int cnt = 0;
        double[][] offs = {{0, 0}, {rad, 0}, {-rad, 0}, {0, rad}, {0, -rad}, {rad * 0.7, rad * 0.7}, {-rad * 0.7, rad * 0.7}, {rad * 0.7, -rad * 0.7}, {-rad * 0.7, -rad * 0.7}};
        for (double[] o : offs) {
            double px = x + o[0], py = y + o[1];
            int x0 = (int) Math.floor(px), y0 = (int) Math.floor(py);
            double fx = px - x0, fy = py - y0;
            if (x0 < 0 || y0 < 0 || x0 + 1 >= w || y0 + 1 >= h) continue;
            double v00 = lum[y0 * w + x0] & 0xFF, v10 = lum[y0 * w + x0 + 1] & 0xFF;
            double v01 = lum[(y0 + 1) * w + x0] & 0xFF, v11 = lum[(y0 + 1) * w + x0 + 1] & 0xFF;
            sum += v00 * (1 - fx) * (1 - fy) + v10 * fx * (1 - fy) + v01 * (1 - fx) * fy + v11 * fx * fy;
            cnt++;
        }
        return cnt == 0 ? 255 : sum / cnt;
    }

    private static int ringsNorm() {
        int n = 0;
        for (double r = R0_FRAC; r <= RMAX_FRAC + 1e-9; r += 0.060) n++;
        return n;
    }

    private static int cellsNorm(int ring) {
        double r = R0_FRAC + ring * 0.060;
        return (int) Math.floor(2 * Math.PI * r / 0.035);
    }

    private static double pct(double[] vals, double q) {
        double[] c = vals.clone();
        Arrays.sort(c);
        int i = (int) Math.round(q * (c.length - 1));
        return c[Math.max(0, Math.min(c.length - 1, i))];
    }

    // Essaie de décoder pour une géométrie (centre, rayons elliptiques) donnée.
    private static String tryDecode(byte[] lum, int w, int h, double cx, double cy,
                                    double m11, double m12, double m22, boolean adaptive, int thrG) {
        return tryDecodeP(lum, w, h, cx, cy, m11, m12, m22, 0, 0, adaptive, thrG);
    }

    private static String tryDecodeP(byte[] lum, int w, int h, double cx, double cy,
                                     double m11, double m12, double m22, double px, double py,
                                     boolean adaptive, int thrG) {
        double R = (Math.sqrt(m11 * m11 + m12 * m12) + Math.sqrt(m12 * m12 + m22 * m22)) / 2.0;
        double rad = Math.max(1.2, R * 0.009);
        int rings = ringsNorm();
        int n0 = cellsNorm(0);
        double r0 = R0_FRAC;
        double cellA0 = 2 * Math.PI / n0;

        // Seuil de l'anneau de synchronisation.
        double thrSync = thrG;
        if (adaptive) {
            double[] fine = new double[360];
            for (int i = 0; i < 360; i++) {
                double a = i * 2 * Math.PI / 360;
                double u = Math.cos(a) * r0, v = Math.sin(a) * r0;
                double den = 1 + px * u + py * v;
                fine[i] = sampleAt(lum, w, h, (m11 * u + m12 * v + cx) / den, (m12 * u + m22 * v + cy) / den, rad);
            }
            thrSync = (pct(fine, 0.15) + pct(fine, 0.85)) / 2.0;
        }

        double[] sa = syncScore(lum, w, h, cx, cy, m11, m12, m22, px, py, rad, thrSync);
        int bestScore = (int) sa[0];
        double bestAngle = sa[1];
        if (bestScore < n0 * 0.55) return null;

        // Affinage fin de l'angle par le score de synchronisation, puis décodage.
        double refined = bestAngle;
        int refinedScore = bestScore;
        for (int k = -12; k <= 12; k++) {
            if (k == 0) continue;
            double a = bestAngle + k * (cellA0 / 24);
            int sc = syncScoreAt(lum, w, h, cx, cy, m11, m12, m22, px, py, rad, thrSync, a);
            if (sc > refinedScore) { refinedScore = sc; refined = a; }
        }
        double[] rads = {Math.max(1.2, R * 0.009), Math.max(0.8, R * 0.0045), Math.max(0.4, R * 0.0025)};
        int[] kOrder = {0, 1, -1, 2, -2, 3, -3, 4, -4, 6, -6, 24, -24, 48, -48, 25, -25, 23, -23, 49, -49, 47, -47};
        allowFlip = false;
        for (double radTry : rads) {
            for (int k : kOrder) {
                double angle0 = refined + k * (cellA0 / 24);
                String out = decodeWithAngle(lum, w, h, cx, cy, m11, m12, m22, px, py, radTry, rings, angle0, adaptive, thrG);
                if (out != null) return out;
            }
        }
        return null;
    }

    // Score de synchronisation et meilleur angle pour une géométrie donnée.
    private static double[] syncScore(byte[] lum, int w, int h, double cx, double cy,
                                      double m11, double m12, double m22, double px, double py,
                                      double rad, double thrSync) {
        int n0 = cellsNorm(0);
        // Seuil adaptatif propre à cette géométrie (reflets, éclairage inégal).
        {
            double[] fine = new double[360];
            for (int i = 0; i < 360; i++) {
                double a = i * 2 * Math.PI / 360;
                double u = Math.cos(a) * R0_FRAC, v = Math.sin(a) * R0_FRAC;
                double den = 1 + px * u + py * v;
                fine[i] = sampleAt(lum, w, h, (m11 * u + m12 * v + cx) / den, (m12 * u + m22 * v + cy) / den, rad);
            }
            thrSync = (pct(fine, 0.15) + pct(fine, 0.85)) / 2.0;
        }
        double r0 = R0_FRAC;
        double cellA0 = 2 * Math.PI / n0;
        int steps = n0 * 2;
        double bestAngle = 0;
        int bestScore = -1;
        for (int k = 0; k < steps; k++) {
            double off = k * 2 * Math.PI / steps;
            int score = 0;
            for (int i = 0; i < n0; i++) {
                double a = off + (i + 0.5) * cellA0;
                double u = Math.cos(a) * r0, vv = Math.sin(a) * r0;
                double den = 1 + px * u + py * vv;
                double v = sampleAt(lum, w, h, (m11 * u + m12 * vv + cx) / den, (m12 * u + m22 * vv + cy) / den, rad);
                boolean bit = v > thrSync;
                boolean expected = i >= 3 && (i % 2 == 1);
                if (bit == expected) score++;
            }
            if (score > bestScore) { bestScore = score; bestAngle = off; }
        }
        double soft = 0;
        for (int i = 0; i < n0; i++) {
            double a = bestAngle + (i + 0.5) * cellA0;
            double u = Math.cos(a) * r0, vv = Math.sin(a) * r0;
            double den = 1 + px * u + py * vv;
            double v = sampleAt(lum, w, h, (m11 * u + m12 * vv + cx) / den, (m12 * u + m22 * vv + cy) / den, rad);
            boolean expected = i >= 3 && (i % 2 == 1);
            soft += expected ? (v - thrSync) : (thrSync - v);
        }
        return new double[]{bestScore, bestAngle, soft / n0};
    }

    // Score de synchronisation pour un angle précis.
    private static int syncScoreAt(byte[] lum, int w, int h, double cx, double cy,
                                   double m11, double m12, double m22, double px, double py,
                                   double rad, double thrSync, double off) {
        int n0 = cellsNorm(0);
        double cellA0 = 2 * Math.PI / n0;
        int score = 0;
        for (int i = 0; i < n0; i++) {
            double a = off + (i + 0.5) * cellA0;
            double u = Math.cos(a) * R0_FRAC, vv = Math.sin(a) * R0_FRAC;
            double den = 1 + px * u + py * vv;
            double v = sampleAt(lum, w, h, (m11 * u + m12 * vv + cx) / den, (m12 * u + m22 * vv + cy) / den, rad);
            boolean bit = v > thrSync;
            boolean expected = i >= 3 && (i % 2 == 1);
            if (bit == expected) score++;
        }
        return score;
    }

    // Seuil d'Otsu sur les valeurs échantillonnées d'un anneau.
    private static double otsuVals(double[] vals) {
        int[] hist = new int[256];
        for (double v : vals) hist[Math.max(0, Math.min(255, (int) Math.round(v)))]++;
        int total = vals.length;
        double sum = 0;
        for (int i = 0; i < 256; i++) sum += (double) i * hist[i];
        double sumB = 0;
        int wB = 0;
        double max = -1;
        int thr = 128;
        for (int i = 0; i < 256; i++) {
            wB += hist[i];
            if (wB == 0) continue;
            int wF = total - wB;
            if (wF == 0) break;
            sumB += (double) i * hist[i];
            double mB = sumB / wB;
            double mF = (sum - sumB) / wF;
            double between = (double) wB * wF * (mB - mF) * (mB - mF);
            if (between > max) { max = between; thr = i; }
        }
        return thr;
    }

    // Ajuste une conique ax²+bxy+cy²+dx+ey+f=0 (moindres carrés algébriques normalisés).
    private static double[] fitConic(java.util.ArrayList<double[]> pts) {
        int n = pts.size();
        double mx = 0, my = 0;
        for (double[] p : pts) { mx += p[0]; my += p[1]; }
        mx /= n; my /= n;
        double sc = 0;
        for (double[] p : pts) sc += Math.hypot(p[0] - mx, p[1] - my);
        sc = Math.sqrt(2) * n / Math.max(1e-9, sc);
        // Matrice de dispersion S = D^T D (6x6)
        double[][] S = new double[6][6];
        for (double[] p : pts) {
            double x = (p[0] - mx) * sc, y = (p[1] - my) * sc;
            double[] d = {x * x, x * y, y * y, x, y, 1};
            for (int i = 0; i < 6; i++) for (int j = 0; j < 6; j++) S[i][j] += d[i] * d[j];
        }
        double[] ev = smallestEigenvector(S);
        if (ev == null) return null;
        double a = ev[0], b = ev[1], c = ev[2], dd = ev[3], e = ev[4], f = ev[5];
        if (4 * a * c - b * b <= 0) return null;
        // Dénormalisation : x = X/sc + mx
        double A = a * sc * sc, B = b * sc * sc, C = c * sc * sc;
        double D = dd * sc - 2 * a * sc * sc * mx - b * sc * sc * my;
        double E = e * sc - b * sc * sc * mx - 2 * c * sc * sc * my;
        double F = f - dd * sc * mx - e * sc * my + a * sc * sc * mx * mx + b * sc * sc * mx * my + c * sc * sc * my * my;
        return new double[]{A, B, C, D, E, F};
    }

    // Plus petit vecteur propre d'une matrice symétrique 6x6 (Jacobi).
    private static double[] smallestEigenvector(double[][] S) {
        int n = 6;
        double[][] A = new double[n][n];
        double[][] V = new double[n][n];
        for (int i = 0; i < n; i++) { System.arraycopy(S[i], 0, A[i], 0, n); V[i][i] = 1; }
        for (int sweep = 0; sweep < 100; sweep++) {
            double off = 0;
            for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) off += A[i][j] * A[i][j];
            if (off < 1e-24) break;
            for (int p = 0; p < n; p++) for (int q = p + 1; q < n; q++) {
                if (Math.abs(A[p][q]) < 1e-18) continue;
                double tau = (A[q][q] - A[p][p]) / (2 * A[p][q]);
                double t = Math.signum(tau) / (Math.abs(tau) + Math.sqrt(1 + tau * tau));
                double cs = 1.0 / Math.sqrt(1 + t * t);
                double sn = t * cs;
                for (int k = 0; k < n; k++) {
                    double akp = A[k][p], akq = A[k][q];
                    A[k][p] = cs * akp - sn * akq;
                    A[k][q] = sn * akp + cs * akq;
                }
                for (int k = 0; k < n; k++) {
                    double apk = A[p][k], aqk = A[q][k];
                    A[p][k] = cs * apk - sn * aqk;
                    A[q][k] = sn * apk + cs * aqk;
                }
                for (int k = 0; k < n; k++) {
                    double vkp = V[k][p], vkq = V[k][q];
                    V[k][p] = cs * vkp - sn * vkq;
                    V[k][q] = sn * vkp + cs * vkq;
                }
            }
        }
        int best = -1;
        double bestVal = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double[] v = new double[n];
            for (int k = 0; k < n; k++) v[k] = V[k][i];
            if (4 * v[0] * v[2] - v[1] * v[1] <= 0) continue;
            if (Math.abs(A[i][i]) < bestVal) { bestVal = Math.abs(A[i][i]); best = i; }
        }
        if (best < 0) return null;
        double[] v = new double[n];
        for (int k = 0; k < n; k++) v[k] = V[k][best];
        return v;
    }

    // Homographie H telle que H^T C H = diag(1,1,-1) (cercle unité -> conique).
    private static double[] homographyFromConic(double[] conic) {
        double sgn = conic[0] < 0 ? -1 : 1;
        double a = sgn * conic[0], b = sgn * conic[1] / 2, c = sgn * conic[2], d = sgn * conic[3] / 2, e = sgn * conic[4] / 2, f = sgn * conic[5];
        double det = a * c - b * b;
        if (det <= 0) return null;
        // Centre mu = -C2^-1 [d,e]
        double mux = -(c * d - b * e) / det;
        double muy = -(-b * d + a * e) / det;
        double k = f + d * mux + e * muy; // valeur de la forme au centre (négative pour une ellipse réelle)
        if (k >= 0) return null;
        // C2 = L L^T (Cholesky), A = sqrt(-k) * L^-T  =>  A^T C2 A = -k I
        double l11 = Math.sqrt(a);
        double l21 = b / l11;
        double l22 = Math.sqrt(Math.max(1e-18, c - l21 * l21));
        double s = Math.sqrt(-k);
        // L^-1 = [[1/l11, 0], [-l21/(l11*l22), 1/l22]] ; A = s * L^-T
        double a11 = s / l11, a12 = s * (-l21) / (l11 * l22);
        double a21 = 0, a22 = s / l22;
        // H = [[A, mu],[0,0,1]]
        return new double[]{a11, a12, mux, a21, a22, muy, 0, 0, 1};
    }

    // H * R(phi) (rotation dans le plan du code).
    private static double[] rotateH(double[] H, double phi) {
        double cs = Math.cos(phi), sn = Math.sin(phi);
        return new double[]{
            H[0] * cs + H[1] * sn, -H[0] * sn + H[1] * cs, H[2],
            H[3] * cs + H[4] * sn, -H[3] * sn + H[4] * cs, H[5],
            H[6] * cs + H[7] * sn, -H[6] * sn + H[7] * cs, H[8]};
    }

    // H * B(bx,by) : boost de Lorentz (perspective) préservant le cercle unité.
    private static double[] composeBoost(double[] H, double bx, double by) {
        double b2 = bx * bx + by * by;
        if (b2 < 1e-12) return H.clone();
        double gamma = 1.0 / Math.sqrt(1 - b2);
        double t = (gamma - 1) / b2;
        double[][] B = {
            {1 + t * bx * bx, t * bx * by, gamma * bx},
            {t * bx * by, 1 + t * by * by, gamma * by},
            {gamma * bx, gamma * by, gamma}};
        double[] out = new double[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            out[i * 3 + j] = H[i * 3] * B[0][j] + H[i * 3 + 1] * B[1][j] + H[i * 3 + 2] * B[2][j];
        }
        return out;
    }

    // Score de synchronisation pour une homographie complète H (9 valeurs).
    private static double[] syncScoreH(byte[] lum, int w, int h, double[] H, double rad) {
        int n0 = cellsNorm(0);
        double cellA0 = 2 * Math.PI / n0;
        double[] fine = new double[360];
        for (int i = 0; i < 360; i++) {
            double a = i * 2 * Math.PI / 360;
            double u = Math.cos(a) * R0_FRAC, v = Math.sin(a) * R0_FRAC;
            double den = H[6] * u + H[7] * v + H[8];
            fine[i] = sampleAt(lum, w, h, (H[0] * u + H[1] * v + H[2]) / den, (H[3] * u + H[4] * v + H[5]) / den, rad);
        }
        double thrSync = (pct(fine, 0.15) + pct(fine, 0.85)) / 2.0;
        // Corrélation douce continue sur l'angle (lève l'ambiguïté ±1 cellule).
        int nFine = 360;
        double[] fineVals = new double[nFine];
        for (int i = 0; i < nFine; i++) {
            double a = i * 2 * Math.PI / nFine;
            double u = Math.cos(a) * R0_FRAC, v = Math.sin(a) * R0_FRAC;
            double den = H[6] * u + H[7] * v + H[8];
            fineVals[i] = sampleAt(lum, w, h, (H[0] * u + H[1] * v + H[2]) / den, (H[3] * u + H[4] * v + H[5]) / den, rad);
        }
        double bestSoft = -1e18;
        double bestAngle = 0;
        for (int k = 0; k < nFine; k++) {
            double soft = 0;
            for (int i = 0; i < n0; i++) {
                int idx = (int) Math.round((k + (i + 0.5) * nFine / n0)) % nFine;
                boolean expected = i >= 3 && (i % 2 == 1);
                soft += expected ? (fineVals[idx] - thrSync) : (thrSync - fineVals[idx]);
            }
            if (soft > bestSoft) { bestSoft = soft; bestAngle = k * 2 * Math.PI / nFine; }
        }
        int bestScore = 0;
        for (int i = 0; i < n0; i++) {
            int idx = (int) Math.round((bestAngle / (2 * Math.PI) * nFine + (i + 0.5) * nFine / n0)) % nFine;
            boolean bit = fineVals[idx] > thrSync;
            boolean expected = i >= 3 && (i % 2 == 1);
            if (bit == expected) bestScore++;
        }
        return new double[]{bestScore, bestAngle, bestSoft / n0};
    }

    // Décodage pour une homographie complète H.
    // L'anneau de synchronisation est presque symétrique par réflexion : une H
    // réfléchie peut scorer aussi bien. En cas d'échec, on réessaie avec H réfléchie.
    private static String tryDecodeH(byte[] lum, int w, int h, double[] H, int thrG) {
        double[] Hn = H;
        if (Math.abs(H[8]) > 1e-9 && H[8] < 0) {
            Hn = H.clone();
            for (int i = 0; i < 9; i++) Hn[i] = -Hn[i];
        }
        String out = tryDecodeHInner(lum, w, h, Hn, thrG);
        if (out != null) return out;
        double[] Hf = mul3(Hn, new double[]{1, 0, 0, 0, -1, 0, 0, 0, 1});
        return tryDecodeHInner(lum, w, h, Hf, thrG);
    }

    private static String tryDecodeHInner(byte[] lum, int w, int h, double[] H, int thrG) {
        double R = (Math.hypot(H[0], H[3]) + Math.hypot(H[1], H[4])) / 2 / Math.max(1e-9, H[8]);
        double rad = Math.max(0.8, R * 0.005);
        double[] sa = syncScoreH(lum, w, h, H, rad);
        int n0 = cellsNorm(0);
        if (sa[0] < n0 * 0.55) return null;
        double cellA0 = 2 * Math.PI / n0;
        // Affinage fin par score doux sur rotation du code.
        double bestSoft = sa[2];
        double[] bestH = H;
        for (int k = -12; k <= 12; k++) {
            if (k == 0) continue;
            double[] Hk = rotateH(H, k * cellA0 / 24);
            double[] sk = syncScoreH(lum, w, h, Hk, rad);
            if (sk[2] > bestSoft) { bestSoft = sk[2]; bestH = Hk; }
        }
        double[] saB = syncScoreH(lum, w, h, bestH, rad);
        double[] rads = {Math.max(1.2, R * 0.009), Math.max(0.8, R * 0.0045), Math.max(0.4, R * 0.0025)};
        int[] kOrder = {0, 1, -1, 2, -2, 3, -3, 4, -4, 6, -6, 24, -24, 48, -48, 25, -25, 23, -23, 49, -49, 47, -47};
        allowFlip = false;
        for (double radTry : rads) {
            for (int k : kOrder) {
                String out = decodeWithH(lum, w, h, bestH, radTry, saB[1] + k * (cellA0 / 24), thrG);
                if (out != null) { allowFlip = true; return out; }
            }
        }
        allowFlip = true;
        for (double radTry : rads) {
            String out = decodeWithH(lum, w, h, bestH, radTry, saB[1], thrG);
            if (out != null) return out;
        }
        return decodeWithH(lum, w, h, H, rad, sa[1], thrG);
    }

    private static String decodeWithH(byte[] lum, int w, int h, double[] H, double rad, double angle0, int thrG) {
        int rings = ringsNorm();
        int totalBits = 0;
        for (int ring = 1; ring < rings; ring++) totalBits += cellsNorm(ring);
        byte[] stream = new byte[(totalBits + 7) / 8];
        double[] conf = new double[totalBits];
        int bp = 0;
        for (int ring = 1; ring < rings; ring++) {
            double rn = R0_FRAC + ring * 0.060;
            int n = cellsNorm(ring);
            double[] vals = new double[n];
            double cellA = 2 * Math.PI / n;
            for (int i = 0; i < n; i++) {
                double sum = 0;
                for (double da : new double[]{-0.22, 0, 0.22}) {
                    for (double dr : new double[]{-0.012, 0, 0.012}) {
                        double a = angle0 + (i + 0.5 + da) * cellA;
                        double u = Math.cos(a) * (rn + dr), v = Math.sin(a) * (rn + dr);
                        double den = H[6] * u + H[7] * v + H[8];
                        sum += sampleAt(lum, w, h, (H[0] * u + H[1] * v + H[2]) / den, (H[3] * u + H[4] * v + H[5]) / den, rad);
                    }
                }
                vals[i] = sum / 9.0;
            }
            double thr = otsuVals(vals);
            for (int i = 0; i < n; i++) {
                conf[bp] = Math.abs(vals[i] - thr);
                if (vals[i] > thr) stream[bp / 8] |= (byte) (1 << (7 - (bp % 8)));
                bp++;
            }
        }
        return rsDecodeFlip(stream, conf);
    }

    // H finale = Translation * Échelle * H * Boost * Rotation, paramètres {bx,by,phi,échelle,dx,dy}.
    private static double[] buildH(double[] H, double[] prm) {
        double[] g = rotateH(composeBoost(H, prm[0], prm[1]), prm[2]);
        double sc = prm[3];
        return new double[]{
            g[0] * sc, g[1] * sc, g[2] * sc + prm[4] * g[8],
            g[3] * sc, g[4] * sc, g[5] * sc + prm[5] * g[8],
            g[6], g[7], g[8]};
    }

    // Décodage RS avec bascule des bits les moins confiants si nécessaire.
    private static String rsDecodeFlip(byte[] stream, double[] conf) {
        int len = stream[0] & 0xFF;
        if (len == 0 || len > 120) return null;
        int total = 1 + len + 2 + PARITY;
        if (total > stream.length) return null;
        String out = rsTry(stream, total, len);
        if (out != null) return out;
        if (!allowFlip) return null;
        // Bits les moins confiants dans la zone utile.
        int usefulBits = total * 8;
        Integer[] idx = new Integer[usefulBits];
        for (int i = 0; i < usefulBits; i++) idx[i] = i;
        java.util.Arrays.sort(idx, (a, b) -> Double.compare(conf[a], conf[b]));
        int nFlip = 12;
        int[] flipIdx = new int[nFlip];
        for (int i = 0; i < nFlip; i++) flipIdx[i] = idx[i];
        byte[] work = stream.clone();
        for (int mask = 1; mask < (1 << nFlip); mask++) {
            for (int j = 0; j < nFlip; j++) {
                if ((mask & (1 << j)) != 0) {
                    int bp = flipIdx[j];
                    work[bp / 8] ^= (byte) (1 << (7 - (bp % 8)));
                }
            }
            out = rsTry(work, total, len);
            if (out != null) return out;
            for (int j = 0; j < nFlip; j++) {
                if ((mask & (1 << j)) != 0) {
                    int bp = flipIdx[j];
                    work[bp / 8] ^= (byte) (1 << (7 - (bp % 8)));
                }
            }
        }
        return null;
    }

    private static String rsTry(byte[] stream, int total, int len) {
        int[] data = new int[total];
        for (int i = 0; i < total; i++) data[i] = stream[i] & 0xFF;
        try {
            new ReedSolomonDecoder(GenericGF.QR_CODE_FIELD_256).decode(data, PARITY);
        } catch (ReedSolomonException e) {
            return null;
        }
        byte[] pp = new byte[len];
        for (int i = 0; i < len; i++) pp[i] = (byte) data[1 + i];
        int crc = (data[1 + len] << 8) | data[2 + len];
        if (crc != crc16(pp, 0, len)) return null;
        return new String(pp, StandardCharsets.UTF_8);
    }

    // Score géométrique global : contraste de tous les anneaux + marge de synchronisation.
    private static double geometryScoreH(byte[] lum, int w, int h, double[] H, double rad) {
        double[] sa = syncScoreH(lum, w, h, H, rad);
        double score = sa[2] * 2.0;
        int rings = ringsNorm();
        for (int ring = 1; ring < rings; ring++) {
            double rn = R0_FRAC + ring * 0.060;
            int n = cellsNorm(ring);
            double[] vals = new double[n];
            for (int i = 0; i < n; i++) {
                double a = sa[1] + (i + 0.5) * 2 * Math.PI / n;
                double u = Math.cos(a) * rn, v = Math.sin(a) * rn;
                double den = H[6] * u + H[7] * v + H[8];
                vals[i] = sampleAt(lum, w, h, (H[0] * u + H[1] * v + H[2]) / den, (H[3] * u + H[4] * v + H[5]) / den, rad);
            }
            score += (pct(vals, 0.85) - pct(vals, 0.15)) / 10.0;
        }
        return score;
    }

    // Score d'ancrage du bord : l'anneau extérieur (r=0.99) doit être sombre, l'extérieur (r=1.06) clair.
    private static double rimScoreH(byte[] lum, int w, int h, double[] H, double rad, int thrG) {
        double score = 0;
        int n = 72;
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n;
            double ca = Math.cos(a), sa = Math.sin(a);
            double u1 = ca * 0.99, v1 = sa * 0.99;
            double d1 = H[6] * u1 + H[7] * v1 + H[8];
            double in = sampleAt(lum, w, h, (H[0] * u1 + H[1] * v1 + H[2]) / d1, (H[3] * u1 + H[4] * v1 + H[5]) / d1, rad);
            double u2 = ca * 1.06, v2 = sa * 1.06;
            double d2 = H[6] * u2 + H[7] * v2 + H[8];
            double out = sampleAt(lum, w, h, (H[0] * u2 + H[1] * v2 + H[2]) / d2, (H[3] * u2 + H[4] * v2 + H[5]) / d2, rad);
            score += Math.max(-30, Math.min(30, thrG - in)) + Math.max(-30, Math.min(30, out - thrG));
        }
        return score / n;
    }

    // Nelder-Mead (maximisation) sur un vecteur de paramètres.
    private static double[] nelderMead(java.util.function.Function<double[], Double> f, double[] x0, double[] step, long deadline) {
        int n = x0.length;
        double[][] simplex = new double[n + 1][];
        double[] vals = new double[n + 1];
        simplex[0] = x0.clone();
        vals[0] = f.apply(simplex[0]);
        for (int i = 0; i < n; i++) {
            simplex[i + 1] = x0.clone();
            simplex[i + 1][i] += step[i];
            vals[i + 1] = f.apply(simplex[i + 1]);
        }
        for (int iter = 0; iter < 500; iter++) {
            if (System.currentTimeMillis() > deadline) break;
            // Tri décroissant
            Integer[] order = new Integer[n + 1];
            for (int i = 0; i <= n; i++) order[i] = i;
            final double[] valsF = vals;
            java.util.Arrays.sort(order, (a, b) -> Double.compare(valsF[b], valsF[a]));
            double[][] ns = new double[n + 1][];
            double[] nv = new double[n + 1];
            for (int i = 0; i <= n; i++) { ns[i] = simplex[order[i]]; nv[i] = vals[order[i]]; }
            simplex = ns; vals = nv;
            double spread = 0;
            for (int i = 0; i < n; i++) spread = Math.max(spread, Math.abs(simplex[0][i] - simplex[n][i]));
            if (spread < 1e-4) break;
            double[] centroid = new double[n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) centroid[j] += simplex[i][j] / n;
            double[] xr = new double[n];
            for (int j = 0; j < n; j++) xr[j] = centroid[j] + (centroid[j] - simplex[n][j]);
            double fr = f.apply(xr);
            if (fr > vals[0]) {
                double[] xe = new double[n];
                for (int j = 0; j < n; j++) xe[j] = centroid[j] + 2 * (centroid[j] - simplex[n][j]);
                double fe = f.apply(xe);
                if (fe > fr) { simplex[n] = xe; vals[n] = fe; } else { simplex[n] = xr; vals[n] = fr; }
            } else if (fr > vals[n - 1]) {
                simplex[n] = xr; vals[n] = fr;
            } else {
                double[] xc = new double[n];
                for (int j = 0; j < n; j++) xc[j] = centroid[j] + 0.5 * (simplex[n][j] - centroid[j]);
                double fc = f.apply(xc);
                if (fc > vals[n]) { simplex[n] = xc; vals[n] = fc; }
                else {
                    for (int i = 1; i <= n; i++) {
                        for (int j = 0; j < n; j++) simplex[i][j] = simplex[0][j] + 0.5 * (simplex[i][j] - simplex[0][j]);
                        vals[i] = f.apply(simplex[i]);
                    }
                }
            }
        }
        int best = 0;
        for (int i = 1; i <= n; i++) if (vals[i] > vals[best]) best = i;
        return simplex[best];
    }

    // Poids des syndromes RS du flux échantillonné (0 = mot de code valide).
    private static double syndromeScoreH(byte[] lum, int w, int h, double[] H, double rad) {
        double[] sa = syncScoreH(lum, w, h, H, rad);
        int rings = ringsNorm();
        int totalBits = 0;
        for (int ring = 1; ring < rings; ring++) totalBits += cellsNorm(ring);
        byte[] stream = new byte[(totalBits + 7) / 8];
        int bp = 0;
        for (int ring = 1; ring < rings; ring++) {
            double rn = R0_FRAC + ring * 0.060;
            int n = cellsNorm(ring);
            double[] vals = new double[n];
            for (int i = 0; i < n; i++) {
                double a = sa[1] + (i + 0.5) * 2 * Math.PI / n;
                double u = Math.cos(a) * rn, v = Math.sin(a) * rn;
                double den = H[6] * u + H[7] * v + H[8];
                vals[i] = sampleAt(lum, w, h, (H[0] * u + H[1] * v + H[2]) / den, (H[3] * u + H[4] * v + H[5]) / den, rad);
            }
            double thr = otsuVals(vals);
            for (int i = 0; i < n; i++) {
                if (vals[i] > thr) stream[bp / 8] |= (byte) (1 << (7 - (bp % 8)));
                bp++;
            }
        }
        int len = stream[0] & 0xFF;
        if (len == 0 || len > 120) return -1000 + sa[2];
        int total = 1 + len + 2 + PARITY;
        if (total > stream.length) return -1000 + sa[2];
        // Syndromes sur GF(256), polynôme primitif 0x11d, générateur 2, base 0 (champ QR).
        // Objectif doux : confiance totale des bits échantillonnés.
        double confSum = 0;
        bp = 0;
        for (int ring = 1; ring < rings; ring++) {
            double rn = R0_FRAC + ring * 0.060;
            int n = cellsNorm(ring);
            double[] vals = new double[n];
            for (int i = 0; i < n; i++) {
                double a = sa[1] + (i + 0.5) * 2 * Math.PI / n;
                double u = Math.cos(a) * rn, v = Math.sin(a) * rn;
                double den = H[6] * u + H[7] * v + H[8];
                vals[i] = sampleAt(lum, w, h, (H[0] * u + H[1] * v + H[2]) / den, (H[3] * u + H[4] * v + H[5]) / den, rad);
            }
            double thr = otsuVals(vals);
            for (int i = 0; i < n; i++) confSum += Math.min(60.0, Math.abs(vals[i] - thr));
        }
        return confSum / 100.0 + sa[2] * 0.5;
    }

    private static int gfMul(int a, int b) {
        int r = 0;
        while (b != 0) {
            if ((b & 1) != 0) r ^= a;
            a <<= 1;
            if ((a & 0x100) != 0) a ^= 0x11d;
            b >>= 1;
        }
        return r;
    }

    private static int gfPow(int a, int e) {
        int r = 1;
        while (e-- > 0) r = gfMul(r, a);
        return r;
    }

    // Raffinement DLT : correspondances anneau de synchro (r=0.36) + bord du disque (r=1.0).
    private static double[] refineHByDLT(byte[] lum, int w, int h, double[] H, double rad, int thrG) {
        double[] cur = H;
        for (int iter = 0; iter < 5; iter++) {
            double[] sa = syncScoreH(lum, w, h, cur, rad);
            double angle0 = sa[1];
            int n0 = cellsNorm(0);
            double cellA0 = 2 * Math.PI / n0;
            double cxI = cur[2] / cur[8], cyI = cur[5] / cur[8];
            // Échantillons fins sur l'anneau de synchro.
            int nFine = 1440;
            double[] fx = new double[nFine], fy = new double[nFine], fv = new double[nFine];
            for (int i = 0; i < nFine; i++) {
                double a = i * 2 * Math.PI / nFine;
                double u = Math.cos(a) * R0_FRAC, v = Math.sin(a) * R0_FRAC;
                double den = cur[6] * u + cur[7] * v + cur[8];
                fx[i] = (cur[0] * u + cur[1] * v + cur[2]) / den;
                fy[i] = (cur[3] * u + cur[4] * v + cur[5]) / den;
                fv[i] = sampleAt(lum, w, h, fx[i], fy[i], rad);
            }
            double thrS = (pct(fv, 0.15) + pct(fv, 0.85)) / 2.0;
            java.util.ArrayList<double[]> src = new java.util.ArrayList<>();
            java.util.ArrayList<double[]> dst = new java.util.ArrayList<>();
            for (int i = 0; i < n0; i++) {
                double ai = angle0 + (i + 0.5) * cellA0;
                boolean expected = i >= 3 && (i % 2 == 1);
                // Centroïde image de la cellule.
                double sw = 0, sx = 0, sy = 0;
                int per = nFine / n0;
                int start = (int) Math.round((angle0 + i * cellA0) / (2 * Math.PI) * nFine);
                for (int k = 0; k < per; k++) {
                    int idx = ((start + k) % nFine + nFine) % nFine;
                    double wt = expected ? Math.max(0, fv[idx] - thrS) : Math.max(0, thrS - fv[idx]);
                    sw += wt; sx += wt * fx[idx]; sy += wt * fy[idx];
                }
                if (sw < 1e-6) continue;
                double px = sx / sw, py = sy / sw;
                src.add(new double[]{Math.cos(ai) * R0_FRAC, Math.sin(ai) * R0_FRAC});
                dst.add(new double[]{px, py});
                // Bord du disque : cherché autour du point prédit par H courante
                // (le rapport des distances image n'est pas constant sous perspective).
                double ca = Math.cos(ai), sa2 = Math.sin(ai);
                double denB = cur[6] * ca + cur[7] * sa2 + cur[8];
                double bx = (cur[0] * ca + cur[1] * sa2 + cur[2]) / denB;
                double by = (cur[3] * ca + cur[4] * sa2 + cur[5]) / denB;
                double dx = bx - cxI, dy = by - cyI;
                double rp = Math.hypot(dx, dy);
                if (rp < 1e-6) continue;
                dx /= rp; dy /= rp;
                double last = -1;
                double prevV = -1;
                for (double r = rp * 1.3; r > rp * 0.65; r -= 0.5) {
                    double v = sampleBilinear(lum, w, h, cxI + dx * r, cyI + dy * r);
                    if (v < thrG) {
                        last = prevV > thrG ? r + 0.5 * (thrG - v) / Math.max(1e-9, prevV - v) : r;
                        break;
                    }
                    prevV = v;
                }
                if (last > 0) {
                    src.add(new double[]{ca, sa2});
                    dst.add(new double[]{cxI + dx * last, cyI + dy * last});
                }
            }
            if (src.size() < 20) return cur;
            double[] Hn = dlt(src, dst);
            if (Hn == null) return cur;
            if (Hn[8] < 0) for (int i = 0; i < 9; i++) Hn[i] = -Hn[i];
            double detN = Hn[0] * Hn[4] - Hn[1] * Hn[3];
            double detC = cur[0] * cur[4] - cur[1] * cur[3];
            if (detN * detC < 0) Hn = mul3(Hn, new double[]{1, 0, 0, 0, -1, 0, 0, 0, 1});
            cur = Hn;
        }
        return cur;
    }

    // DLT normalisé (Hartley) : homographie src->dst.
    private static double[] dlt(java.util.ArrayList<double[]> src, java.util.ArrayList<double[]> dst) {
        int n = src.size();
        double[] Ts = normTransform(src);
        double[] Td = normTransform(dst);
        double[][] A = new double[8][8];
        double[] b = new double[8];
        for (int i = 0; i < n; i++) {
            double[] s = applyNorm(Ts, src.get(i));
            double[] d = applyNorm(Td, dst.get(i));
            double x = s[0], y = s[1], xp = d[0], yp = d[1];
            double[][] rows = {
                {-x, -y, -1, 0, 0, 0, x * xp, y * xp},
                {0, 0, 0, -x, -y, -1, x * yp, y * yp}};
            double[] rhs = {-xp, -yp};
            for (int r = 0; r < 2; r++) {
                for (int c1 = 0; c1 < 8; c1++) {
                    b[c1] += rows[r][c1] * rhs[r];
                    for (int c2 = 0; c2 < 8; c2++) A[c1][c2] += rows[r][c1] * rows[r][c2];
                }
            }
        }
        double[] hv = solveLinear(A, b);
        if (hv == null) return null;
        double[] Hn = {hv[0], hv[1], hv[2], hv[3], hv[4], hv[5], hv[6], hv[7], 1.0};
        // H = Td^-1 * Hn * Ts
        double[] H1 = mul3(Hn, Ts);
        double[] TdInv = invNorm(Td);
        return mul3(TdInv, H1);
    }

    private static double[] normTransform(java.util.ArrayList<double[]> pts) {
        double mx = 0, my = 0;
        for (double[] p : pts) { mx += p[0]; my += p[1]; }
        mx /= pts.size(); my /= pts.size();
        double md = 0;
        for (double[] p : pts) md += Math.hypot(p[0] - mx, p[1] - my);
        md /= pts.size();
        double sc = Math.sqrt(2) / Math.max(1e-9, md);
        return new double[]{sc, 0, -sc * mx, 0, sc, -sc * my, 0, 0, 1};
    }

    private static double[] applyNorm(double[] T, double[] p) {
        return new double[]{T[0] * p[0] + T[2], T[4] * p[1] + T[5]};
    }

    private static double[] invNorm(double[] T) {
        double sc = T[0];
        return new double[]{1 / sc, 0, -T[2] / sc, 0, 1 / sc, -T[5] / sc, 0, 0, 1};
    }

    private static double[] mul3(double[] A, double[] B) {
        double[] out = new double[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            out[i * 3 + j] = A[i * 3] * B[j] + A[i * 3 + 1] * B[3 + j] + A[i * 3 + 2] * B[6 + j];
        }
        return out;
    }

    private static double[] solveLinear(double[][] A, double[] b) {
        int n = b.length;
        double[][] M = new double[n][n + 1];
        for (int i = 0; i < n; i++) { System.arraycopy(A[i], 0, M[i], 0, n); M[i][n] = b[i]; }
        for (int col = 0; col < n; col++) {
            int piv = col;
            for (int r = col + 1; r < n; r++) if (Math.abs(M[r][col]) > Math.abs(M[piv][col])) piv = r;
            if (Math.abs(M[piv][col]) < 1e-12) return null;
            double[] tmp = M[col]; M[col] = M[piv]; M[piv] = tmp;
            for (int r = 0; r < n; r++) {
                if (r == col) continue;
                double f = M[r][col] / M[col][col];
                for (int c = col; c <= n; c++) M[r][c] -= f * M[col][c];
            }
        }
        double[] x = new double[n];
        for (int i = 0; i < n; i++) x[i] = M[i][n] / M[i][i];
        return x;
    }

    private static double sampleBilinear(byte[] lum, int w, int h, double x, double y) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double fx = x - x0, fy = y - y0;
        double v = 0;
        for (int dy = 0; dy <= 1; dy++) for (int dx = 0; dx <= 1; dx++) {
            int xx = Math.min(w - 1, Math.max(0, x0 + dx));
            int yy = Math.min(h - 1, Math.max(0, y0 + dy));
            v += (lum[yy * w + xx] & 0xFF) * (dx == 0 ? 1 - fx : fx) * (dy == 0 ? 1 - fy : fy);
        }
        return v;
    }

    private static double[] syncScoreHFast(byte[] lum, int w, int h, double[] H) {
        int n0 = cellsNorm(0);
        int nFine = 512;
        double[] fv = new double[nFine];
        for (int i = 0; i < nFine; i++) {
            double a = i * 2 * Math.PI / nFine;
            double u = Math.cos(a) * R0_FRAC, v = Math.sin(a) * R0_FRAC;
            double den = H[6] * u + H[7] * v + H[8];
            fv[i] = sampleBilinear(lum, w, h, (H[0] * u + H[1] * v + H[2]) / den, (H[3] * u + H[4] * v + H[5]) / den);
        }
        double thrS = (pct(fv, 0.15) + pct(fv, 0.85)) / 2.0;
        int per = nFine / n0;
        double best = -1e18; int bestK = 0;
        for (int k = 0; k < nFine; k++) {
            double soft = 0;
            for (int i = 0; i < n0; i++) {
                boolean expected = i >= 3 && (i % 2 == 1);
                double v = fv[(k + i * per + per / 2) % nFine];
                soft += expected ? (v - thrS) : (thrS - v);
            }
            if (soft > best) { best = soft; bestK = k; }
        }
        return new double[]{0, bestK * 2 * Math.PI / nFine, best / n0};
    }

    private static boolean allowFlip = true;

    private static String decodeWithAngle(byte[] lum, int w, int h, double cx, double cy,
                                          double m11, double m12, double m22, double px, double py, double rad, int rings,
                                          double angle0, boolean adaptive, int thrG) {
        int capBits = 0;
        for (int ring = 1; ring < rings; ring++) capBits += cellsNorm(ring);
        byte[] stream = new byte[capBits / 8];
        double[] conf = new double[capBits];
        int bitPos = 0;
        for (int ring = 1; ring < rings; ring++) {
            double rn = R0_FRAC + ring * 0.060;
            int n = cellsNorm(ring);
            double[] vals = new double[n];
            double cellA = 2 * Math.PI / n;
            for (int i = 0; i < n; i++) {
                double sum = 0;
                for (double da : new double[]{-0.22, 0, 0.22}) {
                    for (double dr : new double[]{-0.012, 0, 0.012}) {
                        double a = angle0 + (i + 0.5 + da) * cellA;
                        double u = Math.cos(a) * (rn + dr), v = Math.sin(a) * (rn + dr);
                        double den = 1 + px * u + py * v;
                        sum += sampleAt(lum, w, h, (m11 * u + m12 * v + cx) / den, (m12 * u + m22 * v + cy) / den, rad);
                    }
                }
                vals[i] = sum / 9.0;
            }
            double thr = adaptive ? otsuVals(vals) : thrG;
            for (int i = 0; i < n; i++) {
                if (bitPos < capBits) conf[bitPos] = Math.abs(vals[i] - thr);
                if (vals[i] > thr && bitPos < stream.length * 8) {
                    stream[bitPos / 8] |= (byte) (1 << (7 - (bitPos % 8)));
                }
                bitPos++;
            }
        }
        return rsDecodeFlip(stream, conf);
    }

    // Candidats : composantes sombres connexes de forme proche d'un disque.
    private static java.util.List<double[]> findCandidates(byte[] lum, int w, int h, int thr) {
        int f = Math.max(1, Math.max(w, h) / 640);
        int dw = w / f, dh = h / f;
        byte[] small = new byte[dw * dh];
        for (int y = 0; y < dh; y++) {
            for (int x = 0; x < dw; x++) {
                long sum = 0;
                for (int dy = 0; dy < f; dy++)
                    for (int dx = 0; dx < f; dx++) sum += lum[(y * f + dy) * w + (x * f + dx)] & 0xFF;
                small[y * dw + x] = (byte) (sum / (f * f));
            }
        }
        int thrS = Math.max(10, Math.min(245, thr));
        boolean[] dark = new boolean[dw * dh];
        for (int i = 0; i < small.length; i++) dark[i] = (small[i] & 0xFF) <= thrS;
        int[] label = new int[dw * dh];
        Arrays.fill(label, -1);
        java.util.List<double[]> cands = new java.util.ArrayList<>();
        int[] stack = new int[dw * dh];
        for (int i = 0; i < dark.length; i++) {
            if (!dark[i] || label[i] >= 0) continue;
            int sp = 0;
            stack[sp++] = i;
            label[i] = i;
            int area = 0, minX = dw, maxX = -1, minY = dh, maxY = -1;
            double sx = 0, sy = 0, sxx = 0, syy = 0, sxy = 0;
            while (sp > 0) {
                int cur = stack[--sp];
                int x = cur % dw, y = cur / dw;
                area++;
                sx += x; sy += y; sxx += (double) x * x; syy += (double) y * y; sxy += (double) x * y;
                if (x < minX) minX = x;
                if (x > maxX) maxX = x;
                if (y < minY) minY = y;
                if (y > maxY) maxY = y;
                if (x > 0 && dark[cur - 1] && label[cur - 1] < 0) { label[cur - 1] = i; stack[sp++] = cur - 1; }
                if (x < dw - 1 && dark[cur + 1] && label[cur + 1] < 0) { label[cur + 1] = i; stack[sp++] = cur + 1; }
                if (y > 0 && dark[cur - dw] && label[cur - dw] < 0) { label[cur - dw] = i; stack[sp++] = cur - dw; }
                if (y < dh - 1 && dark[cur + dw] && label[cur + dw] < 0) { label[cur + dw] = i; stack[sp++] = cur + dw; }
            }
            int bw = maxX - minX + 1, bh = maxY - minY + 1;
            if (bw < 45 || bh < 45 || area < 700) continue;
            double aspect = (double) bw / bh;
            if (aspect < 0.55 || aspect > 1.8) continue;
            double fill = (double) area / (bw * bh);
            if (fill < 0.38 || fill > 0.97) continue;
            double cx = ((minX + maxX) / 2.0 + 0.5) * f;
            double cy = ((minY + maxY) / 2.0 + 0.5) * f;
            double rx = bw / 2.0 * f, ry = bh / 2.0 * f;
            int borders = (minX == 0 ? 1 : 0) + (maxX == dw - 1 ? 1 : 0) + (minY == 0 ? 1 : 0) + (maxY == dh - 1 ? 1 : 0);
            if (borders >= 4) continue;
            double score = area * (1.0 - Math.abs(fill - 0.72)) * (1.0 - Math.abs(Math.log(aspect)) * 0.4);
            if (borders >= 3) score *= 0.25;
            cands.add(new double[]{cx, cy, rx, ry, score, rx, 0, ry});
            // Candidat elliptique orienté, issu des moments de la composante.
            double mx = sx / area, my = sy / area;
            double cxx = sxx / area - mx * mx, cyy = syy / area - my * my, cxy = sxy / area - mx * my;
            double tr = cxx + cyy, det = cxx * cyy - cxy * cxy;
            double disc = Math.sqrt(Math.max(0, tr * tr / 4 - det));
            double l1 = tr / 2 + disc, l2 = Math.max(1, tr / 2 - disc);
            double v1x = cxy, v1y = l1 - cxx;
            double n1 = Math.sqrt(v1x * v1x + v1y * v1y);
            if (n1 < 1e-6) { v1x = 1; v1y = 0; n1 = 1; }
            v1x /= n1; v1y /= n1;
            double v2x = -v1y, v2y = v1x;
            double a1 = 2 * Math.sqrt(l1) * f, a2 = 2 * Math.sqrt(l2) * f;
            double mm11 = v1x * v1x * a1 + v2x * v2x * a2;
            double mm12 = v1x * v1y * a1 + v2x * v2y * a2;
            double mm22 = v1y * v1y * a1 + v2y * v2y * a2;
            double extX = Math.sqrt(mm11 * mm11 + mm12 * mm12);
            double extY = Math.sqrt(mm12 * mm12 + mm22 * mm22);
            double sc = ((rx / Math.max(1, extX)) + (ry / Math.max(1, extY))) / 2.0;
            mm11 *= sc; mm12 *= sc; mm22 *= sc;
            double ecc = a1 / Math.max(1, a2);
            cands.add(new double[]{cx, cy, rx, ry, score * (ecc > 1.15 ? 1.1 : 0.9), mm11, mm12, mm22});
            double ccx = (mx + 0.5) * f, ccy = (my + 0.5) * f;
            cands.add(new double[]{ccx, ccy, rx, ry, score * 0.85, mm11, mm12, mm22});
        }
        cands.sort((a, b) -> Double.compare(b[4], a[4]));
        if (cands.size() > 8) cands = cands.subList(0, 8);
        return cands;
    }

    // Retourne le texte décodé ou null si aucun code valide.
    public static String decode(byte[] lum, int w, int h) {
        try {
            long deadline = System.currentTimeMillis() + 1500;
            int thrG = otsu(lum);
            // Seuil sombre robuste : milieu entre le 5e et le 50e percentile.
            // Évite qu'Otsu place le seuil au-dessus d'un fond gris (scènes peu contrastées).
            int thrDark = thrG;
            {
                int[] hist = new int[256];
                for (byte b : lum) hist[b & 0xFF]++;
                int total = lum.length, c05 = -1, c50 = -1, acc = 0;
                for (int i = 0; i < 256; i++) {
                    acc += hist[i];
                    if (c05 < 0 && acc >= total * 0.05) c05 = i;
                    if (c50 < 0 && acc >= total * 0.50) c50 = i;
                }
                if (c05 >= 0 && c50 > c05) thrDark = (c05 + c50) / 2;
            }
            int thrB = thrDark < thrG - 15 ? thrDark : thrG;
            java.util.List<double[]> cands = findCandidates(lum, w, h, thrG);
            // Seuils décalés : reflets d'écran et éclairage inégal déplacent le seuil d'Otsu.
            for (int t2raw : new int[]{thrG - 35, thrG + 35, thrDark}) {
                int t2 = Math.max(10, Math.min(245, t2raw));
                if (Math.abs(t2 - thrG) < 5) continue;
                for (double[] c2 : findCandidates(lum, w, h, t2)) {
                    boolean dup = false;
                    for (double[] c0 : cands) if (Math.abs(c0[0] - c2[0]) < 12 && Math.abs(c0[1] - c2[1]) < 12) { dup = true; break; }
                    if (!dup) cands.add(c2);
                }
            }
            // Raffinement du centre : centroïde des pixels sombres autour du candidat.
            java.util.List<double[]> refined = new java.util.ArrayList<>();
            for (double[] c : cands) {
                double R = (Math.abs(c[5]) + Math.abs(c[7])) / 2.0;
                if (R < 20) continue;
                double sx = 0, sy = 0; int n = 0;
                int x0 = Math.max(0, (int) (c[0] - R * 1.15)), x1 = Math.min(w - 1, (int) (c[0] + R * 1.15));
                int y0 = Math.max(0, (int) (c[1] - R * 1.15)), y1 = Math.min(h - 1, (int) (c[1] + R * 1.15));
                for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
                    if ((lum[y * w + x] & 0xFF) <= thrB) { sx += x; sy += y; n++; }
                }
                if (n > 200) {
                    double[] rc = c.clone();
                    rc[0] = sx / n; rc[1] = sy / n;
                    if (Math.abs(rc[0] - c[0]) > 2 || Math.abs(rc[1] - c[1]) > 2) refined.add(rc);
                }
            }
            cands.addAll(refined);
            // Repli : boîte englobante globale (ancien comportement).
            int minX = w, maxX = -1, minY = h, maxY = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if ((lum[y * w + x] & 0xFF) <= thrB) {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            if (maxX >= 0 && maxX - minX > 80 && maxY - minY > 80) {
                double brx = (maxX - minX + 1) / 2.0, bry = (maxY - minY + 1) / 2.0;
                cands.add(new double[]{(minX + maxX) / 2.0, (minY + maxY) / 2.0, brx, bry, 0, brx, 0, bry});
            }
            // Tri : le candidat dont l'anneau de synchro répond le mieux passe en premier.
            cands.sort((a, b) -> {
                double ra = Math.max(0.8, (Math.abs(a[5]) + Math.abs(a[7])) / 2.0 * 0.005);
                double rb = Math.max(0.8, (Math.abs(b[5]) + Math.abs(b[7])) / 2.0 * 0.005);
                double sa = syncScore(lum, w, h, a[0], a[1], a[5], a[6], a[7], 0, 0, ra, thrG)[2];
                double sb = syncScore(lum, w, h, b[0], b[1], b[5], b[6], b[7], 0, 0, rb, thrG)[2];
                return Double.compare(sb, sa);
            });
            // Phase A : géométrie de base de chaque candidat.
            for (double[] c : cands) {
                double tr = c[5] + c[7];
                double det = c[5] * c[7] - c[6] * c[6];
                double disc = Math.sqrt(Math.max(0, tr * tr / 4 - det));
                double lmax = tr / 2 + disc, lmin = Math.max(1e-9, tr / 2 - disc);
                if (lmax / lmin > 1.3) continue;
                for (boolean adaptive : new boolean[]{true, false}) {
                    String out = tryDecode(lum, w, h, c[0], c[1], c[5], c[6], c[7], adaptive, thrG);
                    if (out != null) return out;
                }
            }
            // Phase D : homographie exacte déduite de la conique du disque.
            {
                deadline = System.currentTimeMillis() + 12000;
                for (double[] cand : cands) {
                    if (System.currentTimeMillis() > deadline) break;
                    double ccx = cand[0], ccy = cand[1];
                    double R = (Math.sqrt(cand[5] * cand[5] + cand[6] * cand[6]) + Math.sqrt(cand[6] * cand[6] + cand[7] * cand[7])) / 2.0;
                    // Points du bord : rayons depuis le centre approché, bord extérieur sombre.
                    java.util.ArrayList<double[]> pts = new java.util.ArrayList<>();
                    for (int i = 0; i < 96; i++) {
                        double a = i * 2 * Math.PI / 96;
                        double dx = Math.cos(a), dy = Math.sin(a);
                        double last = -1;
                        for (double r = R * 1.7; r > R * 0.5; r -= 1.0) {
                            int x = (int) Math.round(ccx + dx * r), y = (int) Math.round(ccy + dy * r);
                            if (x < 0 || y < 0 || x >= w || y >= h) continue;
                            if ((lum[y * w + x] & 0xFF) < thrB) { last = r; break; }
                        }
                        if (last > 0) pts.add(new double[]{ccx + dx * last, ccy + dy * last});
                    }
                    if (pts.size() < 40) continue;
                    double[] conic = fitConic(pts);
                    if (conic == null) continue;
                    double[] H = homographyFromConic(conic);
                    if (H == null) continue;
                    // H = [h0 h1 h2; h3 h4 h5; h6 h7 h8], correspondance (u,v,1)->image.
                    // Rotation phi inconnue : recherche par score de synchro.
                    double rad = Math.max(0.8, R * 0.005);
                    double bestSoft = -1e9;
                    double[] bestParams = null;
                    // Grille beta fine : syncScoreHFast cherche l'angle, phi est redondant ici.
                    for (double bxv = -0.5; bxv <= 0.501; bxv += 0.05) for (double byv = -0.5; byv <= 0.501; byv += 0.05) {
                        if (bxv * bxv + byv * byv >= 0.9) continue;
                        double[] Hb = composeBoost(H, bxv, byv);
                        double[] sa = syncScoreHFast(lum, w, h, Hb);
                        if (sa[2] > bestSoft) { bestSoft = sa[2]; bestParams = new double[]{bxv, byv, 0, 1.0, 0, 0}; }
                    }
                    if (bestParams != null) {
                        double cbx = bestParams[0], cby = bestParams[1];
                        for (double bxv = cbx - 0.05; bxv <= cbx + 0.051; bxv += 0.025) for (double byv = cby - 0.05; byv <= cby + 0.051; byv += 0.025) {
                            if (bxv * bxv + byv * byv >= 0.9) continue;
                            double[] Hb = composeBoost(H, bxv, byv);
                            double[] sa = syncScoreHFast(lum, w, h, Hb);
                            if (sa[2] > bestSoft) { bestSoft = sa[2]; bestParams = new double[]{bxv, byv, 0, 1.0, 0, 0}; }
                        }
                    }
                    if (bestSoft < 8 || bestParams == null) continue;
                    // Optimisation Nelder-Mead sur (beta, phi, échelle, translation).
                    double[] prm = bestParams.clone();
                    final double[] Hf = H;
                    final double radF = rad;
                    java.util.function.Function<double[], Double> obj = pp -> {
                        if (pp[0] * pp[0] + pp[1] * pp[1] >= 0.95) return -1e9;
                        double[] g = buildH(Hf, pp);
                        return syncScoreH(lum, w, h, g, radF)[2] * 2.0 + rimScoreH(lum, w, h, g, radF, thrB);
                    };
                    prm = nelderMead(obj, prm, new double[]{0.05, 0.05, 0.03, 0.01, R * 0.02, R * 0.02}, deadline);
                    final double radS = Math.max(0.8, R * 0.0045);
                    {
                        double[] Hd1 = refineHByDLT(lum, w, h, buildH(H, prm), radS, thrB);
                        String od1 = tryDecodeH(lum, w, h, Hd1, thrB);
                        if (od1 != null) return od1;
                    }
                    java.util.function.Function<double[], Double> objS = pp -> {
                        if (pp[0] * pp[0] + pp[1] * pp[1] >= 0.95) return -1e9;
                        return syndromeScoreH(lum, w, h, buildH(Hf, pp), radS);
                    };
                    {
                        double softBefore = syncScoreH(lum, w, h, buildH(H, prm), radS)[2];
                        double[] prmS = nelderMead(objS, prm, new double[]{0.02, 0.02, 0.01, 0.005, R * 0.008, R * 0.008}, deadline);
                        double softAfter = syncScoreH(lum, w, h, buildH(H, prmS), radS)[2];
                        if (softAfter >= softBefore * 0.7) prm = prmS;
                    }
                    {
                        double[] Hd2 = refineHByDLT(lum, w, h, buildH(H, prm), radS, thrB);
                        String od2 = tryDecodeH(lum, w, h, Hd2, thrB);
                        if (od2 != null) return od2;
                    }
                    // Raffinement libre de l'homographie complète (8 paramètres).
                    double[] H0 = buildH(H, prm);
                    double[] hprm = new double[8];
                    for (int i = 0; i < 8; i++) hprm[i] = H0[i] / H0[8];
                    final double radH = Math.max(0.8, R * 0.0045);
                    java.util.function.Function<double[], Double> objH = hp -> {
                        double[] g = new double[]{hp[0], hp[1], hp[2], hp[3], hp[4], hp[5], hp[6], hp[7], 1.0};
                        return syndromeScoreH(lum, w, h, g, radH) + rimScoreH(lum, w, h, g, radH, thrB) * 0.5;
                    };
                    hprm = nelderMead(objH, hprm, new double[]{R * 0.01, R * 0.01, R * 0.01, R * 0.01, R * 0.01, R * 0.01, 0.01, 0.01}, deadline);
                    double[] Hfin = new double[]{hprm[0], hprm[1], hprm[2], hprm[3], hprm[4], hprm[5], hprm[6], hprm[7], 1.0};
                    double[] Hdlt = refineHByDLT(lum, w, h, Hfin, radH, thrB);
                    String out = tryDecodeH(lum, w, h, Hdlt, thrB);
                    if (out != null) return out;
                    {
                        double[] hp2 = new double[8];
                        for (int i = 0; i < 8; i++) hp2[i] = Hdlt[i] / Hdlt[8];
                        hp2 = nelderMead(objH, hp2, new double[]{R * 0.004, R * 0.004, R * 0.004, R * 0.004, R * 0.004, R * 0.004, 0.004, 0.004}, deadline);
                        double[] Hn2 = new double[]{hp2[0], hp2[1], hp2[2], hp2[3], hp2[4], hp2[5], hp2[6], hp2[7], 1.0};
                        double[] Hd3 = refineHByDLT(lum, w, h, Hn2, radH, thrB);
                        out = tryDecodeH(lum, w, h, Hd3, thrB);
                        if (out != null) return out;
                        out = tryDecodeH(lum, w, h, Hn2, thrB);
                        if (out != null) return out;
                    }
                    out = tryDecodeH(lum, w, h, Hfin, thrB);
                    if (out != null) return out;
                    out = tryDecodeH(lum, w, h, buildH(H, prm), thrB);
                    if (out != null) return out;
                    // Perturbations fines guidées par le décodage lui-même.
                    double[][] pert = {
                        {0, 0, 0, 0.005, 0, 0}, {0, 0, 0, -0.005, 0, 0},
                        {0, 0, 0, 0.01, 0, 0}, {0, 0, 0, -0.01, 0, 0},
                        {0, 0, 0, 0, 0.005 * R, 0}, {0, 0, 0, 0, -0.005 * R, 0},
                        {0, 0, 0, 0, 0, 0.005 * R}, {0, 0, 0, 0, 0, -0.005 * R},
                        {0.01, 0, 0, 0, 0, 0}, {-0.01, 0, 0, 0, 0, 0},
                        {0, 0.01, 0, 0, 0, 0}, {0, -0.01, 0, 0, 0, 0},
                        {0, 0, 0, 0.005, 0.005 * R, 0.005 * R}, {0, 0, 0, -0.005, -0.005 * R, -0.005 * R},
                        {0, 0, 0, 0.005, -0.005 * R, 0.005 * R}, {0, 0, 0, -0.005, 0.005 * R, -0.005 * R}
                    };
                    for (double[] mv : pert) {
                        if (System.currentTimeMillis() > deadline) break;
                        double[] np = new double[6];
                        for (int i = 0; i < 6; i++) np[i] = prm[i] + mv[i];
                        out = tryDecodeH(lum, w, h, buildH(H, np), thrB);
                        if (out != null) return out;
                    }
                }
            }
            // Phase B : échelles et décalages autour de chaque candidat.
            deadline = System.currentTimeMillis() + 2200;
            double[] scales = {1.0, 0.99, 1.01, 0.98, 1.02, 0.965, 1.035};
            double[] offs = {0, -0.012, 0.012, -0.025, 0.025};
            for (double[] c : cands) {
                double cx = c[0], cy = c[1];
                double m11 = c[5], m12 = c[6], m22 = c[7];
                double R = (Math.sqrt(m11 * m11 + m12 * m12) + Math.sqrt(m12 * m12 + m22 * m22)) / 2.0;
                for (boolean adaptive : new boolean[]{true, false}) {
                    for (double sc : scales) {
                        for (double ox : offs) {
                            for (double oy : offs) {
                                if (System.currentTimeMillis() > deadline) { ox = 99; break; }
                                if (sc == 1.0 && ox == 0 && oy == 0) continue;
                                String out = tryDecode(lum, w, h, cx + ox * R, cy + oy * R,
                                        m11 * sc, m12 * sc, m22 * sc, adaptive, thrG);
                                if (out != null) return out;
                            }
                            if (ox == 99) break;
                        }
                        if (System.currentTimeMillis() > deadline) break;
                    }
                    if (System.currentTimeMillis() > deadline) break;
                }
                if (System.currentTimeMillis() > deadline) break;
            }
            // Phase C : perspective guidée par le score de synchronisation.
            {
                deadline = System.currentTimeMillis() + 5000;
                int n0 = cellsNorm(0);
                int tried = 0;
                for (double[] c : cands) {
                    if (++tried > 4) break;
                    double cx0 = c[0], cy0 = c[1], m11 = c[5], m12 = c[6], m22 = c[7];
                    double R = (Math.sqrt(m11 * m11 + m12 * m12) + Math.sqrt(m12 * m12 + m22 * m22)) / 2.0;
                    double rad = Math.max(0.8, R * 0.005);
                    // Multi-départ : échelles et perspectives variées, score doux, puis descente.
                    double[][] starts = new double[180][];
                    int si = 0;
                    double[] startScales = {0.8, 1.0, 1.25, 1.6};
                    double[] startPersp = {-0.2, 0.0, 0.2};
                    double[][] startCenters = {{0, 0}, {0, -0.15}, {0, 0.15}, {-0.15, 0}, {0.15, 0}};
                    for (double[] sco : startCenters) for (double ssc : startScales) for (double spx : startPersp) for (double spy : startPersp) {
                        double[] sa = syncScore(lum, w, h, cx0 + sco[0] * R, cy0 + sco[1] * R, m11 * ssc, m12 * ssc, m22 * ssc, spx, spy, rad, thrG);
                        starts[si++] = new double[]{sa[2], ssc, spx, spy, sco[0], sco[1]};
                    }
                    java.util.Arrays.sort(starts, (a, b) -> Double.compare(b[0], a[0]));
                    if (starts[0][0] < 8) continue;
                    String out = null;
                    for (int sIdx = 0; sIdx < 3 && out == null; sIdx++) {
                        double bx = cx0 + starts[sIdx][4] * R, by = cy0 + starts[sIdx][5] * R, bsc = starts[sIdx][1], bpx = starts[sIdx][2], bpy = starts[sIdx][3], bScore = starts[sIdx][0];
                        double bm11 = m11, bm12 = m12, bm22 = m22;
                        double[] steps = {0.06, 0.03, 0.015, 0.007};
                        for (double st : steps) {
                            boolean improved = true;
                            while (improved && System.currentTimeMillis() <= deadline) {
                                improved = false;
                                double[][] moves = {
                                    {st * R, 0, 0, 0, 0, 0, 0}, {-st * R, 0, 0, 0, 0, 0, 0},
                                    {0, st * R, 0, 0, 0, 0, 0}, {0, -st * R, 0, 0, 0, 0, 0},
                                    {0, 0, st * 0.5, 0, 0, 0, 0}, {0, 0, -st * 0.5, 0, 0, 0, 0},
                                    {0, 0, 0, st * 0.6, 0, 0, 0}, {0, 0, 0, -st * 0.6, 0, 0, 0},
                                    {0, 0, 0, 0, st * 0.6, 0, 0}, {0, 0, 0, 0, -st * 0.6, 0, 0},
                                    {0, 0, 0, 0, 0, st * R * 0.4, 0}, {0, 0, 0, 0, 0, -st * R * 0.4, 0},
                                    {0, 0, 0, 0, 0, 0, st * 0.5}, {0, 0, 0, 0, 0, 0, -st * 0.5}
                                };
                                for (double[] mv : moves) {
                                    double[] sa = syncScore(lum, w, h, bx + mv[0], by + mv[1],
                                            bm11 * (bsc + mv[2]), (bm12 + mv[5]) * (bsc + mv[2]), bm22 * (bsc + mv[2]) * (1 + mv[6]),
                                            bpx + mv[3], bpy + mv[4], rad, thrG);
                                    if (sa[2] > bScore) {
                                        bScore = sa[2]; bx += mv[0]; by += mv[1]; bsc += mv[2]; bpx += mv[3]; bpy += mv[4];
                                        bm12 += mv[5]; bm22 *= (1 + mv[6]);
                                        improved = true;
                                    }
                                }
                            }
                        }
                        out = tryDecodeP(lum, w, h, bx, by, bm11 * bsc, bm12 * bsc, bm22 * bsc, bpx, bpy, true, thrG);
                        if (out == null) {
                            double[] offs2 = {0, -0.01, 0.01};
                            for (double ox : offs2) for (double oy : offs2) {
                                if (System.currentTimeMillis() > deadline) break;
                                out = tryDecodeP(lum, w, h, bx + ox * R, by + oy * R, bm11 * bsc, bm12 * bsc, bm22 * bsc, bpx, bpy, true, thrG);
                                if (out != null) break;
                            }
                        }
                    }
                    if (out != null) return out;
                    continue;
                }
            }
            if (false) {
            }

            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
