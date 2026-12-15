package com.example.carnet;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class DetailsActivity extends AppCompatActivity {

    private DbHelper db;
    private Contact contact;
    private long id;
    private TextView tvInitials, tvName, tvTel, tvEmail;
    private ImageView imgPhoto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);
        findViewById(R.id.retour).setOnClickListener(v -> finish());
        setTitle(R.string.details);

        db = new DbHelper(this);
        id = getIntent().getLongExtra("id", -1);
        tvInitials = findViewById(R.id.dInitials);
        imgPhoto = findViewById(R.id.dPhoto);
        tvName = findViewById(R.id.dName);
        tvTel = findViewById(R.id.dTel);
        tvEmail = findViewById(R.id.dEmail);

        // Intents implicites
        findViewById(R.id.btnCall).setOnClickListener(v ->
                launch(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + contact.tel))));
        findViewById(R.id.btnSms).setOnClickListener(v ->
                launch(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + contact.tel))));
        findViewById(R.id.btnMail).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
            i.putExtra(Intent.EXTRA_EMAIL, new String[]{contact.email});
            launch(i);
        });

        findViewById(R.id.btnFav).setOnClickListener(v -> {
            contact.fav = !contact.fav;
            db.setFav(id, contact.fav);
            SyncManager.pushContact(this, contact);
            updateFavButton();
        });
        findViewById(R.id.btnQr).setOnClickListener(v -> showQr());

        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent i = new Intent(this, FormActivity.class);
            i.putExtra("id", id);
            startActivity(i);
        });
        findViewById(R.id.btnBlock).setOnClickListener(v -> {
            boolean nowBlocked = !contact.blocked;
            db.setBlocked(contact.id, nowBlocked);
            contact.blocked = nowBlocked;
            SyncManager.pushContact(this, contact);
            Toast.makeText(this, nowBlocked ? R.string.bloque_ok : R.string.debloque_ok, Toast.LENGTH_SHORT).show();
            refreshBlockButton();
        });

        findViewById(R.id.btnDelete).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.supprimer_titre)
                        .setMessage(getString(R.string.supprimer_msg, contact.fullName()))
                        .setPositiveButton("Supprimer", (d, w) -> {
                            db.delete(id);
                            SyncManager.pushDelete(this, id);
                            Toast.makeText(this, R.string.contact_supprime, Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .setNegativeButton("Annuler", null)
                        .show());
    }

    private void updateFavButton() {
        refreshBlockButton();
        ((android.widget.Button) findViewById(R.id.btnFav))
                .setText(getString(R.string.favori).replace("☆", contact != null && contact.fav ? "★" : "☆"));
    }

    private String vCard() {
        return "BEGIN:VCARD\nVERSION:3.0\nN:" + contact.nom + ";" + contact.prenom + ";;;"
                + "\nFN:" + contact.fullName()
                + "\nTEL;TYPE=CELL:" + contact.tel
                + (contact.email == null || contact.email.isEmpty() ? "" : "\nEMAIL;TYPE=INTERNET:" + contact.email)
                + "\nEND:VCARD";
    }

    private void refreshBlockButton() {
        ((android.widget.Button) findViewById(R.id.btnBlock))
                .setText(contact.blocked ? R.string.debloquer : R.string.bloquer);
    }

    private void showQr() {
        try {
            android.graphics.Bitmap logo = android.graphics.BitmapFactory.decodeResource(getResources(), R.drawable.logo_app);
            String payload = contact.prenom + "\n" + contact.nom + "\n" + contact.tel + "\n"
                    + (contact.email == null ? "" : contact.email);
            android.graphics.Bitmap bmp = CircularCode.make(payload, 900, logo);
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(bmp);
            iv.setPadding(24, 24, 24, 24);
            new AlertDialog.Builder(this)
                    .setTitle(contact.fullName())
                    .setView(iv)
                    .setPositiveButton(R.string.partager, (d, x) -> {
                        Intent i = new Intent(Intent.ACTION_SEND);
                        i.setType("text/plain");
                        i.putExtra(Intent.EXTRA_TEXT, contact.fullName() + " — " + contact.tel);
                        startActivity(Intent.createChooser(i, getString(R.string.partager_contact)));
                    })
                    .setNegativeButton(R.string.fermer, null)
                    .show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.qr_indisponible, Toast.LENGTH_SHORT).show();
        }
    }

    private void launch(Intent i) {
        try { startActivity(i); }
        catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.aucune_app, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        contact = db.get(id);
        if (contact == null) { finish(); return; }
        tvInitials.setText(contact.initials());
        tvName.setText(contact.fullName());
        ((TextView) findViewById(R.id.dCat)).setText(contact.cat.equals("Famille") ? getString(R.string.cat_famille)
                : contact.cat.equals("Amis") ? getString(R.string.cat_amis)
                : contact.cat.equals("Travail") ? getString(R.string.cat_travail) : getString(R.string.cat_autre));
        updateFavButton();
        tvTel.setText(Contact.formatTel(contact.tel));
        String op = OperatorDetector.detect(contact.tel);
        String country = OperatorDetector.countryOf(contact.tel);
        TextView tvOp = findViewById(R.id.dOperator);
        if (op != null) tvOp.setText(op + "  ·  " + getString(R.string.operateur_note));
        else if (country != null) tvOp.setText(country);
        else tvOp.setText("—");
        boolean hasEmail = contact.email != null && !contact.email.trim().isEmpty();
        tvEmail.setText(contact.email);
        tvEmail.setVisibility(hasEmail ? View.VISIBLE : View.GONE);
        findViewById(R.id.lblEmail).setVisibility(hasEmail ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnMail).setVisibility(hasEmail ? View.VISIBLE : View.GONE);
        imgPhoto.setVisibility(View.GONE);
        tvInitials.setVisibility(View.VISIBLE);
        if (contact.photo != null && !contact.photo.isEmpty()) {
            try {
                imgPhoto.setImageURI(Uri.parse(contact.photo));
                imgPhoto.setVisibility(View.VISIBLE);
                tvInitials.setVisibility(View.GONE);
            } catch (Exception ignored) { }
        }
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
