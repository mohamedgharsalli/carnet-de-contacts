package com.example.carnet;

// Analyse une vCard scannée (QR) et en extrait les champs du contact
public class VCardParser {

    public static Contact parse(String text) {
        if (text == null || !text.contains("BEGIN:VCARD")) return null;
        String nom = "", prenom = "", tel = "", email = "";
        for (String line : text.split("\\r?\\n")) {
            String up = line.toUpperCase();
            if (up.startsWith("N:")) {
                String[] parts = line.substring(2).split(";", -1);
                if (parts.length > 0) nom = parts[0].trim();
                if (parts.length > 1) prenom = parts[1].trim();
            } else if (up.startsWith("FN:") && nom.isEmpty()) {
                String fn = line.substring(3).trim();
                int sp = fn.lastIndexOf(' ');
                if (sp > 0) { prenom = fn.substring(0, sp); nom = fn.substring(sp + 1); }
                else nom = fn;
            } else if (up.startsWith("TEL")) {
                tel = line.substring(line.indexOf(':') + 1).trim();
            } else if (up.startsWith("EMAIL")) {
                email = line.substring(line.indexOf(':') + 1).trim();
            }
        }
        if (tel.isEmpty() && nom.isEmpty()) return null;
        return new Contact(-1, nom, prenom, tel, email, "", "Autre");
    }
}
