package com.example.carnet;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Liste des numéros bloqués : débloquer ou supprimer définitivement.
public class BlockedActivity extends AppCompatActivity {

    private DbHelper db;
    private List<Contact> blocked = new ArrayList<>();
    private ListView listView;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blocked);
        setTitle(R.string.numeros_bloques);
        findViewById(R.id.retour).setOnClickListener(v -> finish());
        db = new DbHelper(this);
        listView = findViewById(R.id.listBlocked);
        tvEmpty = findViewById(R.id.tvBlockedEmpty);
        listView.setEmptyView(tvEmpty);
        listView.setOnItemClickListener((p, v, pos, id) -> showActions(blocked.get(pos)));
        load();
    }

    private void load() {
        blocked = db.getBlocked();
        List<Map<String, String>> rows = new ArrayList<>();
        for (Contact c : blocked) {
            Map<String, String> m = new HashMap<>();
            m.put("name", c.fullName());
            m.put("tel", Contact.formatTel(c.tel));
            m.put("ini", c.initials());
            rows.add(m);
        }
        SimpleAdapter ad = new SimpleAdapter(this, rows, R.layout.item_blocked,
                new String[]{"name", "tel", "ini"},
                new int[]{R.id.bName, R.id.bTel, R.id.bIni});
        listView.setAdapter(ad);
        tvEmpty.setVisibility(blocked.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showActions(Contact c) {
        new AlertDialog.Builder(this)
                .setTitle(c.fullName())
                .setMessage(Contact.formatTel(c.tel))
                .setPositiveButton(R.string.debloquer, (d, w) -> {
                    db.setBlocked(c.id, false);
                    Contact u = db.get(c.id);
                    if (u != null) SyncManager.pushContact(this, u);
                    Toast.makeText(this, R.string.debloque_ok, Toast.LENGTH_SHORT).show();
                    load();
                })
                .setNegativeButton(R.string.supprimer, (d, w) -> {
                    db.delete(c.id);
                    SyncManager.pushDelete(this, c.id);
                    Toast.makeText(this, R.string.supprime_ok, Toast.LENGTH_SHORT).show();
                    load();
                })
                .setNeutralButton(R.string.annuler, null)
                .show();
    }
}
