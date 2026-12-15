package com.example.carnet;

// Connexion Google (OAuth 2.0 + PKCE, sans bibliothèque externe)
// Renseigner CLIENT_ID avec l'identifiant client OAuth « Android » créé dans Google Cloud Console
// (package com.example.carnet + empreinte SHA-1 de la clé de signature).
public class GoogleAuth {
    // Client Android : créé automatiquement par Firebase (package com.example.carnet + SHA-1 de la clé de signature)
    // Client Web (serverClientId pour Credential Manager) :
    public static final String WEB_CLIENT_ID = "485837016672-8b25l0ecqlf0cf5rgqi35llifscpkinn.apps.googleusercontent.com";
}
