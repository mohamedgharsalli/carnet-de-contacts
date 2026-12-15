package com.example.carnet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.Map;

public class OnboardingActivity extends AppCompatActivity {

    private SharedPreferences sp;
    private View[] steps;
    private int current = 0;
    private String lang = "fr";

    // Textes par langue : tn (tunisien), ar, fr, en
    private static final Map<String, String[]> T = new HashMap<>();
    static {
        // accountTitle, accountSub, next, later, nameTitle, phoneTitle, phoneSub, emailTitle, finish, skip, nameHint, errName, errPhone, errEmail, welcome
        T.put("tn", new String[]{"حسابك باش تحفظ أرقامك", "اكتب Gmail متاعك، والأرقام تتسجّل مربوطة بحسابك وتنجم تصدّرها نسخة احتياطية.", "كمّل", "من بعد", "شنوّة اسمك؟", "شنوّة رقم تلفونك؟", "الرقم هذا يولي في بطاقتك code circulaire باش الناس تاخذو.", "شنوّة الإيميل متاعك؟", "ابدأ", "تعدّى", "الاسم الكامل", "اكتب اسمك", "اكتب رقم صحيح", "إيميل غير صحيح", "مرحباً بيك", "كلمة السر قصيرة: 6 حروف على الأقل", "كلمة سر (6 حروف على الأقل)", "كلمة السر", "ادخل لحسابك", "ادخل", "اعمل حسابي"});
        T.put("ar", new String[]{"حسابك لحفظ أرقامك", "اكتب بريد Gmail، وترتبط أرقامك بحسابك ويمكنك تصديرها نسخة احتياطية.", "متابعة", "لاحقاً", "ما اسمك؟", "ما رقم هاتفك؟", "سيظهر هذا الرقم في بطاقتك code circulaire ليأخذه الناس.", "ما بريدك الإلكتروني؟", "ابدأ", "تخطّي", "الاسم الكامل", "اكتب اسمك", "اكتب رقماً صحيحاً", "بريد غير صحيح", "مرحباً بك", "كلمة المرور قصيرة: 6 أحرف على الأقل", "كلمة المرور (6 أحرف على الأقل)", "كلمة المرور", "ادخل إلى حسابك", "دخول", "إنشاء حسابي"});
        T.put("fr", new String[]{"Votre compte pour sauvegarder vos numéros", "Entrez votre Gmail : vos numéros sont liés à votre compte et exportables en sauvegarde.", "Continuer", "Plus tard", "Quel est votre nom ?", "Quel est votre numéro ?", "Ce numéro apparaîtra dans votre carte code circulaire à partager.", "Quel est votre email ?", "Commencer", "Passer", "Nom complet", "Entrez votre nom", "Numéro invalide", "Email invalide", "Bienvenue", "Mot de passe trop court : 6 caractères minimum", "Mot de passe (6 caractères min)", "Mot de passe", "Connectez-vous", "Se connecter", "Créer mon compte"});
        T.put("en", new String[]{"Your account to save your numbers", "Enter your Gmail: your numbers stay linked to your account and can be exported as a backup.", "Continue", "Later", "What is your name?", "What is your phone number?", "This number will appear in your code circulaire card to share.", "What is your email?", "Start", "Skip", "Full name", "Enter your name", "Invalid number", "Invalid email", "Welcome", "Password too short: 6 characters minimum", "Password (6 characters min)", "Password", "Sign in", "Sign in", "Create my account"});
    }

    private String t(int i) { return T.get(lang)[i]; }

