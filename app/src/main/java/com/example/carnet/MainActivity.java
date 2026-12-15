package com.example.carnet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView tvCount;
    private DbHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        db = new DbHelper(this);
        tvCount = findViewById(R.id.tvCount);

        findViewById(R.id.btnAjouter).setOnClickListener(v ->
                startActivity(new Intent(this, FormActivity.class)));
        findViewById(R.id.btnListe).setOnClickListener(v ->
                startActivity(new Intent(this, ContactListActivity.class)));
        findViewById(R.id.btnPrefs).setOnClickListener(v ->
                startActivity(new Intent(this, PrefsActivity.class)));
        findViewById(R.id.btnMaCarte).setOnClickListener(v ->
                startActivity(new Intent(this, MaCarteActivity.class)));
        animateEntrance();
        askContactsPermissionOnce();

        findViewById(R.id.btnQuitter).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.quitter_titre)
                        .setMessage(R.string.quitter_msg)
                        .setPositiveButton(R.string.quitter, (d, w) -> finish())
                        .setNegativeButton(R.string.annuler, null)
                        .show());
    }

    // Au premier lancement, l'application demande elle-même l'autorisation
    // de lecture des contacts du téléphone, pour que l'import soit prêt.
    private void askContactsPermissionOnce() {
        android.content.SharedPreferences prefs = getSharedPreferences("prefs", MODE_PRIVATE);
        if (prefs.getBoolean("contacts_perm_asked", false)) return;
        if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            prefs.edit().putBoolean("contacts_perm_asked", true).apply();
            requestPermissions(new String[]{android.Manifest.permission.READ_CONTACTS}, 90);
        }
    }

    // Entrée douce des cartes : fondu + montée, décalées les unes après les autres.
    private void animateEntrance() {
        int[] ids = {R.id.btnMaCarte, R.id.btnAjouter, R.id.btnListe, R.id.btnPrefs, R.id.btnQuitter};
        for (int i = 0; i < ids.length; i++) {
            android.view.View v = findViewById(ids[i]);
            if (v == null) continue;
            v.setAlpha(0f);
            v.setTranslationY(48f);
            v.animate().alpha(1f).translationY(0f)
                    .setStartDelay(70L * i)
                    .setDuration(320)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        ((TextView) findViewById(R.id.tvUserName)).setText(
                getSharedPreferences("prefs", MODE_PRIVATE).getString("my_name", "Mohamed Amine Gharsalli"));
        int n = db.count();
        tvCount.setText(getString(n > 1 ? R.string.contacts_count : R.string.contact_count, n));
    }
}
