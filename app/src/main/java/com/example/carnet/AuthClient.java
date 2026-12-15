package com.example.carnet;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// Serveur Firebase (Auth + Firestore) via les API REST officielles.
// Aucune bibliothèque supplémentaire : HttpURLConnection + org.json.
public class AuthClient {

    public static final String API_KEY = "AIzaSyCaO0bQ3IpNWscenhCOvT-arMsZXrFZw7E";
    public static final String PROJECT_ID = "carnet-de-contacts-31d80";

    private static final String AUTH = "https://identitytoolkit.googleapis.com/v1/accounts:";
    private static final String TOKEN = "https://securetoken.googleapis.com/v1/token?key=";
    private static final String FS = "https://firestore.googleapis.com/v1/projects/";

    // Mode test (Robolectric) : jamais activé dans l'application livrée
    public static boolean TEST_MODE = false;

    private static Session fake(String email) {
        Session s = new Session();
        s.uid = "test-uid"; s.idToken = "test"; s.refreshToken = "test"; s.email = email;
        return s;
    }

    public static class Session {
        public String uid, idToken, refreshToken, email;
        public boolean isNew;
    }

    public static class AuthException extends Exception {
        public final String code;
        AuthException(String code) { super(code); this.code = code; }
    }

    private static JSONObject post(String url, JSONObject body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type", "application/json");
        c.setDoOutput(true);
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        try (OutputStream os = c.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        int code = c.getResponseCode();
        BufferedReader r = new BufferedReader(new InputStreamReader(
                code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        JSONObject json = new JSONObject(sb.toString());
        if (code < 200 || code >= 300) {
            String err = json.optJSONObject("error") != null
                    ? json.getJSONObject("error").optString("message", "ERROR") : "HTTP_" + code;
            throw new AuthException(err);
        }
        return json;
    }

    private static Session toSession(JSONObject j) {
        Session s = new Session();
        s.uid = j.optString("localId");
        s.idToken = j.optString("idToken");
        s.refreshToken = j.optString("refreshToken");
        s.email = j.optString("email");
        s.isNew = j.optBoolean("isNewUser", false);
        return s;
    }

    public static Session signUp(String email, String password) throws Exception {
        if (TEST_MODE) return fake(email);
        JSONObject b = new JSONObject();
        b.put("email", email);
        b.put("password", password);
        b.put("returnSecureToken", true);
        return toSession(post(AUTH + "signUp?key=" + API_KEY, b));
    }

    public static Session signIn(String email, String password) throws Exception {
        if (TEST_MODE) return fake(email);
        JSONObject b = new JSONObject();
        b.put("email", email);
        b.put("password", password);
        b.put("returnSecureToken", true);
        return toSession(post(AUTH + "signInWithPassword?key=" + API_KEY, b));
    }

    // Lien de connexion par e-mail (sans mot de passe) : Firebase envoie un lien à l'adresse
    public static void sendSignInLink(String email) throws Exception {
        if (TEST_MODE) return;
        JSONObject b = new JSONObject();
        b.put("requestType", "EMAIL_SIGNIN");
        b.put("email", email);
        b.put("continueUrl", "https://" + PROJECT_ID + ".firebaseapp.com/__/auth/links");
        b.put("canHandleCodeInApp", true);
        b.put("androidPackageName", "com.example.carnet");
        b.put("androidMinimumVersion", "24");
        post(AUTH + "sendOobCode?key=" + API_KEY, b);
    }

    public static Session signInWithEmailLink(String email, String oobCode) throws Exception {
        if (TEST_MODE) return fake(email);
        JSONObject b = new JSONObject();
        b.put("email", email);
        b.put("oobCode", oobCode);
        return toSession(post(AUTH + "signInWithEmailLink?key=" + API_KEY, b));
    }

    public static Session signInWithGoogle(String googleIdToken) throws Exception {
        if (TEST_MODE) return fake("test@gmail.com");
        JSONObject b = new JSONObject();
        b.put("postBody", "id_token=" + googleIdToken + "&providerId=google.com");
        b.put("requestUri", "http://localhost");
        b.put("returnIdpCredential", true);
        b.put("returnSecureToken", true);
        return toSession(post(AUTH + "signInWithIdp?key=" + API_KEY, b));
    }

    public static void deleteAccount(String idToken) {
        try {
            JSONObject b = new JSONObject();
            b.put("idToken", idToken);
            post(AUTH + "delete?key=" + API_KEY, b);
        } catch (Exception ignored) { }
    }

    public static Session refresh(String refreshToken) throws Exception {
        if (TEST_MODE) return fake("");
        JSONObject b = new JSONObject();
        b.put("grant_type", "refresh_token");
        b.put("refresh_token", refreshToken);
        JSONObject j = post(TOKEN + API_KEY, b);
        Session s = new Session();
        s.uid = j.optString("user_id");
        s.idToken = j.optString("id_token");
        s.refreshToken = j.optString("refresh_token");
        return s;
    }

    // ---------- Répertoire public (recherche intelligente, opt-in) ----------

    public static String digitsOnly(String tel) {
        String d = tel == null ? "" : tel.replaceAll("[^0-9]", "");
        return d.startsWith("216") ? d : "216" + d;
    }

    public static void directoryPut(Session s, String prenom, String nom, String tel) throws Exception {
        if (TEST_MODE) return;
        fsRequest("PATCH", fsBase() + "/directory/" + digitsOnly(tel), s.idToken,
                fields("prenom", prenom, "nom", nom, "uid", s.uid));
    }

    public static void directoryDelete(Session s, String tel) {
        if (TEST_MODE) return;
        try { fsRequest("DELETE", fsBase() + "/directory/" + digitsOnly(tel), s.idToken, null); } catch (Exception ignored) { }
    }

    // Retourne {prenom, nom} si le propriétaire partage son nom, sinon null.
    public static String[] directoryGet(android.content.Context ctx, String digits) throws Exception {
        if (TEST_MODE) return digits.endsWith("56260456") ? new String[]{"Mohamed Amine", "Gharsalli"} : null;
        Session s = SyncManager.cachedSession(ctx);
        if (s == null) return null;
        try {
            JSONObject doc = fsRequest("GET", fsBase() + "/directory/" + digits, s.idToken, null);
            if (doc == null || doc.optJSONObject("fields") == null) return null;
            return new String[]{str(doc, "prenom"), str(doc, "nom")};
        } catch (AuthException e) {
            if ("FS_404".equals(e.code)) return null;
            throw e;
        }
    }

    // ---------- Firestore ----------

    private static String fsBase() {
        return FS + PROJECT_ID + "/databases/(default)/documents";
    }

    private static JSONObject fsRequest(String method, String url, String idToken, JSONObject body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setRequestProperty("Authorization", "Bearer " + idToken);
        c.setRequestProperty("Content-Type", "application/json");
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        if (body != null) {
            c.setDoOutput(true);
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        int code = c.getResponseCode();
        if (code == 404) return null;
        BufferedReader r = new BufferedReader(new InputStreamReader(
                code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        if (code < 200 || code >= 300) throw new AuthException("FS_" + code);
        return sb.length() == 0 ? new JSONObject() : new JSONObject(sb.toString());
    }

    private static JSONObject fields(String... kv) throws Exception {
        JSONObject f = new JSONObject();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            JSONObject v = new JSONObject();
            v.put("stringValue", kv[i + 1] == null ? "" : kv[i + 1]);
            f.put(kv[i], v);
        }
        JSONObject doc = new JSONObject();
        doc.put("fields", f);
        return doc;
    }

    private static String str(JSONObject doc, String key) {
        if (doc == null) return "";
        JSONObject f = doc.optJSONObject("fields");
        if (f == null) return "";
        JSONObject v = f.optJSONObject(key);
        return v == null ? "" : v.optString("stringValue", "");
    }

    public static void saveProfile(Session s, String prenom, String nom, String tel, String email) throws Exception {
        if (TEST_MODE) return;
        fsRequest("PATCH", fsBase() + "/users/" + s.uid, s.idToken,
                fields("prenom", prenom, "nom", nom, "tel", tel, "email", email));
    }

    // Retourne [prenom, nom, tel, email] ou null si aucun profil
    public static String[] loadProfile(Session s) throws Exception {
        if (TEST_MODE) return null;
        JSONObject doc = fsRequest("GET", fsBase() + "/users/" + s.uid, s.idToken, null);
        if (doc == null) return null;
        return new String[]{str(doc, "prenom"), str(doc, "nom"), str(doc, "tel"), str(doc, "email")};
    }

    public static void saveContact(Session s, Contact c) throws Exception {
        if (TEST_MODE) return;
        JSONObject doc = fields("nom", c.nom, "prenom", c.prenom, "tel", c.tel,
                "email", c.email, "cat", c.cat, "fav", c.fav ? "1" : "0", "blocked", c.blocked ? "1" : "0", "photo", c.photo == null ? "" : c.photo);
        fsRequest("PATCH", fsBase() + "/users/" + s.uid + "/contacts/" + c.id, s.idToken, doc);
    }

    public static void deleteContact(Session s, long id) throws Exception {
        if (TEST_MODE) return;
        fsRequest("DELETE", fsBase() + "/users/" + s.uid + "/contacts/" + id, s.idToken, null);
    }

    public static List<Contact> loadContacts(Session s) throws Exception {
        if (TEST_MODE) return new ArrayList<>();
        List<Contact> out = new ArrayList<>();
        JSONObject res = fsRequest("GET", fsBase() + "/users/" + s.uid + "/contacts?pageSize=300", s.idToken, null);
        if (res == null) return out;
        JSONArray docs = res.optJSONArray("documents");
        if (docs == null) return out;
        for (int i = 0; i < docs.length(); i++) {
            JSONObject d = docs.getJSONObject(i);
            Contact c = new Contact(0, "", "", "", "", null);
            String name = d.optString("name");
            try { c.id = Long.parseLong(name.substring(name.lastIndexOf('/') + 1)); } catch (Exception e) { c.id = 0; }
            c.nom = str(d, "nom");
            c.prenom = str(d, "prenom");
            c.tel = str(d, "tel");
            c.email = str(d, "email");
            c.cat = str(d, "cat");
            c.fav = "1".equals(str(d, "fav"));
            c.blocked = "1".equals(str(d, "blocked"));
            String ph = str(d, "photo");
            c.photo = ph.isEmpty() ? null : ph;
            out.add(c);
        }
        return out;
    }
}
