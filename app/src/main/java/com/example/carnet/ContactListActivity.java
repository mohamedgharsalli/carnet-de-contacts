package com.example.carnet;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ImageView;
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

public class ContactListActivity extends AppCompatActivity {

    private static final int MENU_EDIT = 1, MENU_DELETE = 2, MENU_BLOCK = 3;

    private ListView listView;
    private EditText etSearch;
    private TextView tvCount, tvEmpty;
    private DbHelper db;
    private List<Contact> contacts = new ArrayList<>();
    private final List<Map<String, String>> data = new ArrayList<>();
    private final List<String> keys = new ArrayList<>();
    private SimpleAdapter adapter;
    private int loadGen = 0;
    private String lastSig = "";
    private String catFilter = "Tous";
    private static final String[] CATS = {"Tous", "★ Favoris", "Famille", "Amis", "Travail", "Autre"};

    private String catLabel(String cat) {
        switch (cat) {
            case "Tous": return getString(R.string.tous);
            case "★ Favoris": return getString(R.string.favoris);
            case "Famille": return getString(R.string.cat_famille);
            case "Amis": return getString(R.string.cat_amis);
            case "Travail": return getString(R.string.cat_travail);
            default: return getString(R.string.cat_autre);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        findViewById(R.id.retour).setOnClickListener(v -> finish());
        setTitle(R.string.liste_contacts);

        db = new DbHelper(this);
        listView = findViewById(R.id.listView);
        etSearch = findViewById(R.id.etSearch);
        tvCount = findViewById(R.id.tvListCount);
        tvEmpty = findViewById(R.id.tvEmpty);

        listView.setEmptyView(tvEmpty);
        registerForContextMenu(listView); // appui long -> menu contextuel
        buildIndexBar();
        findViewById(R.id.btnAddList).setOnClickListener(v ->
                startActivity(new Intent(this, FormActivity.class)));
        buildChips();

        listView.setOnItemClickListener((p, v, pos, id) -> {
            Intent i = new Intent(this, DetailsActivity.class);
            i.putExtra("id", contacts.get(pos).id);
            startActivity(i);
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { load(); smartSearch(s.toString()); }
            public void afterTextChanged(Editable s) { }
        });
    }




    private final android.os.Handler smartHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable smartTask;

    // Recherche intelligente : si la requête est un numéro inconnu, on demande
    // au répertoire du serveur le nom partagé par son propriétaire (opt-in).
    private void smartSearch(String query) {
        View card = findViewById(R.id.smartCard);
        if (card == null) return;
        if (smartTask != null) smartHandler.removeCallbacks(smartTask);
        String digits = query.replaceAll("[^0-9]", "");
        if (digits.length() < 8 || !contacts.isEmpty()) { card.setVisibility(View.GONE); return; }
        final String num = digits.startsWith("216") ? digits : "216" + digits;
        smartTask = () -> new Thread(() -> {
            try {
                String[] found = AuthClient.directoryGet(this, num);
                runOnUiThread(() -> {
                    if (found == null) { card.setVisibility(View.GONE); return; }
                    ((android.widget.TextView) findViewById(R.id.tvSmartName)).setText(found[0] + " " + found[1]);
                    ((android.widget.TextView) findViewById(R.id.tvSmartNum)).setText("+" + num);
                    card.setVisibility(View.VISIBLE);
                    findViewById(R.id.btnSmartAdd).setOnClickListener(v -> {
                        Intent i = new Intent(this, FormActivity.class);
                        i.putExtra("scan_prenom", found[0]);
                        i.putExtra("scan_nom", found[1]);
                        i.putExtra("scan_tel", "+" + num);
                        i.putExtra("scan_email", "");
                        startActivity(i);
                    });
                });
            } catch (Exception e) {
                runOnUiThread(() -> card.setVisibility(View.GONE));
            }
        }).start();
        smartHandler.postDelayed(smartTask, 600);
    }

    @Override
    protected void onResume() {
        super.onResume();
        SyncManager.pullContacts(this, () -> runOnUiThread(this::load));
        load();
    }

    // Filtres par catégorie : Tous / Famille / Amis / Travail / Autre
    private void buildChips() {
        android.widget.LinearLayout row = findViewById(R.id.chipsRow);
        row.removeAllViews();
        for (String cat : CATS) {
            TextView chip = new TextView(this);
            chip.setText(catLabel(cat));
            chip.setTextSize(13);
            chip.setPadding(28, 12, 28, 12);
            android.widget.LinearLayout.LayoutParams lp =
                    new android.widget.LinearLayout.LayoutParams(
                            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(16);
            chip.setLayoutParams(lp);
            boolean selected = cat.equals(catFilter);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            bg.setCornerRadius(40f);
            bg.setColor(selected ? 0xFF159A8C : 0xFFE8EEF4);
            chip.setBackground(bg);
            chip.setTextColor(selected ? 0xFFFFFFFF : 0xFF0B3C6C);
            chip.setOnClickListener(v -> { catFilter = cat; buildChips(); load(); });
            row.addView(chip);
        }
    }

    // Clé de tri : nom sans symboles de tête, accents pliés (Ñ→N), minuscules.
    static String sortKey(String name) {
        if (name == null) return "";
        String n = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
        int i = 0;
        while (i < n.length() && !Character.isLetterOrDigit(n.charAt(i))) i++;
        return n.substring(i);
    }

    // Compartiment : première lettre latine pliée A-Z, sinon '#' (arabe, chiffres, symboles)
    static char bucketOf(String name) {
        String k = sortKey(name);
        if (k.isEmpty()) return '#';
        char up = Character.toUpperCase(k.charAt(0));
        return (up >= 'A' && up <= 'Z') ? up : '#';
    }

    // Barre latérale A→Z puis '#' : toucher défile jusqu'au premier contact du compartiment
    private void buildIndexBar() {
        android.widget.LinearLayout bar = findViewById(R.id.indexBar);
        String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#";
        for (int k = 0; k < letters.length(); k++) {
            final char letter = letters.charAt(k);
            TextView t = new TextView(this);
            t.setText(String.valueOf(letter));
            t.setTextSize(9);
            t.setGravity(android.view.Gravity.CENTER);
            t.setTextColor(getResources().getColor(R.color.teal, getTheme()));
            t.setPadding(0, 1, 0, 1);
            t.setOnClickListener(v -> scrollToLetter(letter));
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            bar.addView(t, lp);
        }
    }

    private void scrollToLetter(char letter) {
        for (int i = 0; i < contacts.size(); i++) {
            String k = i < keys.size() ? keys.get(i) : sortKey(contacts.get(i).fullName());
            char up = k.isEmpty() ? '#' : Character.toUpperCase(k.charAt(0));
            char b = (up >= 'A' && up <= 'Z') ? up : '#';
            if (b == letter) {
                listView.setSelection(i);
                return;
            }
        }
    }

    private static int bucketRank(String k) {
        if (k == null || k.isEmpty()) return 1;
        char up = Character.toUpperCase(k.charAt(0));
        return (up >= 'A' && up <= 'Z') ? 0 : 1;
    }

    private void load() {
        final boolean asc = getSharedPreferences("prefs", MODE_PRIVATE)
                .getString("sort", "asc").equals("asc");
        final String query = etSearch.getText().toString().trim();
        final String cat = catFilter.replace("★ ", "");
        final int gen = ++loadGen;
        new Thread(() -> {
            List<Contact> loaded = db.getAll(query, asc, cat);
            final java.util.Map<Contact, String> keyOf = new java.util.IdentityHashMap<>();
            for (Contact c : loaded) keyOf.put(c, sortKey(c.fullName()));
            java.util.Collections.sort(loaded, (a, b) -> {
                String ka = keyOf.get(a), kb = keyOf.get(b);
                int ba = bucketRank(ka);
                int bb = bucketRank(kb);
                if (ba != bb) return asc ? ba - bb : bb - ba;
                int cmp = ka.compareTo(kb);
                return asc ? cmp : -cmp;
            });
            List<Map<String, String>> rows = new ArrayList<>();
            List<String> newKeys = new ArrayList<>();
            long sig = loaded.size();
            for (Contact c : loaded) {
                Map<String, String> m = new HashMap<>();
                m.put("initials", c.initials());
                m.put("name", c.fullName());
                m.put("tel", Contact.formatTel(c.tel));
                m.put("photo", c.photo == null ? "" : c.photo);
                m.put("fav", c.fav ? "★" : "☆");
                rows.add(m);
                newKeys.add(keyOf.get(c));
                sig = sig * 31 + c.id * 2 + (c.fav ? 1 : 0);
            }
            final String sigStr = query + "|" + cat + "|" + asc + "|" + sig;
            runOnUiThread(() -> {
                if (gen != loadGen || isFinishing()) return;
                if (sigStr.equals(lastSig) && adapter != null) return;
                lastSig = sigStr;
                contacts = loaded;
                data.clear();
                data.addAll(rows);
                keys.clear();
                keys.addAll(newKeys);
                showList(asc);
            });
        }).start();
    }

    private void showList(boolean asc) {
        if (adapter != null) {
            adapter.notifyDataSetChanged();
            tvCount.setText(getString(R.string.contacts_n, contacts.size()));
            ((TextView) findViewById(R.id.tvSort)).setText(getString(R.string.tri_label, asc ? "A → Z" : "Z → A"));
            return;
        }
        SimpleAdapter binderAdapter = new SimpleAdapter(this, data, R.layout.item_contact,
                new String[]{"initials", "name", "tel", "photo", "fav"},
                new int[]{R.id.tvInitials, R.id.tvName, R.id.tvTel, R.id.imgPhoto, R.id.tvFav});
        binderAdapter.setViewBinder((view, value, text) -> {
            if (view.getId() == R.id.tvInitials) {
                String ini = value == null ? "?" : value.toString();
                ((TextView) view).setText(ini);
                int[] palette = {0xFF0B3C6C, 0xFF159A8C, 0xFF7A5FD0, 0xFFD6455A,
                        0xFFE08A00, 0xFF2E7D32, 0xFF6A4C93, 0xFF00838F, 0xFFAD1457, 0xFF455A64};
                int idx = Math.abs(ini.hashCode()) % palette.length;
                android.graphics.drawable.GradientDrawable d =
                        new android.graphics.drawable.GradientDrawable();
                d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                d.setColor(palette[idx]);
                view.setBackground(d);
                return true;
            }
            if (view.getId() == R.id.imgPhoto) {
                String s = value == null ? "" : value.toString();
                View initials = ((View) view.getParent()).findViewById(R.id.tvInitials);
                if (s.isEmpty()) {
                    view.setVisibility(View.GONE);
                    initials.setVisibility(View.VISIBLE);
                } else {
                    try {
                        ((ImageView) view).setImageURI(Uri.parse(s));
                        view.setVisibility(View.VISIBLE);
                        initials.setVisibility(View.GONE);
                    } catch (Exception e) {
                        view.setVisibility(View.GONE);
                        initials.setVisibility(View.VISIBLE);
                    }
                }
                return true;
            }
            return false;
        });
        adapter = new SimpleAdapter(this, data, R.layout.item_contact,
                new String[]{"initials", "name", "tel", "photo", "fav"},
                new int[]{R.id.tvInitials, R.id.tvName, R.id.tvTel, R.id.imgPhoto, R.id.tvFav}) {
            @Override
            public View getView(int pos, View convertView, android.view.ViewGroup parent) {
                View v = super.getView(pos, convertView, parent);
                View dots = v.findViewById(R.id.tvMenu);
                dots.setOnClickListener(x -> listView.showContextMenuForChild(v));
                View star = v.findViewById(R.id.tvFav);
                star.setOnClickListener(x -> {
                    Contact c = contacts.get(pos);
                    c.fav = !c.fav;
                    db.setFav(c.id, c.fav);
                    SyncManager.pushContact(ContactListActivity.this, c);
                    ((TextView) star).setText(c.fav ? "★" : "☆");
                    if (catFilter.contains("Favoris") && !c.fav) load();
                });
                return v;
            }
        };
        adapter.setViewBinder(binderAdapter.getViewBinder());
        listView.setAdapter(adapter);
        tvCount.setText(getString(R.string.contacts_n, contacts.size()));
        ((TextView) findViewById(R.id.tvSort)).setText(getString(R.string.tri_label, asc ? "A → Z" : "Z → A"));
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo info) {
        super.onCreateContextMenu(menu, v, info);
        int pos = ((AdapterView.AdapterContextMenuInfo) info).position;
        menu.setHeaderTitle(contacts.get(pos).fullName());
        menu.add(0, MENU_EDIT, 0, R.string.modifier);
        menu.add(0, MENU_DELETE, 1, R.string.supprimer);
        menu.add(0, MENU_BLOCK, 2, R.string.bloquer);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info =
                (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        final Contact c = contacts.get(info.position);
        if (item.getItemId() == MENU_EDIT) {
            Intent i = new Intent(this, FormActivity.class);
            i.putExtra("id", c.id);
            startActivity(i);
        } else if (item.getItemId() == MENU_BLOCK) {
            db.setBlocked(c.id, true);
            Contact u = db.get(c.id);
            if (u != null) SyncManager.pushContact(this, u);
            Toast.makeText(this, R.string.bloque_ok, Toast.LENGTH_SHORT).show();
            load();
        } else if (item.getItemId() == MENU_DELETE) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.supprimer_titre)
                    .setMessage(getString(R.string.supprimer_msg, c.fullName()))
                    .setPositiveButton("Supprimer", (d, w) -> {
                        db.delete(c.id);
                        SyncManager.pushDelete(ContactListActivity.this, c.id);
                        Toast.makeText(this, R.string.contact_supprime, Toast.LENGTH_SHORT).show();
                        load();
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        }
        return true;
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
