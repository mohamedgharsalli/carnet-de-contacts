package com.example.carnet;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Session Firebase + synchronisation des contacts (SQLite reste le cache local)
public class SyncManager {

    private static final ExecutorService EX = Executors.newSingleThreadExecutor();

    public interface Cb {
        void ok(AuthClient.Session s);
        void err(String code);
    }

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE);
    }

    public static void saveSession(Context ctx, AuthClient.Session s) {
        sp(ctx).edit()
                .putString("fb_uid", s.uid)
                .putString("fb_idtoken", s.idToken)
                .putString("fb_refresh", s.refreshToken)
                .putString("fb_email", s.email)
                .putLong("fb_time", System.currentTimeMillis())
                .apply();
    }

    public static AuthClient.Session cachedSession(Context ctx) {
        SharedPreferences p = sp(ctx);
        String uid = p.getString("fb_uid", "");
        if (uid.isEmpty()) return null;
        AuthClient.Session s = new AuthClient.Session();
        s.uid = uid;
        s.idToken = p.getString("fb_idtoken", "");
        s.refreshToken = p.getString("fb_refresh", "");
        s.email = p.getString("fb_email", "");
        return s;
    }

    // Session valide (rafraîchie si le jeton a plus de 50 minutes)
    public static void session(Context ctx, Cb cb) {
        AuthClient.Session s = cachedSession(ctx);
        if (s == null) { cb.err("NO_SESSION"); return; }
        long age = System.currentTimeMillis() - sp(ctx).getLong("fb_time", 0);
        if (age < 50L * 60 * 1000) { cb.ok(s); return; }
        EX.execute(() -> {
            try {
                AuthClient.Session fresh = AuthClient.refresh(s.refreshToken);
                fresh.email = s.email;
                saveSession(ctx, fresh);
                cb.ok(fresh);
            } catch (Exception e) {
                cb.err(e instanceof AuthClient.AuthException ? ((AuthClient.AuthException) e).code : "NETWORK");
            }
        });
    }

    public static void pushContact(Context ctx, Contact c) {
        session(ctx, new Cb() {
            public void ok(AuthClient.Session s) {
                EX.execute(() -> { try { AuthClient.saveContact(s, c); } catch (Exception ignored) { } });
            }
            public void err(String code) { }
        });
    }

    public static void pushDelete(Context ctx, long id) {
        session(ctx, new Cb() {
            public void ok(AuthClient.Session s) {
                EX.execute(() -> { try { AuthClient.deleteContact(s, id); } catch (Exception ignored) { } });
            }
            public void err(String code) { }
        });
    }

    public static void pushProfile(Context ctx) {
        SharedPreferences p = sp(ctx);
        String prenom = p.getString("my_prenom", "");
        String nom = p.getString("my_nom", "");
        String tel = p.getString("my_tel", "");
        String email = p.getString("my_email", "");
        session(ctx, new Cb() {
            public void ok(AuthClient.Session s) {
                EX.execute(() -> {
                    try {
                        AuthClient.saveProfile(s, prenom, nom, tel, email);
                        // Répertoire de recherche intelligente : à jour si le partage est activé
                        if (p.getBoolean("share_name", false)) AuthClient.directoryPut(s, prenom, nom, tel);
                    } catch (Exception ignored) { }
                });
            }
            public void err(String code) { }
        });
    }

    // Télécharge les contacts du serveur vers SQLite, puis appelle done (sur le fil d'arrière-plan)
    public static void pullContacts(Context ctx, Runnable done) {
        if (AuthClient.TEST_MODE) { if (done != null) done.run(); return; }
        session(ctx, new Cb() {
            public void ok(AuthClient.Session s) {
                EX.execute(() -> {
                    try {
                        List<Contact> remote = AuthClient.loadContacts(s);
                        DbHelper db = new DbHelper(ctx);
                        db.replaceAll(remote);
                        java.util.Set<Long> remoteIds = new java.util.HashSet<>();
                        for (Contact c : remote) remoteIds.add(c.id);
                        for (Contact c : db.getAll("", true)) {
                            if (!remoteIds.contains(c.id)) AuthClient.saveContact(s, c);
                        }
                    } catch (Exception ignored) { }
                    if (done != null) done.run();
                });
            }
            public void err(String code) { if (done != null) done.run(); }
        });
    }

    // Envoie tous les contacts locaux au serveur (premier enregistrement)
    public static void pushAllContacts(Context ctx) {
        session(ctx, new Cb() {
            public void ok(AuthClient.Session s) {
                EX.execute(() -> {
                    try {
                        for (Contact c : new DbHelper(ctx).getAll("", true)) {
                            AuthClient.saveContact(s, c);
                        }
                    } catch (Exception ignored) { }
                });
            }
            public void err(String code) { }
        });
    }

    public static void signOut(Context ctx) {
        sp(ctx).edit()
                .remove("fb_uid").remove("fb_idtoken").remove("fb_refresh")
                .remove("fb_email").remove("fb_time")
                .putBoolean("onboarded", false)
                .apply();
    }
}
