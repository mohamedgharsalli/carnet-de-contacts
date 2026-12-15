package com.example.carnet;

import java.util.HashMap;
import java.util.Map;

// Longueur du numéro national (sans indicatif ni 0 initial) par pays.
public class PhoneRules {

    private static final Map<String, int[]> LENGTHS = new HashMap<>();

    private static void put(String dial, int min, int max) { LENGTHS.put(dial, new int[]{min, max}); }
    private static void put(String dial, int exact) { put(dial, exact, exact); }

    static {
        put("216", 8);            // Tunisie
        put("213", 9);            // Algérie
        put("212", 9);            // Maroc
        put("20", 10);            // Égypte
        put("218", 9);            // Libye
        put("93", 9);             // Afghanistan
        put("33", 9);             // France
        put("32", 9);             // Belgique
        put("41", 9);             // Suisse
        put("49", 10, 11);        // Allemagne
        put("34", 9);             // Espagne
        put("39", 9, 10);         // Italie
        put("44", 10);            // Royaume-Uni
        put("1", 10);             // États-Unis / Canada
        put("966", 9);            // Arabie saoudite
        put("971", 9);            // Émirats
        put("974", 8);            // Qatar
        put("965", 8);            // Koweït
        put("90", 10);            // Turquie
        put("221", 9);            // Sénégal
        put("225", 10);           // Côte d'Ivoire
        put("237", 9);            // Cameroun
        put("223", 8);            // Mali
        put("227", 8);            // Niger
        put("226", 8);            // Burkina Faso
        put("224", 9);            // Guinée
        put("222", 8);            // Mauritanie
        put("249", 9);            // Soudan
        put("251", 9);            // Éthiopie
        put("254", 9);            // Kenya
        put("234", 10);           // Nigéria
        put("233", 9);            // Ghana
        put("27", 9);             // Afrique du Sud
        put("91", 10);            // Inde
        put("92", 10);            // Pakistan
        put("880", 10);           // Bangladesh
        put("62", 9, 12);         // Indonésie
        put("60", 9, 10);         // Malaisie
        put("65", 8);             // Singapour
        put("81", 10);            // Japon
        put("82", 10);            // Corée du Sud
        put("86", 11);            // Chine
        put("7", 10);             // Russie / Kazakhstan
        put("380", 9);            // Ukraine
        put("48", 9);             // Pologne
        put("31", 9);             // Pays-Bas
        put("46", 9);             // Suède
        put("47", 8);             // Norvège
        put("45", 8);             // Danemark
        put("358", 9, 10);        // Finlande
        put("351", 9);            // Portugal
        put("30", 10);            // Grèce
        put("420", 9);            // Tchéquie
        put("40", 9);            // Roumanie
        put("36", 9);             // Hongrie
        put("43", 10);            // Autriche
        put("353", 9);            // Irlande
        put("64", 9);             // Nouvelle-Zélande
        put("61", 9);             // Australie
        put("55", 10, 11);        // Brésil
        put("52", 10);            // Mexique
        put("54", 10);            // Argentine
        put("56", 9);             // Chili
        put("57", 10);            // Colombie
        put("51", 9);             // Pérou
        put("964", 10);           // Irak
        put("98", 10);            // Iran
        put("967", 9);            // Yémen
        put("968", 8);            // Oman
        put("973", 8);            // Bahreïn
        put("962", 9);            // Jordanie
        put("961", 7, 8);         // Liban
        put("970", 9);            // Palestine
        put("963", 9);            // Syrie
    }

    // {min, max} chiffres nationaux attendus ; défaut 7-12.
    public static int[] expectedLength(String dial) {
        int[] r = LENGTHS.get(dial);
        return r != null ? r : new int[]{7, 12};
    }

    public static boolean isValidLength(String dial, String nationalDigits) {
        if (nationalDigits == null) return false;
        int[] r = expectedLength(dial);
        int n = nationalDigits.length();
        return n >= r[0] && n <= r[1];
    }

    // Groupe les chiffres pour l'affichage : Tunisie 2-3-3, sinon par 3.
    public static String group(String dial, String national) {
        if (national == null || national.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        if ("216".equals(dial)) {
            int[] parts = {2, 3, 3};
            int i = 0;
            for (int p : parts) {
                if (i >= national.length()) break;
                if (sb.length() > 0) sb.append(' ');
                int end = Math.min(i + p, national.length());
                sb.append(national, i, end);
                i = end;
            }
            if (i < national.length()) sb.append(' ').append(national.substring(i));
            return sb.toString();
        }
        for (int i = 0; i < national.length(); i++) {
            if (i > 0 && i % 3 == 0) sb.append(' ');
            sb.append(national.charAt(i));
        }
        return sb.toString();
    }
}
