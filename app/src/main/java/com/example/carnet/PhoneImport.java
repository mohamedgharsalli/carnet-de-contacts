package com.example.carnet;

import android.content.Context;
import android.database.Cursor;
import android.provider.ContactsContract;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// Import des contacts du téléphone (ContactsContract) vers le carnet local.
public class PhoneImport {

    // Découpe un nom affiché en {prénom, nom} : premier mot = prénom.
    public static String[] splitName(String display) {
        if (display == null) return new String[]{"", ""};
        String d = display.trim().replaceAll("\\s+", " ");
        if (d.isEmpty()) return new String[]{"", ""};
        int sp = d.indexOf(' ');
        if (sp < 0) return new String[]{d, ""};
        return new String[]{d.substring(0, sp), d.substring(sp + 1)};
    }

    // Retourne {importés, ignorés}. Les doublons (même numéro normalisé) sont ignorés.
    public static int[] importAll(Context ctx, DbHelper db) {
        int imported = 0, skipped = 0;
        Set<String> existing = new HashSet<>();
        for (Contact c : db.getAll("", true)) existing.add(AuthClient.digitsOnly(c.tel));

        Map<String, String> emails = new HashMap<>();
        Cursor ec = null;
        try {
            ec = ctx.getContentResolver().query(
                    ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                            ContactsContract.CommonDataKinds.Email.ADDRESS},
                    null, null, null);
            if (ec != null) {
                while (ec.moveToNext()) {
                    String cid = ec.getString(0);
                    String addr = ec.getString(1);
                    if (cid != null && addr != null && !emails.containsKey(cid)) emails.put(cid, addr.trim());
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (ec != null) ec.close();
        }

        Cursor pc = null;
        try {
            pc = ctx.getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            if (pc == null) return new int[]{0, 0};
            while (pc.moveToNext()) {
                String cid = pc.getString(0);
                String name = pc.getString(1);
                String number = pc.getString(2);
                if (number == null || number.trim().isEmpty()) { skipped++; continue; }
                String digits = AuthClient.digitsOnly(number);
                if (digits.length() < 8 || existing.contains(digits)) { skipped++; continue; }
                String[] parts = splitName(Contact.clean(name));
                if (parts[0].isEmpty()) { skipped++; continue; }
                String email = cid != null && emails.containsKey(cid) ? emails.get(cid) : "";
                Contact c = new Contact(0, parts[1], parts[0], number.trim(), email, "", "Autre");
                long id = db.insert(c);
                if (id > 0) {
                    c.id = id;
                    existing.add(digits);
                    SyncManager.pushContact(ctx, c);
                    imported++;
                } else {
                    skipped++;
                }
            }
        } catch (Exception e) {
            // Permission absente ou fournisseur indisponible : aucun import.
            return new int[]{imported, skipped};
        } finally {
            if (pc != null) pc.close();
        }
        return new int[]{imported, skipped};
    }
}
