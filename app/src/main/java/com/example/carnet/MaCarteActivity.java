package com.example.carnet;

import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.Ndef;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.nio.charset.StandardCharsets;

public class MaCarteActivity extends AppCompatActivity {

    private EditText etPrenom, etNom, etTel, etEmail;
    private ImageView imgQr;
    private TextView tvName, tvPhone, tvCountry, tvNfc;
    private NfcAdapter nfc;
    private boolean nfcArmed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_macarte);
        findViewById(R.id.retour).setOnClickListener(v -> finish());

        etPrenom = findViewById(R.id.etMyPrenom);
        etNom = findViewById(R.id.etMyNom);
        etTel = findViewById(R.id.etMyTel);
        etEmail = findViewById(R.id.etMyEmail);
        imgQr = findViewById(R.id.imgQr);
        tvName = findViewById(R.id.tvMyName);
        tvPhone = findViewById(R.id.tvMyPhone);
        tvCountry = findViewById(R.id.tvMyCountry);
        tvNfc = findViewById(R.id.tvNfcStatus);

        SharedPreferences sp = getSharedPreferences("prefs", MODE_PRIVATE);
        String prenom = sp.getString("my_prenom", "");
        String nom = sp.getString("my_nom", "");
        if (prenom.isEmpty() && nom.isEmpty()) {
            String full = sp.getString("my_name", "Mohamed Amine Gharsalli");
            int cut = full.lastIndexOf(' ');
            if (cut > 0) { prenom = full.substring(0, cut); nom = full.substring(cut + 1); }
            else { prenom = full; nom = ""; }
        }
        etPrenom.setText(prenom);
        etNom.setText(nom);
        etTel.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s2, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s2, int a, int b, int c) { updateCountry(); }
            @Override public void afterTextChanged(android.text.Editable e) { }
        });
        etTel.setText(sp.getString("my_tel", "+21656260456"));
        etEmail.setText(sp.getString("my_email", "gharsallimohamedamine46@gmail.com"));
        refreshQr();

        findViewById(R.id.btnSaveCard).setOnClickListener(v -> {
            String pr = etPrenom.getText().toString().trim();
            String no = etNom.getText().toString().trim();
            sp.edit()
                    .putString("my_prenom", pr)
                    .putString("my_nom", no)
                    .putString("my_name", (pr + " " + no).trim())
                    .putString("my_tel", etTel.getText().toString().trim())
                    .putString("my_email", etEmail.getText().toString().trim())
                    .apply();
            refreshQr();
            SyncManager.pushProfile(this);
            Toast.makeText(this, R.string.carte_enregistree, Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnShareCard).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT,
                    fullName() + " — " + etTel.getText().toString().trim());
            startActivity(Intent.createChooser(i, getString(R.string.partager_carte)));
        });

        nfc = NfcAdapter.getDefaultAdapter(this);
        findViewById(R.id.btnNfc).setOnClickListener(v -> armNfc());
        if (nfc == null) {
            tvNfc.setText(R.string.nfc_absent);
        } else if (!nfc.isEnabled()) {
            tvNfc.setText(R.string.nfc_off);
        } else {
            tvNfc.setText(R.string.nfc_pret);
        }
    }

    private String fullName() {
        return (etPrenom.getText().toString().trim() + " " + etNom.getText().toString().trim()).trim();
    }

    // Pays détecté automatiquement depuis l'indicatif du numéro saisi
    private void updateCountry() {
        String tel = etTel.getText().toString().trim();
        String best = null;
        String[] bestRow = null;
        if (tel.startsWith("+")) {
            for (String[] row : FormActivity.COUNTRY_DATA) {
                if (tel.startsWith(row[2]) && (best == null || row[2].length() > best.length())) {
                    best = row[2];
                    bestRow = row;
                }
            }
        }
        if (bestRow != null) {
            tvCountry.setText(FormActivity.flag(bestRow[0]) + " " + bestRow[1] + " " + bestRow[2]);
        } else {
            tvCountry.setText("");
        }
    }

    private String vCard() {
        String given = etPrenom.getText().toString().trim();
        String family = etNom.getText().toString().trim();
        String name = fullName();
        return "BEGIN:VCARD\nVERSION:3.0\nN:" + family + ";" + given + ";;;"
                + "\nFN:" + name
                + "\nTEL;TYPE=CELL:" + etTel.getText().toString().trim()
                + "\nEMAIL;TYPE=INTERNET:" + etEmail.getText().toString().trim()
                + "\nORG:FST Sidi Bouzid - SI2\nEND:VCARD";
    }

    private void refreshQr() {
        tvName.setText(fullName());
        tvPhone.setText(Contact.formatTel(etTel.getText().toString().trim()));
        updateCountry();
        try {
            android.graphics.Bitmap logo = android.graphics.BitmapFactory.decodeResource(getResources(), R.drawable.logo_app);
            String payload = etPrenom.getText().toString().trim() + "\n" + etNom.getText().toString().trim()
                    + "\n" + etTel.getText().toString().trim() + "\n" + etEmail.getText().toString().trim();
            imgQr.setImageBitmap(CircularCode.make(payload, 900, logo));
        } catch (Exception ignored) { }
    }

    private void armNfc() {
        if (nfc == null) {
            Toast.makeText(this, R.string.nfc_absent, Toast.LENGTH_LONG).show();
            return;
        }
        if (!nfc.isEnabled()) {
            Toast.makeText(this, R.string.nfc_off, Toast.LENGTH_LONG).show();
            return;
        }
        nfcArmed = true;
        tvNfc.setText(R.string.nfc_approchez);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (nfc != null) {
            PendingIntent pi = PendingIntent.getActivity(this, 0,
                    new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            nfc.enableForegroundDispatch(this, pi,
                    new IntentFilter[]{new IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED)}, null);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (nfc != null) nfc.disableForegroundDispatch(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!nfcArmed) return;
        Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG);
        if (tag == null) return;
        try {
            Ndef ndef = Ndef.get(tag);
            if (ndef == null) {
                tvNfc.setText("Ce tag ne supporte pas NDEF.");
                return;
            }
            NdefMessage msg = new NdefMessage(new NdefRecord[]{
                    NdefRecord.createMime("text/x-vcard", vCard().getBytes(StandardCharsets.UTF_8))});
            ndef.connect();
            if (ndef.isWritable()) {
                ndef.writeNdefMessage(msg);
                tvNfc.setText(R.string.nfc_ok);
                Toast.makeText(this, R.string.nfc_ok, Toast.LENGTH_SHORT).show();
            } else {
                tvNfc.setText("Tag en lecture seule.");
            }
            ndef.close();
        } catch (Exception e) {
            tvNfc.setText(R.string.nfc_echec);
        }
        nfcArmed = false;
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
