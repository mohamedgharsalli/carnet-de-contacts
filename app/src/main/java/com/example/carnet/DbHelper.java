package com.example.carnet;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DbHelper extends SQLiteOpenHelper {

    public DbHelper(Context c) { super(c, "carnet.db", null, 4); }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE contacts (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nom TEXT, prenom TEXT, tel TEXT, email TEXT, photo TEXT, cat TEXT DEFAULT 'Autre', fav INTEGER DEFAULT 0, blocked INTEGER DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int o, int n) {
        if (o < 2) db.execSQL("ALTER TABLE contacts ADD COLUMN cat TEXT DEFAULT 'Autre'");
        if (o < 3) db.execSQL("ALTER TABLE contacts ADD COLUMN fav INTEGER DEFAULT 0");
        if (o < 4) db.execSQL("ALTER TABLE contacts ADD COLUMN blocked INTEGER DEFAULT 0");
    }

    private ContentValues values(Contact c) {
        ContentValues v = new ContentValues();
        v.put("nom", c.nom); v.put("prenom", c.prenom);
        v.put("tel", c.tel); v.put("email", c.email); v.put("photo", c.photo); v.put("cat", c.cat); v.put("fav", c.fav ? 1 : 0); v.put("blocked", c.blocked ? 1 : 0);
        return v;
    }

    public long insert(Contact c) { return getWritableDatabase().insert("contacts", null, values(c)); }

    // Fusionne la liste du serveur dans le contenu local (mêmes identifiants),
    // sans effacer les contacts créés hors ligne pas encore envoyés
    public void replaceAll(List<Contact> list) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (Contact c : list) {
                ContentValues v = values(c);
                if (c.id > 0) {
                    v.put("id", c.id);
                    long r = db.update("contacts", v, "id=?", new String[]{String.valueOf(c.id)});
                    if (r == 0) db.insert("contacts", null, v);
                } else {
                    db.insert("contacts", null, v);
                }
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    public void update(Contact c) {
        getWritableDatabase().update("contacts", values(c), "id=?", new String[]{String.valueOf(c.id)});
    }

    public void setBlocked(long id, boolean blocked) {
        ContentValues v = new ContentValues();
        v.put("blocked", blocked ? 1 : 0);
        getWritableDatabase().update("contacts", v, "id=?", new String[]{String.valueOf(id)});
    }

    public List<Contact> getBlocked() {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,nom,prenom,tel,email,photo,cat,fav,blocked FROM contacts WHERE blocked=1 ORDER BY nom COLLATE NOCASE, prenom COLLATE NOCASE", null);
        List<Contact> list = new ArrayList<>();
        while (c.moveToNext()) list.add(fromCursor(c));
        c.close();
        return list;
    }

    public void setFav(long id, boolean fav) {
        ContentValues v = new ContentValues();
        v.put("fav", fav ? 1 : 0);
        getWritableDatabase().update("contacts", v, "id=?", new String[]{String.valueOf(id)});
    }

    // Retourne le contact ayant déjà ce numéro (autre que excludeId), ou null
    public Contact findByTel(String tel, long excludeId) {
        String digits = tel.replaceAll("[^0-9]", "");
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,nom,prenom,tel,email,photo,cat,fav,blocked FROM contacts WHERE id<>?",
                new String[]{String.valueOf(excludeId)});
        Contact res = null;
        while (c.moveToNext()) {
            if (c.getString(3).replaceAll("[^0-9]", "").equals(digits)) { res = fromCursor(c); break; }
        }
        c.close();
        return res;
    }

    public void delete(long id) {
        getWritableDatabase().delete("contacts", "id=?", new String[]{String.valueOf(id)});
    }

    public int count() {
        Cursor cur = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM contacts WHERE blocked=0", null);
        cur.moveToFirst();
        int n = cur.getInt(0);
        cur.close();
        return n;
    }

    private Contact fromCursor(Cursor c) {
        Contact ct = new Contact(c.getLong(0), c.getString(1), c.getString(2),
                c.getString(3), c.getString(4), c.getString(5),
                c.getColumnCount() > 6 ? c.getString(6) : "Autre");
        ct.fav = c.getColumnCount() > 7 && c.getInt(7) == 1;
        ct.blocked = c.getColumnCount() > 8 && c.getInt(8) == 1;
        return ct;
    }

    public Contact get(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,nom,prenom,tel,email,photo,cat,fav,blocked FROM contacts WHERE id=?",
                new String[]{String.valueOf(id)});
        Contact res = c.moveToFirst() ? fromCursor(c) : null;
        c.close();
        return res;
    }

    public List<Contact> getAll(String query, boolean asc) { return getAll(query, asc, "Tous"); }

    public List<Contact> getAll(String query, boolean asc, String cat) {
        String like = "%" + query + "%";
        boolean all = cat == null || cat.equals("Tous");
        boolean favOnly = "Favoris".equals(cat);
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,nom,prenom,tel,email,photo,cat,fav,blocked FROM contacts " +
                "WHERE blocked=0 AND (nom LIKE ? OR prenom LIKE ? OR tel LIKE ?) " +
                (favOnly ? "AND fav=1 " : (all ? "" : "AND cat=? ")) +
                "ORDER BY nom COLLATE NOCASE " + (asc ? "ASC" : "DESC") + ", prenom COLLATE NOCASE",
                (all || favOnly) ? new String[]{like, like, like} : new String[]{like, like, like, cat});
        List<Contact> list = new ArrayList<>();
        while (c.moveToNext()) list.add(fromCursor(c));
        c.close();
        return list;
    }
}
