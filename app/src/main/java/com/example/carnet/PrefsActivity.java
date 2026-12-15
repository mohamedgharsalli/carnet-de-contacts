package com.example.carnet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class PrefsActivity extends AppCompatActivity {

    private static final int REQ_EXPORT = 1, REQ_IMPORT = 2;
    private DbHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prefs);
        findViewById(R.id.retour).setOnClickListener(v -> finish());
        findViewById(R.id.btnSignOut).setOnClickListener(v -> {
            SyncManager.signOut(this);
            Intent i = new Intent(this, OnboardingActivity.class);
            i.putExtra("goto_welcome", true);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
        setTitle(R.string.preferences);
        db = new DbHelper(this);

        final SharedPreferences sp = getSharedPreferences("prefs", MODE_PRIVATE);

        SwitchCompat swShare = findViewById(R.id.swShareName);
        swShare.setChecked(sp.getBoolean("share_name", false));
        swShare.setOnCheckedChangeListener((b, on) -> {
            sp.edit().putBoolean("share_name", on).apply();
            AuthClient.Session session = SyncManager.cachedSession(this);
            if (session == null) return;
            String prenom = sp.getString("my_prenom", "");
            String nom = sp.getString("my_nom", "");
            String tel = sp.getString("my_tel", "");
            new Thread(() -> {
                try {
                    if (on) AuthClient.directoryPut(session, prenom, nom, tel);
                    else AuthClient.directoryDelete(session, tel);
                } catch (Exception ignored) { }
            }).start();
        });

        SwitchCompat sw = findViewById(R.id.swDark);
        sw.setChecked(sp.getBoolean("dark", false));
        sw.setOnCheckedChangeListener((b, checked) -> {
            sp.edit().putBoolean("dark", checked).apply();
            AppCompatDelegate.setDefaultNightMode(
                    checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });

        RadioGroup rg = findViewById(R.id.rgSort);
        ((RadioButton) findViewById(sp.getString("sort", "asc").equals("asc")
                ? R.id.rbAsc : R.id.rbDesc)).setChecked(true);
        rg.setOnCheckedChangeListener((g, checkedId) ->
                sp.edit().putString("sort", checkedId == R.id.rbAsc ? "asc" : "desc").apply());

        findViewById(R.id.btnExport).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "carnet_contacts.json");
            startActivityForResult(i, REQ_EXPORT);
        });
        android.widget.RadioGroup rgLang = findViewById(R.id.rgLang);
        String curLang = sp.getString("lang", "fr");
        rgLang.check(curLang.equals("tn") ? R.id.rbLangTn : curLang.equals("ar") ? R.id.rbLangAr
                : curLang.equals("en") ? R.id.rbLangEn : R.id.rbLangFr);
        rgLang.setOnCheckedChangeListener((g, id) -> {
            String l = id == R.id.rbLangTn ? "tn" : id == R.id.rbLangAr ? "ar" : id == R.id.rbLangEn ? "en" : "fr";
            sp.edit().putString("lang", l).apply();
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                    androidx.core.os.LocaleListCompat.forLanguageTags(
                            l.equals("tn") ? "ar-TN" : l));
        });

        findViewById(R.id.btnBlocked).setOnClickListener(v ->
                startActivity(new Intent(this, BlockedActivity.class)));

        findViewById(R.id.btnImportPhone).setOnClickListener(v -> {
            if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.READ_CONTACTS}, 78);
                return;
            }
            runPhoneImportPrefs();
        });

        findViewById(R.id.btnImport).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("application/json");
            startActivityForResult(i, REQ_IMPORT);
        });

    }

    private void runPhoneImportPrefs() {
        new Thread(() -> {
            int[] r = PhoneImport.importAll(this, db);
            runOnUiThread(() -> {
                if (r[0] == 0) Toast.makeText(this, R.string.import_tel_none, Toast.LENGTH_SHORT).show();
                else Toast.makeText(this, getString(R.string.import_tel_ok, r[0], r[1]), Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == 78) {
            if (results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) runPhoneImportPrefs();
            else Toast.makeText(this, R.string.permission_contacts_refusee, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (req == REQ_EXPORT) exportJson(uri);
        else if (req == REQ_IMPORT) importJson(uri);
    }

    private void exportJson(Uri uri) {
        try {
            JSONArray arr = new JSONArray();
            for (Contact c : db.getAll("", true)) {
                JSONObject o = new JSONObject();
                o.put("nom", c.nom); o.put("prenom", c.prenom);
                o.put("tel", c.tel); o.put("email", c.email);
                o.put("cat", c.cat); o.put("fav", c.fav);
                arr.put(o);
            }
            OutputStream out = getContentResolver().openOutputStream(uri);
            out.write(arr.toString(2).getBytes(StandardCharsets.UTF_8));
            out.close();
            Toast.makeText(this, getString(R.string.export_ok, arr.length()), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.fichier_illisible, Toast.LENGTH_SHORT).show();
        }
    }

    private void importJson(Uri uri) {
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            JSONArray arr = new JSONArray(sb.toString());
            int added = 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String tel = o.optString("tel");
                if (db.findByTel(tel, -1) != null) continue;
                Contact c = new Contact(-1, o.optString("nom"), o.optString("prenom"),
                        tel, o.optString("email"), "", o.optString("cat", "Autre"));
                c.fav = o.optBoolean("fav");
                db.insert(c);
                added++;
            }
            Toast.makeText(this, getString(R.string.import_ok, added), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.fichier_illisible, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
