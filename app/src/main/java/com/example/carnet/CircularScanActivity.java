package com.example.carnet;

import android.content.Intent;
import android.hardware.Camera;
import android.os.Bundle;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Scanner du code circulaire : caméra arrière, décodage en continu.
public class CircularScanActivity extends AppCompatActivity implements SurfaceHolder.Callback, Camera.PreviewCallback {

    private Camera camera;
    private SurfaceView preview;
    private ExecutorService exec;
    private volatile boolean decoding = false;
    private volatile boolean done = false;
    private long lastTry = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);
        preview = findViewById(R.id.scanPreview);
        preview.getHolder().addCallback(this);
        ((TextView) findViewById(R.id.tvScanHint)).setText(R.string.scan_prompt);
        findViewById(R.id.btnScanCancel).setOnClickListener(v -> finish());
        exec = Executors.newSingleThreadExecutor();
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        try {
            camera = Camera.open();
            Camera.Parameters p = camera.getParameters();
            List<Camera.Size> sizes = p.getSupportedPreviewSizes();
            Camera.Size best = sizes.get(0);
            for (Camera.Size s : sizes) {
                if (Math.abs(s.width - 1280) < Math.abs(best.width - 1280)) best = s;
            }
            p.setPreviewSize(best.width, best.height);
            List<String> focus = p.getSupportedFocusModes();
            if (focus != null && focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) {
                p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            }
            camera.setParameters(p);
            camera.setDisplayOrientation(90);
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback(this);
            camera.startPreview();
        } catch (Exception e) {
            Toast.makeText(this, R.string.google_ko, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) { }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        releaseCamera();
    }

    private void releaseCamera() {
        if (camera != null) {
            try {
                camera.setPreviewCallback(null);
                camera.stopPreview();
                camera.release();
            } catch (Exception ignored) { }
            camera = null;
        }
    }

    @Override
    public void onPreviewFrame(byte[] data, Camera cam) {
        if (done || decoding) return;
        long now = System.currentTimeMillis();
        if (now - lastTry < 180) return;
        lastTry = now;
        decoding = true;
        Camera.Size size = cam.getParameters().getPreviewSize();
        int w = size.width, h = size.height;
        byte[] lum = new byte[w * h];
        System.arraycopy(data, 0, lum, 0, Math.min(lum.length, data.length));
        exec.execute(() -> {
            String result = CircularCode.decode(lum, w, h);
            decoding = false;
            if (result != null && !done) {
                done = true;
                runOnUiThread(() -> {
                    Intent i = new Intent();
                    i.putExtra("SCAN_RESULT", result);
                    setResult(RESULT_OK, i);
                    finish();
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        releaseCamera();
        if (exec != null) exec.shutdownNow();
        super.onDestroy();
    }
}
