package com.example.carnet;

import java.util.HashMap;
import java.util.Map;

// Détection automatique de l'opérateur à partir du préfixe du numéro.
// Indicatif : la portabilité du numéro peut rendre le résultat différent
// de l'opérateur actuel. Couvre les opérateurs principaux de nombreux pays ;
// à défaut, retourne le pays.
public class OperatorDetector {

    // Clé : indicatif pays + préfixe national (chiffres uniquement)
    private static final Map<String, String> PREFIXES = new HashMap<>();

    private static void put(String dial, String operator, String... prefixes) {
        for (String p : prefixes) PREFIXES.put(dial + p, operator);
    }

    static {
        // Tunisie (+216)
        put("216", "Tunisie Telecom", "20", "21", "27", "28", "29", "90", "91", "92", "93", "94", "95", "96", "97", "98", "99");
        put("216", "Ooredoo", "22", "23", "50", "51", "52", "53", "54", "55");
        put("216", "Orange", "24", "25", "26", "56", "57", "58", "59");
        // Algérie (+213)
        put("213", "Mobilis", "66", "67", "69");
        put("213", "Djezzy", "77", "79");
        put("213", "Ooredoo", "55", "56", "57");
        // Maroc (+212)
        put("212", "Maroc Telecom", "661", "662", "663", "664", "665", "666", "667", "668", "669");
        put("212", "Orange", "660", "6610", "670", "671", "672", "673", "674", "675", "676", "677", "678", "679");
        put("212", "Inwi", "630", "631", "632", "633", "634", "635", "636", "637", "638", "639", "650", "651", "652", "653", "654", "655", "656", "657", "658", "659");
        // Égypte (+20)
        put("20", "Vodafone", "10");
        put("20", "Etisalat", "11");
        put("20", "Orange", "12");
        put("20", "WE", "15");
        // Libye (+218)
        put("218", "Libyana", "92", "94");
        put("218", "Almadar", "91", "93");
        // Suisse (+41)
        put("41", "Swisscom", "79");
        put("41", "Sunrise", "76", "77", "78");
        put("41", "Salt", "78", "79");
        // Allemagne (+49)
        put("49", "Telekom", "151", "152", "157", "160", "170", "171", "175");
        put("49", "Vodafone", "152", "157", "162", "163", "172", "173", "174");
        put("49", "O2", "157", "159", "176", "179");
        // Italie (+39)
        put("39", "TIM", "33", "36");
        put("39", "Vodafone", "34");
        put("39", "WindTre", "32", "38", "39");
        // Arabie saoudite (+966)
        put("966", "STC", "50", "53", "55");
        put("966", "Mobily", "54", "56", "59");
        put("966", "Zain", "58", "59");
        // Émirats (+971)
        put("971", "Etisalat", "50", "54", "56");
        put("971", "du", "52", "55", "58");
        // Turquie (+90)
        put("90", "Turkcell", "53");
        put("90", "Vodafone", "54");
        put("90", "Türk Telekom", "50", "55");
        // Sénégal (+221)
        put("221", "Orange", "77", "78");
        put("221", "Free", "76");
        put("221", "Expresso", "70");
        // Côte d'Ivoire (+225)
        put("225", "Orange", "07", "08", "09");
        put("225", "MTN", "05", "06");
        put("225", "Moov", "01", "02", "03");
        // Cameroun (+237)
        put("237", "MTN", "67", "68", "65");
        put("237", "Orange", "69", "65");
        // Pays à préfixes partagés (France, Espagne, Royaume-Uni...) : le pays s'affiche.
    }

    // Retourne l'opérateur probable, ou null si le préfixe est inconnu.
    public static String detect(String tel) {
        if (tel == null) return null;
        String d = tel.replaceAll("[^0-9]", "");
        if (d.startsWith("00")) d = d.substring(2);
        if (d.length() < 8) return null;
        // Numéro local tunisien (8 chiffres) : indicatif 216 implicite
        if (d.length() == 8) d = "216" + d;
        // Plus long préfixe connu gagnant
        String best = null;
        int bestLen = 0;
        for (Map.Entry<String, String> e : PREFIXES.entrySet()) {
            String key = e.getKey();
            if (key.length() > bestLen && d.startsWith(key)) {
                best = e.getValue();
                bestLen = key.length();
            }
        }
        return best;
    }

    // Pays du numéro (nom français de COUNTRY_DATA), ou null.
    public static String countryOf(String tel) {
        if (tel == null) return null;
        String d = tel.replaceAll("[^0-9]", "");
        if (d.startsWith("00")) d = d.substring(2);
        if (d.length() == 8) return "Tunisie";
        String best = null;
        int bestLen = 0;
        for (String[] row : FormActivity.COUNTRY_DATA) {
            String dial = row[2].replace("+", "");
            if (dial.length() > bestLen && d.startsWith(dial)) {
                best = row[1];
                bestLen = dial.length();
            }
        }
        return best;
    }
}