    private int slide = 0;
    private static final int[] SLIDE_ICONS = {R.drawable.ic_book, R.drawable.ic_qr_big, R.drawable.ic_star_big};
    private static final Map<String, String[][]> SLIDES = new HashMap<>();
    static {
        SLIDES.put("tn", new String[][]{
                {"أرقامك الكل في بلاصة وحدة", "نظّم جهاتك بالعائلة والأصحاب والخدمة، وابحث عليهم بسرعة."},
                {"ابعث رقمك بـ code circulaire في ثواني", "بطاقتك code circulaire جاهزة: صاحبك يمسحها ويحفظ رقمك طول، ولا بـ NFC."},
                {"مفضلة وحفظ بأمان", "نجّم جهاتك المهمة وصدّر أرقامك نسخة احتياطية وقت ما تحب."}});
        SLIDES.put("ar", new String[][]{
                {"كل أرقامك في مكان واحد", "نظّم جهاتك بالعائلة والأصدقاء والعمل، وابحث عنها بسرعة."},
                {"أرسل رقمك بـ code circulaire في ثوانٍ", "بطاقتك code circulaire جاهزة: يمسحها صديقك فيحفظ رقمك مباشرة، أو عبر NFC."},
                {"مفضلة وحفظ آمن", "ميّز جهاتك المهمة وصدّر أرقامك نسخة احتياطية متى شئت."}});
        SLIDES.put("fr", new String[][]{
                {"Tous vos numéros au même endroit", "Organisez vos contacts par famille, amis et travail, et retrouvez-les vite."},
                {"Envoyez votre numéro par code circulaire en quelques secondes", "Votre code circulaire est prêt : on le scanne avec l'application et votre numéro est enregistré, ou par NFC."},
                {"Favoris et sauvegarde en sécurité", "Marquez vos contacts importants et exportez vos numéros en sauvegarde quand vous voulez."}});
        SLIDES.put("en", new String[][]{
                {"All your numbers in one place", "Organize contacts by family, friends and work, and find them fast."},
                {"Send your number by code circulaire in seconds", "Your code circulaire card is ready: scan it and your number is saved, or use NFC."},
                {"Favorites and safe backup", "Star your important contacts and export your numbers as a backup anytime."}});
    }

    private void showSlide() {
        ((android.widget.ImageView) findViewById(R.id.imgSlideIcon)).setImageResource(SLIDE_ICONS[slide]);
        ((TextView) findViewById(R.id.tvSlideTitle)).setText(SLIDES.get(lang)[slide][0]);
        ((TextView) findViewById(R.id.tvSlideSub)).setText(SLIDES.get(lang)[slide][1]);
        LinearLayout row = findViewById(R.id.slideDots);
        row.removeAllViews();
        for (int i = 0; i < 3; i++) {
            TextView d = new TextView(this);
            d.setText("●");
            d.setTextSize(i == slide ? 14 : 10);
            d.setTextColor(i == slide ? 0xFF159A8C : 0x66FFFFFF);
            d.setPadding(6, 0, 6, 0);
            row.addView(d);
        }
    }

    // Défilement automatique des 3 diapositives de présentation
    private final android.os.Handler slideHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable slideTimer = new Runnable() {
        @Override public void run() {
            if (current == 1) {
                nextSlide();
                slideHandler.postDelayed(this, 3000);
            }
        }
    };

    private void startSlideTimer() {
        slideHandler.removeCallbacks(slideTimer);
        slideHandler.postDelayed(slideTimer, 3000);
    }

    private void stopSlideTimer() {
        slideHandler.removeCallbacks(slideTimer);
    }

    @Override
    protected void onDestroy() {
        stopSlideTimer();
        super.onDestroy();
    }

