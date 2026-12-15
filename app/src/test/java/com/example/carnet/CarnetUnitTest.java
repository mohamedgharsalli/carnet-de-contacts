package com.example.carnet;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class CarnetUnitTest {

    @Test
    public void digitsOnlyNormalizesTunisianNumbers() {
        assertEquals("21656260456", AuthClient.digitsOnly("+216 56 260 456"));
        assertEquals("21656260456", AuthClient.digitsOnly("56260456"));
        assertEquals("21656260456", AuthClient.digitsOnly("21656260456"));
    }

    @Test
    public void vcardParserReadsScannedContact() {
        Contact c = VCardParser.parse(
                "BEGIN:VCARD\nVERSION:3.0\nN:Ben Salah;Yassine;;;\nFN:Yassine Ben Salah\n"
                        + "TEL;TYPE=CELL:+21698765432\nEMAIL;TYPE=INTERNET:yassine@example.com\nEND:VCARD");
        assertNotNull(c);
        assertEquals("Ben Salah", c.nom);
        assertEquals("Yassine", c.prenom);
        assertEquals("+21698765432", c.tel);
        assertNull(VCardParser.parse("bonjour"));
    }
}
