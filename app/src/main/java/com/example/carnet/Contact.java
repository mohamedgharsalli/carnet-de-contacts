package com.example.carnet;

public class Contact {
    public long id;
    public String nom, prenom, tel, email, photo, cat;
    public boolean fav;
    public boolean blocked;

    public Contact(long id, String nom, String prenom, String tel, String email, String photo) {
        this(id, nom, prenom, tel, email, photo, "Autre");
    }

    public Contact(long id, String nom, String prenom, String tel, String email, String photo, String cat) {
        this.id = id; this.nom = nom; this.prenom = prenom;
        this.tel = tel; this.email = email; this.photo = photo;
        this.cat = cat == null ? "Autre" : cat;
    }

    // Affichage lisible : +216 56 260 456
    public static String formatTel(String tel) {
        if (tel == null) return "";
        String d = tel.replaceAll("[\\s.\\-()]", "");
        if (!d.startsWith("+") || d.length() < 6) return tel;
        String dial = null;
        for (String[] c : FormActivity.COUNTRY_DATA)
            if (d.startsWith(c[2]) && (dial == null || c[2].length() > dial.length())) dial = c[2];
        if (dial == null) return tel;
        String local = d.substring(dial.length());
        StringBuilder sb = new StringBuilder(dial);
        if (local.length() == 8) {
            sb.append(' ').append(local, 0, 2).append(' ').append(local, 2, 5).append(' ').append(local, 5, 8);
        } else {
            for (int i = 0; i < local.length(); i += 3) sb.append(' ').append(local.substring(i, Math.min(i + 3, local.length())));
        }
        return sb.toString();
    }

    // Retire les caractères invisibles (U+FFFC, contrôles) venus des contacts du téléphone
    public static String clean(String s) {
        if (s == null) return "";
        return s.replaceAll("[\\u0000-\\u001F\\uFFFC\\uFFFD]", " ").replaceAll("\\s+", " ").trim();
    }

    public String fullName() { return clean(prenom + " " + nom); }

    public String initials() {
        String a = firstLetter(prenom), b = firstLetter(nom);
        String r = (a + b).toUpperCase();
        return r.isEmpty() ? "#" : r;
    }

    private static String firstLetter(String s) {
        String c = clean(s);
        for (int i = 0; i < c.length(); i++)
            if (Character.isLetter(c.charAt(i))) return c.substring(i, i + 1);
        return "";
    }
}