    private void nextSlide() {
        slide = (slide + 1) % 3;
        View v = findViewById(R.id.tvSlideTitle);
        v.setAlpha(0f);
        showSlide();
        v.animate().alpha(1f).setDuration(250).start();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = getSharedPreferences("prefs", MODE_PRIVATE);
        if (sp.getBoolean("onboarded", false)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_onboarding);
        steps = new View[]{findViewById(R.id.stepLang), findViewById(R.id.stepWelcome),
                findViewById(R.id.stepName), findViewById(R.id.stepPhone), findViewById(R.id.stepEmail),
                findViewById(R.id.stepChoice)};

        findViewById(R.id.etObPassword).setVisibility(View.GONE);
        handleEmailLink(getIntent().getData());
        if (getIntent().getBooleanExtra("goto_welcome", false)) {
            // Après une déconnexion : retour direct à l'écran de connexion, sans repasser par la langue
            chooseLang(sp.getString("lang", "fr"));
        }

        findViewById(R.id.langTn).setOnClickListener(v -> chooseLang("tn"));
        findViewById(R.id.langAr).setOnClickListener(v -> chooseLang("ar"));
        findViewById(R.id.langFr).setOnClickListener(v -> chooseLang("fr"));
        findViewById(R.id.langEn).setOnClickListener(v -> chooseLang("en"));

        findViewById(R.id.btnRegister).setOnClickListener(v -> { haveAccount = false; startGoogleSignIn(); });
        findViewById(R.id.btnHaveAccount).setOnClickListener(v -> { haveAccount = true; startGoogleSignIn(); });
        findViewById(R.id.btnBackWelcome).setOnClickListener(v -> goTo(0));
        findViewById(R.id.btnBackChoice).setOnClickListener(v -> goTo(1));
        findViewById(R.id.btnChoiceEmail).setOnClickListener(v -> { cameFromEmail = true; refreshEmailTexts(); goTo(4); });
        findViewById(R.id.btnChoiceGoogle).setOnClickListener(v -> startGoogleSignIn());
        findViewById(R.id.btnBackName).setOnClickListener(v -> goTo(1));
        findViewById(R.id.btnBackPhone).setOnClickListener(v -> goTo(2));
        findViewById(R.id.btnBackEmail).setOnClickListener(v -> goTo(5));
        if (getIntent().getBooleanExtra("google_done", false)) {
            ((EditText) findViewById(R.id.etObPrenom)).setText(sp.getString("google_given", ""));
            ((EditText) findViewById(R.id.etObNom)).setText(sp.getString("google_family", ""));
            ((EditText) findViewById(R.id.etObEmail)).setText(sp.getString("account_email", ""));
            goTo(2);
        }
        findViewById(R.id.stepWelcome).setOnClickListener(v -> { nextSlide(); startSlideTimer(); });
        findViewById(R.id.btnNameNext).setOnClickListener(v -> {
            String prenom = ((EditText) findViewById(R.id.etObPrenom)).getText().toString().trim();
            String nom = ((EditText) findViewById(R.id.etObNom)).getText().toString().trim();
            if (prenom.isEmpty()) {
                ((EditText) findViewById(R.id.etObPrenom)).setError(t(11));
                return;
            }
            if (nom.isEmpty()) {
                ((EditText) findViewById(R.id.etObNom)).setError(t(11));
                return;
            }
            sp.edit().putString("my_name", prenom + " " + nom)
                    .putString("my_prenom", prenom).putString("my_nom", nom).apply();
            goTo(3);
        });

        findViewById(R.id.btnPhoneNext).setOnClickListener(v -> {
            String phone = ((EditText) findViewById(R.id.etObPhone)).getText().toString().replace(" ", "");
            if (!phone.matches("\\+?\\d{8,15}")) {
                ((EditText) findViewById(R.id.etObPhone)).setError(t(12));
                return;
            }
            sp.edit().putString("my_tel", phone).apply();
            SyncManager.pushProfile(this);
            SyncManager.pushAllContacts(this);
            finishOnboarding();
        });

        findViewById(R.id.btnEmailDone).setOnClickListener(v -> {
            if (linkSent) {
                String pasted = ((EditText) findViewById(R.id.etObPassword)).getText().toString();
                String oob = extractOobCode(pasted);
                String email2 = sp.getString("pending_email", ((EditText) findViewById(R.id.etObEmail)).getText().toString().trim());
                if (oob == null) {
                    ((EditText) findViewById(R.id.etObPassword)).setError(
                            lang.equals("tn") || lang.equals("ar") ? "رابط غير صحيح" : lang.equals("en") ? "Invalid link" : "Lien invalide");
                    return;
                }
                setBusy(true);
                new Thread(() -> {
                    try {
                        AuthClient.Session session = AuthClient.signInWithEmailLink(email2, oob);
                        runOnUiThread(() -> {
                            if (haveAccount && session.isNew) {
                                new Thread(() -> AuthClient.deleteAccount(session.idToken)).start();
                                setBusy(false);
                                noAccountMessage();
                        goTo(1);
                                return;
                            }
                            afterServerAuth(session, "", "");
                        });
                    } catch (Exception e) {
                        String c = e instanceof AuthClient.AuthException
                                ? ((AuthClient.AuthException) e).code : "NETWORK:" + e.getClass().getSimpleName();
                        runOnUiThread(() -> { setBusy(false); authError(c); });
                    }
                }).start();
                return;
            }
            String email = ((EditText) findViewById(R.id.etObEmail)).getText().toString().trim();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                ((EditText) findViewById(R.id.etObEmail)).setError(t(13));
                return;
            }
            if (AuthClient.TEST_MODE) {
                setBusy(true);
                new Thread(() -> {
                    try {
                        AuthClient.Session session = AuthClient.signInWithEmailLink(email, "test");
                        runOnUiThread(() -> afterServerAuth(session, "", ""));
                    } catch (Exception e) {
                        runOnUiThread(() -> { setBusy(false); authError("NETWORK"); });
                    }
                }).start();
                return;
            }
            setBusy(true);
            new Thread(() -> {
                try {
                    AuthClient.sendSignInLink(email);
                    sp.edit().putString("pending_email", email).putBoolean("pending_have_account", haveAccount).apply();
                    runOnUiThread(() -> { setBusy(false); showLinkSent(email); });
                } catch (Exception e) {
                    String code = e instanceof AuthClient.AuthException
                            ? ((AuthClient.AuthException) e).code : "NETWORK:" + e.getClass().getSimpleName();
                    runOnUiThread(() -> { setBusy(false); authError(code); });
                }
            }).start();
        });
        findViewById(R.id.btnEmailSkip).setVisibility(View.GONE);

