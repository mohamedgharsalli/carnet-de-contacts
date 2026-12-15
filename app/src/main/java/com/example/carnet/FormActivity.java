package com.example.carnet;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class FormActivity extends AppCompatActivity {

    private static final int REQ_PHOTO = 1;
    private static final int REQ_CAMERA = 42;
    private static final int REQ_CAM_PERM = 43;
    private android.net.Uri cameraUri;

    // Tous les pays : {code ISO, nom, indicatif} — Tunisie en premier, puis ordre alphabétique
    public static final String[][] COUNTRY_DATA = {
            {"TN", "Tunisie", "+216"}, {"AF", "Afghanistan", "+93"}, {"ZA", "Afrique du Sud", "+27"},
            {"AL", "Albanie", "+355"}, {"DZ", "Algérie", "+213"}, {"DE", "Allemagne", "+49"},
            {"AD", "Andorre", "+376"}, {"AO", "Angola", "+244"}, {"SA", "Arabie saoudite", "+966"},
            {"AR", "Argentine", "+54"}, {"AM", "Arménie", "+374"}, {"AU", "Australie", "+61"},
            {"AT", "Autriche", "+43"}, {"AZ", "Azerbaïdjan", "+994"}, {"BS", "Bahamas", "+1242"},
            {"BH", "Bahreïn", "+973"}, {"BD", "Bangladesh", "+880"}, {"BB", "Barbade", "+1246"},
            {"BE", "Belgique", "+32"}, {"BZ", "Belize", "+501"}, {"BJ", "Bénin", "+229"},
            {"BT", "Bhoutan", "+975"}, {"BY", "Biélorussie", "+375"}, {"MM", "Birmanie", "+95"},
            {"BO", "Bolivie", "+591"}, {"BA", "Bosnie-Herzégovine", "+387"}, {"BW", "Botswana", "+267"},
            {"BR", "Brésil", "+55"}, {"BN", "Brunei", "+673"}, {"BG", "Bulgarie", "+359"},
            {"BF", "Burkina Faso", "+226"}, {"BI", "Burundi", "+257"}, {"KH", "Cambodge", "+855"},
            {"CM", "Cameroun", "+237"}, {"CA", "Canada", "+1"}, {"CV", "Cap-Vert", "+238"},
            {"CL", "Chili", "+56"}, {"CN", "Chine", "+86"}, {"CY", "Chypre", "+357"},
            {"CO", "Colombie", "+57"}, {"KM", "Comores", "+269"}, {"CG", "Congo", "+242"},
            {"CD", "Congo (RDC)", "+243"}, {"KP", "Corée du Nord", "+850"}, {"KR", "Corée du Sud", "+82"},
            {"CR", "Costa Rica", "+506"}, {"CI", "Côte d'Ivoire", "+225"}, {"HR", "Croatie", "+385"},
            {"CU", "Cuba", "+53"}, {"DK", "Danemark", "+45"}, {"DJ", "Djibouti", "+253"},
            {"DM", "Dominique", "+1767"}, {"EG", "Égypte", "+20"}, {"AE", "Émirats arabes unis", "+971"},
            {"EC", "Équateur", "+593"}, {"ER", "Érythrée", "+291"}, {"ES", "Espagne", "+34"},
            {"EE", "Estonie", "+372"}, {"US", "États-Unis", "+1"}, {"ET", "Éthiopie", "+251"},
            {"FJ", "Fidji", "+679"}, {"FI", "Finlande", "+358"}, {"FR", "France", "+33"},
            {"GA", "Gabon", "+241"}, {"GM", "Gambie", "+220"}, {"GE", "Géorgie", "+995"},
            {"GH", "Ghana", "+233"}, {"GR", "Grèce", "+30"}, {"GD", "Grenade", "+1473"},
            {"GT", "Guatemala", "+502"}, {"GN", "Guinée", "+224"}, {"GW", "Guinée-Bissau", "+245"},
            {"GQ", "Guinée équatoriale", "+240"}, {"GY", "Guyana", "+592"}, {"HT", "Haïti", "+509"},
            {"HN", "Honduras", "+504"}, {"HU", "Hongrie", "+36"}, {"IN", "Inde", "+91"},
            {"ID", "Indonésie", "+62"}, {"IQ", "Irak", "+964"}, {"IR", "Iran", "+98"},
            {"IE", "Irlande", "+353"}, {"IS", "Islande", "+354"}, 
            {"IT", "Italie", "+39"}, {"JM", "Jamaïque", "+1876"}, {"JP", "Japon", "+81"},
            {"JO", "Jordanie", "+962"}, {"KZ", "Kazakhstan", "+7"}, {"KE", "Kenya", "+254"},
            {"KG", "Kirghizistan", "+996"}, {"KI", "Kiribati", "+686"}, {"KW", "Koweït", "+965"},
            {"LA", "Laos", "+856"}, {"LS", "Lesotho", "+266"}, {"LV", "Lettonie", "+371"},
            {"LB", "Liban", "+961"}, {"LR", "Libéria", "+231"}, {"LY", "Libye", "+218"},
            {"LI", "Liechtenstein", "+423"}, {"LT", "Lituanie", "+370"}, {"LU", "Luxembourg", "+352"},
            {"MO", "Macao", "+853"}, {"MK", "Macédoine du Nord", "+389"}, {"MG", "Madagascar", "+261"},
            {"MY", "Malaisie", "+60"}, {"MW", "Malawi", "+265"}, {"MV", "Maldives", "+960"},
            {"ML", "Mali", "+223"}, {"MT", "Malte", "+356"}, {"MA", "Maroc", "+212"},
            {"MU", "Maurice", "+230"}, {"MR", "Mauritanie", "+222"}, {"MX", "Mexique", "+52"},
            {"FM", "Micronésie", "+691"}, {"MD", "Moldavie", "+373"}, {"MC", "Monaco", "+377"},
            {"MN", "Mongolie", "+976"}, {"ME", "Monténégro", "+382"}, {"MZ", "Mozambique", "+258"},
            {"NA", "Namibie", "+264"}, {"NR", "Nauru", "+674"}, {"NP", "Népal", "+977"},
            {"NI", "Nicaragua", "+505"}, {"NE", "Niger", "+227"}, {"NG", "Nigeria", "+234"},
            {"NO", "Norvège", "+47"}, {"NZ", "Nouvelle-Zélande", "+64"}, {"OM", "Oman", "+968"},
            {"UG", "Ouganda", "+256"}, {"UZ", "Ouzbékistan", "+998"}, {"PK", "Pakistan", "+92"},
            {"PW", "Palaos", "+680"}, {"PS", "Palestine", "+970"}, {"PA", "Panama", "+507"},
            {"PG", "Papouasie-Nouvelle-Guinée", "+675"}, {"PY", "Paraguay", "+595"}, {"NL", "Pays-Bas", "+31"},
            {"PE", "Pérou", "+51"}, {"PH", "Philippines", "+63"}, {"PL", "Pologne", "+48"},
            {"PT", "Portugal", "+351"}, {"QA", "Qatar", "+974"}, {"CF", "République centrafricaine", "+236"},
            {"DO", "République dominicaine", "+1809"}, {"CZ", "République tchèque", "+420"}, {"RO", "Roumanie", "+40"},
            {"GB", "Royaume-Uni", "+44"}, {"RU", "Russie", "+7"}, {"RW", "Rwanda", "+250"},
            {"LC", "Sainte-Lucie", "+1758"}, {"SM", "Saint-Marin", "+378"}, {"VC", "Saint-Vincent", "+1784"},
            {"SB", "Salomon", "+677"}, {"SV", "Salvador", "+503"}, {"WS", "Samoa", "+685"},
            {"ST", "Sao Tomé-et-Principe", "+239"}, {"SN", "Sénégal", "+221"}, {"RS", "Serbie", "+381"},
            {"SC", "Seychelles", "+248"}, {"SL", "Sierra Leone", "+232"}, {"SG", "Singapour", "+65"},
            {"SK", "Slovaquie", "+421"}, {"SI", "Slovénie", "+386"}, {"SO", "Somalie", "+252"},
            {"SD", "Soudan", "+249"}, {"SS", "Soudan du Sud", "+211"}, {"LK", "Sri Lanka", "+94"},
            {"SE", "Suède", "+46"}, {"CH", "Suisse", "+41"}, {"SR", "Suriname", "+597"},
            {"SZ", "Eswatini", "+268"}, {"SY", "Syrie", "+963"}, {"TJ", "Tadjikistan", "+992"},
            {"TW", "Taïwan", "+886"}, {"TZ", "Tanzanie", "+255"}, {"TD", "Tchad", "+235"},
            {"TH", "Thaïlande", "+66"}, {"TL", "Timor oriental", "+670"}, {"TG", "Togo", "+228"},
            {"TO", "Tonga", "+676"}, {"TT", "Trinité-et-Tobago", "+1868"}, {"TM", "Turkménistan", "+993"},
            {"TR", "Turquie", "+90"}, {"TV", "Tuvalu", "+688"}, {"UA", "Ukraine", "+380"},
            {"UY", "Uruguay", "+598"}, {"VU", "Vanuatu", "+678"}, {"VA", "Vatican", "+379"},
            {"VE", "Venezuela", "+58"}, {"VN", "Vietnam", "+84"}, {"YE", "Yémen", "+967"},
            {"ZM", "Zambie", "+260"}, {"ZW", "Zimbabwe", "+263"}
    };

    public static String flag(String iso) {
        return new String(Character.toChars(0x1F1E6 + iso.charAt(0) - 'A'))
                + new String(Character.toChars(0x1F1E6 + iso.charAt(1) - 'A'));
    }

    private EditText etNom, etPrenom, etTel, etEmail;
    private Spinner spCountry;
    private android.widget.TextView tvTelHint;
    private boolean telFormatting;
    private int telPrevLen;
    private Spinner spCat;
    private static final String[] CATS = {"Famille", "Amis", "Travail", "Autre"};
    private ImageView imgPhoto;
    private DbHelper db;
    private long editId = -1;
    private String photoUri = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form);
        findViewById(R.id.retour).setOnClickListener(v -> finish());
        db = new DbHelper(this);

        etNom = findViewById(R.id.etNom);
        etPrenom = findViewById(R.id.etPrenom);
        etTel = findViewById(R.id.etTel);
        etEmail = findViewById(R.id.etEmail);
        imgPhoto = findViewById(R.id.imgPhoto);
        spCountry = findViewById(R.id.spCountry);
        String[] labels = new String[COUNTRY_DATA.length + 1];
        labels[0] = "🌐 ?"; // pays inconnu : numéro tapé sans indicatif
        for (int i = 0; i < COUNTRY_DATA.length; i++)
            labels[i + 1] = flag(COUNTRY_DATA[i][0]) + " " + COUNTRY_DATA[i][1] + " " + COUNTRY_DATA[i][2];
        ArrayAdapter<String> countryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        countryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCountry.setAdapter(countryAdapter);
        spCountry.setSelection(1); // Tunisie +216 par défaut
        tvTelHint = findViewById(R.id.tvTelHint);
        spCountry.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onItemSelected(android.widget.AdapterView<?> p, android.view.View v, int pos, long id) {
                if (!telFormatting) formatTelField(true);
            }
            public void onNothingSelected(android.widget.AdapterView<?> p) { }
        });
        etTel.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable s) {
                int len = s.length();
                boolean deletion = len < telPrevLen;
                telPrevLen = len;
                if (telFormatting) return;
                String raw = s.toString();
                if (raw.trim().isEmpty()) {
                    telFormatting = true;
                    if (spCountry.getSelectedItemPosition() == 0) spCountry.setSelection(1);
                    telFormatting = false;
                    updateTelHint();
                    return;
                }
                if (deletion) {
                    // En suppression, on ne reformate pas : l'utilisateur doit pouvoir
                    // effacer l'indicatif (+216) pour en taper un autre. Mais un numéro
                    // sans + bascule quand même le sélecteur sur 🌐 ?
                    String digits = raw.replaceAll("[^0-9]", "");
                    if (!raw.trim().startsWith("+") && !raw.trim().startsWith("00") && !digits.isEmpty()) {
                        telFormatting = true;
                        if (spCountry.getSelectedItemPosition() != 0) spCountry.setSelection(0);
                        telFormatting = false;
                    }
                    updateTelHint();
                } else {
                    formatTelField(false);
                }
            }
        });
        updateTelHint();
        spCat = findViewById(R.id.spCat);
        String[] catLabels = {getString(R.string.cat_famille), getString(R.string.cat_amis),
                getString(R.string.cat_travail), getString(R.string.cat_autre)};
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, catLabels);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCat.setAdapter(catAdapter);
        spCat.setSelection(3); // Autre par défaut

        editId = getIntent().getLongExtra("id", -1);
        if (editId == -1 && getIntent().hasExtra("scan_nom")) {
            // Pré-remplissage depuis un QR scanné
            etNom.setText(getIntent().getStringExtra("scan_nom"));
            etPrenom.setText(getIntent().getStringExtra("scan_prenom"));
            etTel.setText(splitPhone(getIntent().getStringExtra("scan_tel")));
            etEmail.setText(getIntent().getStringExtra("scan_email"));
            android.widget.Toast.makeText(this, R.string.scan_ok, android.widget.Toast.LENGTH_LONG).show();
        }
        if (editId != -1) {
            ((android.widget.TextView) findViewById(R.id.tvHeaderTitle)).setText(R.string.modifier_contact);
            Contact c = db.get(editId);
            if (c != null) {
                etNom.setText(c.nom); etPrenom.setText(c.prenom);
                etTel.setText(splitPhone(c.tel)); etEmail.setText(c.email);
                photoUri = c.photo == null ? "" : c.photo;
                for (int i = 0; i < CATS.length; i++)
                    if (CATS[i].equals(c.cat)) spCat.setSelection(i);
                showPhoto();
            }
        } else {
            ((android.widget.TextView) findViewById(R.id.tvHeaderTitle)).setText(R.string.ajouter_contact);
        }

        for (int fid : new int[]{R.id.etNom, R.id.etPrenom, R.id.etTel, R.id.etEmail}) {
            EditText et = findViewById(fid);
            et.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                public void onTextChanged(CharSequence s, int a, int b, int c) { }
                public void afterTextChanged(android.text.Editable s) { et.setError(null); }
            });
        }
        imgPhoto.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(R.string.photo_choix)
                    .setItems(new CharSequence[]{getString(R.string.photo_camera), getString(R.string.photo_galerie)}, (d, which) -> {
                        if (which == 0) {
                            launchCamera();
                        } else {
                            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                            i.addCategory(Intent.CATEGORY_OPENABLE);
                            i.setType("image/*");
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                            startActivityForResult(i, REQ_PHOTO);
                        }
                    })
                    .show();
        });
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        android.view.View btnScanForm = findViewById(R.id.btnScanForm);
        if (editId != -1) btnScanForm.setVisibility(android.view.View.GONE);
        btnScanForm.setOnClickListener(v -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.CAMERA}, 88);
            } else {
                startActivityForResult(new Intent(this, CircularScanActivity.class), 89);
            }
        });
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
    }

    private void showPhoto() {
        if (!photoUri.isEmpty()) {
            try { imgPhoto.setImageURI(Uri.parse(photoUri)); }
            catch (Exception e) { photoUri = ""; }
        }
    }

    private void launchCamera() {
        // MIUI bloque parfois l'intent caméra si la permission CAMERA n'est pas accordée
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.CAMERA}, REQ_CAM_PERM);
            return;
        }
        doLaunchCamera();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == 88 && results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            startActivityForResult(new Intent(this, CircularScanActivity.class), 89);
            return;
        }
        if (req == REQ_CAM_PERM) {
            if (results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                doLaunchCamera();
            } else {
                // Sans permission : essayer quand même l'intent (il ne l'exige pas sur Android standard)
                doLaunchCamera();
            }
        }
    }

    private void doLaunchCamera() {
        try {
            java.io.File dir = new java.io.File(getCacheDir(), "photos");
            if (!dir.exists()) dir.mkdirs();
            java.io.File f = new java.io.File(dir, "photo_" + System.currentTimeMillis() + ".jpg");
            cameraUri = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
            // Sauvegarder l'URI : elle doit survivre à une recréation pendant la prise de photo
            getSharedPreferences("prefs", MODE_PRIVATE).edit().putString("camera_uri", cameraUri.toString()).apply();
            Intent cam = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            cam.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, cameraUri);
            cam.setClipData(android.content.ClipData.newRawUri("", cameraUri));
            cam.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                android.content.pm.ResolveInfo ri = getPackageManager().resolveActivity(cam, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
                if (ri != null && ri.activityInfo != null) {
                    grantUriPermission(ri.activityInfo.packageName, cameraUri,
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                }
            } catch (Exception ignored) { }
            startActivityForResult(cam, REQ_CAMERA);
        } catch (Exception e) {
            try {
                // Repli : miniature sans fichier de sortie
                cameraUri = null;
                getSharedPreferences("prefs", MODE_PRIVATE).edit().remove("camera_uri").apply();
                startActivityForResult(new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE), REQ_CAMERA);
            } catch (Exception e2) {
                android.widget.Toast.makeText(this, getString(R.string.photo_camera_ko) + " (" + e2.getClass().getSimpleName() + ")", android.widget.Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 89 && res == RESULT_OK && data != null && data.getStringExtra("SCAN_RESULT") != null) {
            String[] parts = data.getStringExtra("SCAN_RESULT").split("\n", -1);
            if (parts.length >= 3) {
                etPrenom.setText(parts[0]);
                etNom.setText(parts[1]);
                etTel.setText(splitPhone(parts[2]));
                etEmail.setText(parts.length > 3 ? parts[3] : "");
                android.widget.Toast.makeText(this, R.string.scan_ok, android.widget.Toast.LENGTH_LONG).show();
            } else {
                android.widget.Toast.makeText(this, R.string.scan_ko, android.widget.Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (req == REQ_CAMERA && res == RESULT_OK) {
            android.net.Uri uri = cameraUri;
            if (uri == null) {
                String saved = getSharedPreferences("prefs", MODE_PRIVATE).getString("camera_uri", "");
                if (!saved.isEmpty()) uri = android.net.Uri.parse(saved);
            }
            if (uri != null) {
                photoUri = uri.toString();
                showPhoto();
            } else if (data != null && data.getExtras() != null && data.getExtras().get("data") instanceof android.graphics.Bitmap) {
                // Mode miniature (repli) : enregistrer l'image reçue
                try {
                    java.io.File dir = new java.io.File(getCacheDir(), "photos");
                    if (!dir.exists()) dir.mkdirs();
                    java.io.File f = new java.io.File(dir, "photo_" + System.currentTimeMillis() + ".jpg");
                    try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
                        ((android.graphics.Bitmap) data.getExtras().get("data")).compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out);
                    }
                    photoUri = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f).toString();
                    showPhoto();
                } catch (Exception e) {
                    android.widget.Toast.makeText(this, R.string.photo_camera_ko, android.widget.Toast.LENGTH_SHORT).show();
                }
            }
            return;
        }
        if (req == REQ_PHOTO && res == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) { }
            photoUri = uri.toString();
            showPhoto();
        }
    }

    // Détecte le pays depuis l'indicatif tapé et formate le champ en continu.
    private int detectCountryIndex(String digits) {
        int best = -1, bestLen = 0;
        for (int i = 0; i < COUNTRY_DATA.length; i++) {
            String dial = COUNTRY_DATA[i][2].substring(1);
            if (digits.startsWith(dial) && dial.length() > bestLen) {
                best = i; bestLen = dial.length();
            }
        }
        return best;
    }

    // Index COUNTRY_DATA du pays choisi ; -1 = inconnu (🌐 ?).
    private int countryIndex() {
        return spCountry.getSelectedItemPosition() - 1;
    }

    // Retourne {index pays (-1 = inconnu), chiffres nationaux} depuis le champ.
    private String[] parseTelField() {
        String raw = etTel.getText().toString();
        String digits = raw.replaceAll("[^0-9]", "");
        int idx = countryIndex();
        String national = digits;
        if (raw.trim().startsWith("+") || raw.trim().startsWith("00")) {
            if (digits.startsWith("00")) digits = digits.substring(2);
            int det = detectCountryIndex(digits);
            if (det != -1) {
                idx = det;
                national = digits.substring(COUNTRY_DATA[det][2].length() - 1);
            } else {
                // Indicatif encore incomplet (ex. "+21") : on laisse l'utilisateur taper.
                national = "";
            }
        } else if (!digits.isEmpty()) {
            // Numéro tapé sans + : pays inconnu (🌐 ?), pas d'hypothèse silencieuse.
            idx = -1;
            national = digits;
        }
        if (idx >= 0) {
            String dial = COUNTRY_DATA[idx][2].substring(1);
            int[] range = PhoneRules.expectedLength(dial);
            if (!"39".equals(dial) && national.startsWith("0") && national.length() > range[1])
                national = national.substring(1);
        }
        return new String[]{String.valueOf(idx), national};
    }

    private void formatTelField(boolean fromSpinner) {
        String raw = etTel.getText().toString();
        if (raw.trim().isEmpty()) {
            telFormatting = true;
            if (spCountry.getSelectedItemPosition() == 0) spCountry.setSelection(1);
            telFormatting = false;
            updateTelHint();
            return;
        }
        String[] parsed = parseTelField();
        int idx = Integer.parseInt(parsed[0]);
        String national = parsed[1];
        if (fromSpinner) {
            // Choix manuel du pays : garder les chiffres nationaux, changer l'indicatif.
            idx = countryIndex();
        } else if (raw.trim().startsWith("+") || raw.trim().startsWith("00")) {
            // Indicatif incomplet ou inconnu : ne pas toucher au texte tapé.
            String digits = raw.replaceAll("[^0-9]", "");
            if (digits.startsWith("00")) digits = digits.substring(2);
            if (detectCountryIndex(digits) == -1) { updateTelHint(); return; }
        }
        telFormatting = true;
        if (spCountry.getSelectedItemPosition() != idx + 1) spCountry.setSelection(idx + 1);
        String formatted;
        if (idx < 0) {
            // Sans indicatif : chiffres groupés seuls, sélecteur sur 🌐 ?
            formatted = PhoneRules.group("", national);
        } else {
            String dial = COUNTRY_DATA[idx][2];
            formatted = dial + (national.isEmpty() ? "" : " " + PhoneRules.group(dial.substring(1), national));
        }
        if (!formatted.equals(raw)) {
            etTel.setText(formatted);
            etTel.setSelection(formatted.length());
        }
        telFormatting = false;
        updateTelHint();
    }

    private String lengthText(String dial) {
        int[] r = PhoneRules.expectedLength(dial);
        return r[0] == r[1] ? String.valueOf(r[0]) : r[0] + "–" + r[1];
    }

    private void updateTelHint() {
        if (tvTelHint == null) return;
        String[] parsed = parseTelField();
        int idx = Integer.parseInt(parsed[0]);
        if (idx < 0) {
            tvTelHint.setText(getString(R.string.err_country));
            tvTelHint.setTextColor(parsed[1].length() > 15 ? 0xFFD6455A : 0xFF6B7F95);
            return;
        }
        String dial = COUNTRY_DATA[idx][2].substring(1);
        String country = COUNTRY_DATA[idx][1];
        int[] range = PhoneRules.expectedLength(dial);
        int n = parsed[1].length();
        tvTelHint.setText(getString(R.string.tel_hint, country, lengthText(dial)));
        int color = (n > range[1]) ? 0xFFD6455A : (n >= range[0] ? 0xFF159A8C : 0xFF6B7F95);
        tvTelHint.setTextColor(color);
    }

    // Pré-remplissage (édition / scan) : format international complet.
    private String splitPhone(String full) {
        if (full == null || full.trim().isEmpty()) return "";
        String d = full.replaceAll("[^0-9+]", "");
        if (d.startsWith("00")) d = "+" + d.substring(2);
        if (d.startsWith("+")) {
            int det = detectCountryIndex(d.substring(1));
            if (det != -1) {
                spCountry.setSelection(det + 1);
                String dial = COUNTRY_DATA[det][2];
                String national = d.substring(dial.length());
                return dial + " " + PhoneRules.group(dial.substring(1), national);
            }
        }
        // Numéro stocké sans indicatif : pays inconnu (🌐 ?)
        spCountry.setSelection(0);
        return PhoneRules.group("", d.replaceAll("[^0-9]", ""));
    }

    private void save() {
        String nom = etNom.getText().toString().trim();
        String prenom = etPrenom.getText().toString().trim();
        String[] parsed = parseTelField();
        int cIdx = Integer.parseInt(parsed[0]);
        String dial = cIdx >= 0 ? COUNTRY_DATA[cIdx][2].substring(1) : "";
        String national = parsed[1];
        String tel = "+" + dial + national;
        String email = etEmail.getText().toString().trim();
        boolean ok = true;

        if (nom.isEmpty()) { etNom.setError(getString(R.string.err_nom)); ok = false; }
        if (prenom.isEmpty()) { etPrenom.setError(getString(R.string.err_prenom)); ok = false; }
        String rawTel = etTel.getText().toString().trim();
        String rawDigits = rawTel.replaceAll("[^0-9]", "");
        if (rawDigits.startsWith("00")) rawDigits = rawDigits.substring(2);
        boolean badDial = (rawTel.startsWith("+") || rawTel.startsWith("00"))
                && detectCountryIndex(rawDigits) == -1;
        if (cIdx < 0 && !national.isEmpty()) { etTel.setError(getString(R.string.err_country)); ok = false; }
        else if (badDial || national.isEmpty()) { etTel.setError(getString(R.string.err_tel)); ok = false; }
        else if (!PhoneRules.isValidLength(dial, national)) {
            etTel.setError(getString(R.string.err_tel_len, COUNTRY_DATA[cIdx][1], lengthText(dial)));
            updateTelHint();
            ok = false;
        }
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.err_email)); ok = false;
        }
        if (!ok) return;

        Contact c = new Contact(editId, nom, prenom, tel, email, photoUri, CATS[spCat.getSelectedItemPosition()]);
        Contact dup = db.findByTel(tel, editId);
        if (dup != null) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(R.string.doublon_titre)
                    .setMessage(getString(R.string.doublon_msg, dup.fullName()))
                    .setPositiveButton("Enregistrer", (d, w) -> doSave(c))
                    .setNegativeButton("Annuler", null)
                    .show();
            return;
        }
        doSave(c);
    }

    private void doSave(Contact c) {
        if (editId == -1) {
            c.id = db.insert(c);
            Toast.makeText(this, R.string.contact_enregistre, Toast.LENGTH_SHORT).show();
        } else {
            db.update(c);
            Toast.makeText(this, R.string.contact_modifie, Toast.LENGTH_SHORT).show();
        }
        SyncManager.pushContact(this, c);
        finish();
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