        // Pré-remplir avec les infos déjà connues
        ((EditText) findViewById(R.id.etObPrenom)).setText(sp.getString("my_prenom", ""));
        ((EditText) findViewById(R.id.etObNom)).setText(sp.getString("my_nom", ""));
        setupCountryDetection();
        for (int fid : new int[]{R.id.etObPrenom, R.id.etObNom, R.id.etObPhone, R.id.etObEmail}) {
            EditText et = findViewById(fid);
            et.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                public void onTextChanged(CharSequence s, int a, int b, int c) { }
                public void afterTextChanged(android.text.Editable s) { et.setError(null); }
            });
        }
        String tel = sp.getString("my_tel", "");
        if (!tel.isEmpty()) ((EditText) findViewById(R.id.etObPhone)).setText(tel);
        String acc = sp.getString("account_email", sp.getString("my_email", ""));
        ((EditText) findViewById(R.id.etObEmail)).setText(acc);

        buildDots();

        // Restaurer l'étape après une recréation (un seul appui suffit)
        if (savedInstanceState != null) {
            String savedLang = savedInstanceState.getString("lang", null);
            int savedStep = savedInstanceState.getInt("step", 0);
            if (savedLang != null && savedStep > 0) {
                lang = savedLang;
                applyTexts();
                slide = savedInstanceState.getInt("slide", 0);
                showSlide();
                steps[0].setVisibility(View.GONE);
                steps[savedStep].setVisibility(View.VISIBLE);
                current = savedStep;
                buildDots();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("step", current);
        out.putInt("slide", slide);
        out.putString("lang", lang);
    }

    private void chooseLang(String l) {
        lang = l;
        sp.edit().putString("lang", l).apply();
        applyTexts();
        slide = 0;
        showSlide();
        goTo(1);
    }

    private void applyTexts() {
        // La langue de l'application est appliquée à la fin (évite la recréation qui réinitialise l'étape)
        ((TextView) findViewById(R.id.tvEmailTitle)).setText(t(0));
        ((TextView) findViewById(R.id.tvEmailSub)).setText(t(1));
        ((TextView) findViewById(R.id.tvNameTitle)).setText(t(4));
        ((EditText) findViewById(R.id.etObPrenom)).setHint(
                lang.equals("tn") ? "الاسم" : lang.equals("ar") ? "الاسم" : lang.equals("en") ? "First name" : "Prénom");
        ((EditText) findViewById(R.id.etObNom)).setHint(
                lang.equals("tn") ? "اللقب" : lang.equals("ar") ? "اللقب" : lang.equals("en") ? "Last name" : "Nom");
        String back = lang.equals("tn") ? "رجوع" : lang.equals("ar") ? "رجوع" : lang.equals("en") ? "← Back" : "← Retour";
        ((TextView) findViewById(R.id.btnBackWelcome)).setText(back);
        ((TextView) findViewById(R.id.btnBackName)).setText(back);
        ((TextView) findViewById(R.id.btnBackPhone)).setText(back);
        ((TextView) findViewById(R.id.btnBackEmail)).setText(back);
        applyChoiceTexts();
        ((TextView) findViewById(R.id.btnNameNext)).setText(t(2));
        ((TextView) findViewById(R.id.tvPhoneTitle)).setText(t(5));
        ((TextView) findViewById(R.id.tvPhoneSub)).setText(t(6));
        ((TextView) findViewById(R.id.btnPhoneNext)).setText(t(2));
        ((TextView) findViewById(R.id.btnEmailDone)).setText(t(8));
        ((TextView) findViewById(R.id.btnEmailSkip)).setText(t(9));
        ((TextView) findViewById(R.id.btnRegister)).setText(
                lang.equals("tn") ? "قيد معانا توا" : lang.equals("ar") ? "سجّل معنا الآن" : lang.equals("en") ? "Create my account" : "Créer un compte");
        ((TextView) findViewById(R.id.btnHaveAccount)).setText(
                lang.equals("tn") ? "سي ديجا عندي كونط" : lang.equals("ar") ? "لدي حساب بالفعل" : lang.equals("en") ? "I already have an account" : "J'ai déjà un compte");
    }

    private void goTo(int step) {
        View from = steps[current];
        View to = steps[step];
        if (step == current) {
            // Déjà sur cet écran (ex. refus de connexion) : ne pas l'animer vers invisible
            to.animate().cancel();
            to.setVisibility(View.VISIBLE);
            to.setAlpha(1f);
            to.setTranslationX(0f);
            buildDots();
            if (step == 1) { showSlide(); startSlideTimer(); }
            return;
        }
        to.setVisibility(View.VISIBLE);
        to.setAlpha(0f);
        to.setTranslationX(60f);
        to.animate().alpha(1f).translationX(0f).setDuration(280).start();
        from.animate().alpha(0f).translationX(-60f).setDuration(220)
                .withEndAction(() -> from.setVisibility(View.GONE)).start();
        current = step;
        buildDots();
        if (step == 1) startSlideTimer(); else stopSlideTimer();
    }

    private void buildDots() {
        LinearLayout row = findViewById(R.id.dotsRow);
        row.removeAllViews();
        for (int i = 0; i < steps.length; i++) {
            TextView d = new TextView(this);
            d.setText("●");
            d.setTextSize(i == current ? 14 : 10);
            d.setTextColor(i == current ? 0xFFFFFFFF : 0x66FFFFFF);
            d.setPadding(6, 0, 6, 0);
            row.addView(d);
        }
    }

    private boolean haveAccount = false;
    private boolean emailKnown = false;
    private boolean cameFromEmail = false;

    private void applyChoiceTexts() {
        String l = lang;
        ((TextView) findViewById(R.id.tvChoiceTitle)).setText(haveAccount
                ? (l.equals("tn") ? "أهلا بيك من جديد" : l.equals("ar") ? "مرحباً بعودتك" : l.equals("en") ? "Welcome back" : "Bon retour")
                : (l.equals("tn") ? "اعمل كونط جديد" : l.equals("ar") ? "أنشئ حسابك" : l.equals("en") ? "Create your account" : "Créez votre compte"));
        ((TextView) findViewById(R.id.tvChoiceSub)).setText(haveAccount
                ? (l.equals("tn") ? "اختار كيفاش تحب تفتح حسابك" : l.equals("ar") ? "اختر طريقة فتح حسابك" : l.equals("en") ? "Choose how to sign in" : "Choisissez comment vous connecter")
                : (l.equals("tn") ? "اختار كيفاش تحب تسجّل" : l.equals("ar") ? "اختر طريقة التسجيل" : l.equals("en") ? "Choose how to sign up" : "Choisissez comment vous inscrire"));
        ((TextView) findViewById(R.id.btnChoiceEmail)).setText(haveAccount
                ? (l.equals("tn") ? "افتح حسابي بـ Email" : l.equals("ar") ? "فتح الحساب بالبريد الإلكتروني" : l.equals("en") ? "Sign in with Email" : "Se connecter avec Email")
                : (l.equals("tn") ? "سجّل بـ Email" : l.equals("ar") ? "التسجيل بالبريد الإلكتروني" : l.equals("en") ? "Sign up with Email" : "S'inscrire avec Email"));
        ((TextView) findViewById(R.id.tvChoiceGoogle)).setText(haveAccount
                ? (l.equals("tn") ? "افتح حسابي بـ Google" : l.equals("ar") ? "فتح الحساب بـ Google" : l.equals("en") ? "Sign in with Google" : "Se connecter avec Google")
                : (l.equals("tn") ? "سجّل بـ Google" : l.equals("ar") ? "التسجيل بـ Google" : l.equals("en") ? "Sign up with Google" : "S'inscrire avec Google"));
        ((TextView) findViewById(R.id.btnBackChoice)).setText(
                l.equals("tn") ? "رجوع" : l.equals("ar") ? "رجوع" : l.equals("en") ? "Back" : "Retour");
    }

    // Connexion Google native (Credential Manager) : sélecteur de compte Google
    private void showLinkSent(String email) {
        String m = lang.equals("tn") ? "بعثنالك رابط دخول على " + email + ". انسخ الرابط من الإيميل والصقو هنا."
                : lang.equals("ar") ? "أرسلنا رابط دخول إلى " + email + ". انسخ الرابط من البريد والصقه هنا."
                : lang.equals("en") ? "Sign-in link sent to " + email + ". Copy the link from your email and paste it here."
                : "Lien de connexion envoyé à " + email + ". Copiez le lien depuis votre e-mail et collez-le ici.";
        ((TextView) findViewById(R.id.tvEmailSub)).setText(m);
        EditText paste = findViewById(R.id.etObPassword);
        paste.setVisibility(View.VISIBLE);
        paste.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        paste.setHint(lang.equals("tn") ? "الصق رابط الدخول هنا" : lang.equals("ar") ? "الصق رابط الدخول هنا"
                : lang.equals("en") ? "Paste the sign-in link here" : "Collez le lien de connexion ici");
        ((TextView) findViewById(R.id.btnEmailDone)).setText(
                lang.equals("tn") ? "أكّد الرابط" : lang.equals("ar") ? "تأكيد الرابط"
                : lang.equals("en") ? "Confirm link" : "Valider le lien");
        linkSent = true;
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }

    private boolean linkSent = false;

    private String extractOobCode(String text) {
        if (text == null) return null;
        String t = text.trim();
        int i = t.indexOf("oobCode=");
        if (i < 0) {
            int j = t.indexOf("link=");
            if (j >= 0) {
                String inner = t.substring(j + 5);
                int amp = inner.indexOf('&');
                if (amp >= 0) inner = inner.substring(0, amp);
                try { inner = java.net.URLDecoder.decode(inner, "UTF-8"); } catch (Exception ignored) { }
                i = inner.indexOf("oobCode=");
                if (i >= 0) t = inner; else return null;
            } else return null;
        }
        String code = t.substring(i + 8);
        int amp = code.indexOf('&');
        if (amp >= 0) code = code.substring(0, amp);
        try { code = java.net.URLDecoder.decode(code, "UTF-8"); } catch (Exception ignored) { }
        return code.isEmpty() ? null : code;
    }

    private void handleEmailLink(android.net.Uri data) {
        if (data == null) return;
        String oob = data.getQueryParameter("oobCode");
        if (oob == null) {
            String link = data.getQueryParameter("link");
            if (link != null) oob = android.net.Uri.parse(link).getQueryParameter("oobCode");
        }
        if (oob == null || oob.isEmpty()) return;
        String email = sp.getString("pending_email", "");
        if (email.isEmpty()) {
            goTo(4);
            Toast.makeText(this, t(7), Toast.LENGTH_LONG).show();
            return;
        }
        haveAccount = sp.getBoolean("pending_have_account", false);
        final String code = oob;
        setBusy(true);
        new Thread(() -> {
            try {
                AuthClient.Session session = AuthClient.signInWithEmailLink(email, code);
                runOnUiThread(() -> {
                    if (haveAccount && session.isNew) {
                        new Thread(() -> AuthClient.deleteAccount(session.idToken)).start();
                        setBusy(false);
                        noAccountMessage();
                        goTo(1);
                        return;
                    }
                    afterServerAuth(session, "", "");
                });
            } catch (Exception e) {
                String c = e instanceof AuthClient.AuthException
                        ? ((AuthClient.AuthException) e).code : "NETWORK:" + e.getClass().getSimpleName();
                runOnUiThread(() -> { setBusy(false); authError(c); });
            }
        }).start();
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleEmailLink(intent.getData());
    }

    private void authError(String code) {
        String m;
        if (code.contains("EMAIL_EXISTS")) m = lang.equals("tn") ? "الإيميل هذا عندو كونط. ادخل بـ «عندي كونط»."
                : lang.equals("ar") ? "هذا البريد له حساب. ادخل من «عندي حساب»."
                : lang.equals("en") ? "This email already has an account. Sign in instead."
                : "Cet e-mail a déjà un compte. Connectez-vous.";
        else if (code.contains("INVALID") || code.contains("NOT_FOUND") || code.contains("WRONG"))
            m = lang.equals("tn") ? "الإيميل ولا كلمة السر غالطة."
                : lang.equals("ar") ? "البريد أو كلمة المرور غير صحيحة."
                : lang.equals("en") ? "Wrong email or password."
                : "E-mail ou mot de passe incorrect.";
        else if (code.contains("WEAK")) m = lang.equals("tn") ? "كلمة السر قصيرة: 6 حروف على الأقل."
                : lang.equals("ar") ? "كلمة المرور قصيرة: 6 أحرف على الأقل."
                : lang.equals("en") ? "Password too short: 6 characters minimum."
                : "Mot de passe trop court : 6 caractères minimum.";
        else m = (lang.equals("tn") ? "مشكلة في الاتصال بالخادم. تأكد من الأنترنت."
                : lang.equals("ar") ? "مشكلة في الاتصال بالخادم. تحقق من الإنترنت."
                : lang.equals("en") ? "Server connection problem. Check your internet."
                : "Problème de connexion au serveur. Vérifiez Internet.") + " (" + code + ")";
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }

    private void refreshEmailTexts() {
        ((TextView) findViewById(R.id.tvEmailTitle)).setText(haveAccount ? t(18) : t(7));
        ((TextView) findViewById(R.id.tvEmailSub)).setText(t(1));
        ((TextView) findViewById(R.id.btnEmailDone)).setText(
                lang.equals("tn") ? "ابعثلي رابط الدخول" : lang.equals("ar") ? "أرسل لي رابط الدخول"
                : lang.equals("en") ? "Email me a sign-in link" : "Recevoir un lien de connexion");
    }

    private void setBusy(boolean busy) {
        findViewById(R.id.btnEmailDone).setEnabled(!busy);
        findViewById(R.id.btnChoiceGoogle).setEnabled(!busy);
        ((TextView) findViewById(R.id.btnEmailDone)).setText(busy ? "…" : (lang.equals("tn") ? "ابعثلي رابط الدخول" : lang.equals("ar") ? "أرسل لي رابط الدخول" : lang.equals("en") ? "Email me a sign-in link" : "Recevoir un lien de connexion"));
    }

    // Après authentification serveur : charge le profil, sinon demande nom + téléphone
    private void afterServerAuth(AuthClient.Session session, String given, String family) {
        SyncManager.saveSession(this, session);
        new Thread(() -> {
            try {
                String[] prof = AuthClient.loadProfile(session);
                runOnUiThread(() -> {
                    setBusy(false);
                    if (prof != null && !prof[2].isEmpty() && haveAccount) {
                        sp.edit().putString("my_prenom", prof[0]).putString("my_nom", prof[1])
                                .putString("my_name", (prof[0] + " " + prof[1]).trim())
                                .putString("my_tel", prof[2])
                                .putString("my_email", prof[3].isEmpty() ? session.email : prof[3])
                                .putString("account_email", session.email).apply();
                        SyncManager.pullContacts(this, null);
                        finishOnboarding();
                    } else {
                        // Inscription : toujours demander prénom, nom et téléphone
                        // (pré-remplis si un profil existe déjà pour ce compte)
                        String g = given, f = family;
                        if (prof != null && !prof[2].isEmpty()) {
                            g = prof[0];
                            f = prof[1];
                            ((EditText) findViewById(R.id.etObPhone)).setText(prof[2]);
                        }
                        final String givenF = g, familyF = f;
                        sp.edit().putString("my_email", session.email)
                                .putString("account_email", session.email).apply();
                        ((EditText) findViewById(R.id.etObPrenom)).setText(givenF);
                        ((EditText) findViewById(R.id.etObNom)).setText(familyF);
                        ((EditText) findViewById(R.id.etObEmail)).setText(session.email);
                        goTo(2);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> { setBusy(false); authError("NETWORK"); });
            }
        }).start();
    }

    private void startGoogleSignIn() {
        if (AuthClient.TEST_MODE) {
            setBusy(true);
            new Thread(() -> {
                try {
                    AuthClient.Session session = AuthClient.signInWithGoogle("test");
                    runOnUiThread(() -> {
                        if (haveAccount && session.isNew) {
                            setBusy(false);
                            noAccountMessage();
                            goTo(1);
                            return;
                        }
                        afterServerAuth(session, "Mohamed", "Gharsalli");
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> { setBusy(false); authError("NETWORK"); });
                }
            }).start();
            return;
        }
        if (GoogleAuth.WEB_CLIENT_ID.startsWith("WEB_CLIENT_ID")) {
            android.widget.Toast.makeText(this, R.string.google_setup, android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        try {
        com.google.android.libraries.identity.googleid.GetGoogleIdOption option =
                new com.google.android.libraries.identity.googleid.GetGoogleIdOption.Builder()
                        .setServerClientId(GoogleAuth.WEB_CLIENT_ID)
                        .setFilterByAuthorizedAccounts(false)
                        .build();
        androidx.credentials.GetCredentialRequest request =
                new androidx.credentials.GetCredentialRequest.Builder()
                        .addCredentialOption(option)
                        .build();
        androidx.credentials.CredentialManager manager = androidx.credentials.CredentialManager.Companion.create(this);
        manager.getCredentialAsync(this, request, null,
                androidx.core.content.ContextCompat.getMainExecutor(this),
                new androidx.credentials.CredentialManagerCallback<androidx.credentials.GetCredentialResponse, androidx.credentials.exceptions.GetCredentialException>() {
                    @Override
                    public void onResult(androidx.credentials.GetCredentialResponse result) {
                        try {
                            com.google.android.libraries.identity.googleid.GoogleIdTokenCredential cred =
                                    com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(result.getCredential().getData());
                            String given = cred.getGivenName() != null ? cred.getGivenName() : "";
                            String family = cred.getFamilyName() != null ? cred.getFamilyName() : "";
                            String idToken = cred.getIdToken();
                            setBusy(true);
                            new Thread(() -> {
                                try {
                                    AuthClient.Session session = AuthClient.signInWithGoogle(idToken);
                                    runOnUiThread(() -> {
                                        if (haveAccount && session.isNew) {
                                            new Thread(() -> AuthClient.deleteAccount(session.idToken)).start();
                                            setBusy(false);
                                            noAccountMessage();
                                            goTo(1);
                                            return;
                                        }
                                        afterServerAuth(session, given, family);
                                    });
                                } catch (Exception e) {
                                    String code = e instanceof AuthClient.AuthException
                                            ? ((AuthClient.AuthException) e).code : "NETWORK:" + e.getClass().getSimpleName();
                                    runOnUiThread(() -> { setBusy(false); authError(code); });
                                }
                            }).start();
                        } catch (Exception e) {
                            android.widget.Toast.makeText(OnboardingActivity.this, R.string.google_ko, android.widget.Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onError(androidx.credentials.exceptions.GetCredentialException e) {
                        String detail = e.getClass().getSimpleName();
                        if (e.getMessage() != null && !e.getMessage().isEmpty()) detail += " : " + e.getMessage();
                        android.widget.Toast.makeText(OnboardingActivity.this,
                                getString(R.string.google_ko) + " (" + detail + ")",
                                android.widget.Toast.LENGTH_LONG).show();
                    }
                });
        } catch (Throwable t) {
            android.widget.Toast.makeText(this,
                    getString(R.string.google_ko) + " (" + t.getClass().getSimpleName() + ")",
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onBackPressed() {
        if (current == 1) goTo(0);
        else if (current == 5) goTo(1);
        else if (current == 2) goTo(1);
        else if (current == 3) goTo(2);
        else if (current == 4) goTo(5);
        else super.onBackPressed();
    }

    // Détection automatique du pays (SIM / réseau) + mise à jour pendant la saisie
    private void setupCountryDetection() {
        EditText et = findViewById(R.id.etObPhone);
        String iso = null;
        try {
            android.telephony.TelephonyManager tm = (android.telephony.TelephonyManager) getSystemService(TELEPHONY_SERVICE);
            if (tm != null) {
                iso = tm.getSimCountryIso();
                if (iso == null || iso.isEmpty()) iso = tm.getNetworkCountryIso();
            }
        } catch (Exception ignored) { }
        if (iso == null || iso.isEmpty()) iso = java.util.Locale.getDefault().getCountry();
        String dial = dialForIso(iso);
        if (sp.getString("my_tel", "").isEmpty() && dial != null) {
            et.setText(dial);
            et.setSelection(dial.length());
        }
        updateCountryLabel(et.getText().toString());
        et.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable s) { updateCountryLabel(s.toString()); }
        });
    }

    private String dialForIso(String iso) {
        if (iso == null) return null;
        for (String[] c : FormActivity.COUNTRY_DATA)
            if (c[0].equalsIgnoreCase(iso)) return c[2];
        return null;
    }

    private void updateCountryLabel(String phone) {
        String d = phone.replaceAll("[\\s.\\-()]", "");
        String best = null; int bestLen = 0;
        for (String[] c : FormActivity.COUNTRY_DATA) {
            if (d.startsWith(c[2]) && c[2].length() > bestLen) { best = c[0] + "|" + c[1]; bestLen = c[2].length(); }
        }
        TextView tv = findViewById(R.id.tvCountry);
        if (best != null) {
            String[] parts = best.split("\\|");
            tv.setText(flagEmoji(parts[0]) + "  " + parts[1]);
        } else {
            tv.setText("");
        }
    }

    private static String flagEmoji(String iso) {
        StringBuilder sb = new StringBuilder();
        for (char ch : iso.toUpperCase().toCharArray())
            sb.appendCodePoint(0x1F1E6 + (ch - 'A'));
        return sb.toString();
    }

    private void noAccountMessage() {
        String m = lang.equals("tn") ? "ما فماش كونط بالإيميل هذا. اعمل كونط جديد."
                : lang.equals("ar") ? "لا يوجد حساب بهذا البريد. أنشئ حساباً جديداً."
                : lang.equals("en") ? "No account with this email. Create an account."
                : "Aucun compte avec cet e-mail. Créez un compte.";
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }

    // Un compte existe déjà sur cet appareil : on y entre directement, sans redemander les informations
    private boolean hasExistingAccount() {
        return !sp.getString("my_tel", "").isEmpty()
                && !sp.getString("my_name", "").isEmpty();
    }

    private void finishOnboarding() {
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                androidx.core.os.LocaleListCompat.forLanguageTags(lang.equals("tn") ? "ar-TN" : lang));
        sp.edit().putBoolean("onboarded", true).apply();
        Toast.makeText(this, t(14) + " " + sp.getString("my_name", ""), Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
