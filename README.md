# Carnet de Contacts

Application Android de gestion de contacts avec comptes réels et synchronisation cloud.

## Aperçu

| Accueil | Liste | Ma carte | Détails |
|---|---|---|---|
| ![Accueil](docs/screenshots/accueil.png) | ![Liste](docs/screenshots/liste.png) | ![Ma carte](docs/screenshots/ma-carte.png) | ![Détails](docs/screenshots/details.png) |

Le **Code MAG** (Mohamed Amine Gharsalli), le code circulaire de la carte personnelle, s'inspire du parachute de la sonde Perseverance de la NASA (2021), dont les anneaux orange et blanc codent un message en binaire : ici, arc blanc = 1 et vide = 0, avec correction Reed-Solomon et contrôle CRC16 pour une lecture fiable même inclinée.

## Fonctionnalités

- **Comptes réels Firebase** : inscription et connexion par Google uniquement (Credential Manager natif, deux gestes). Google vérifie l'identité du titulaire ; un compte Google jamais inscrit est refusé en mode « J'ai déjà un compte ».
- **Synchronisation cloud** : profil et contacts enregistrés dans Firestore sous `users/{uid}` ; règles de sécurité limitées au propriétaire. SQLite sert de cache hors-ligne, chaque modification est envoyée au serveur et la liste est fusionnée au retour sur l'écran.
- **Code MAG** : carte personnelle et fiches contacts encodées en Code MAG, code circulaire propre à l'application créé par Mohamed Amine Gharsalli (anneaux concentriques, correction Reed-Solomon, contrôle CRC16, logo au centre), avec scanner caméra intégré qui décode même incliné, avec reflet, et en scène extrême à faible contraste. Partage en texte et écriture NFC (vCard).
- **Gestion complète** : ajout/modification/suppression avec validation, photo caméra ou galerie, prévention des doublons, favoris, catégories, recherche instantanée, index A–Z + # (tri insensible aux accents et aux symboles), appels/SMS/e-mails par intents implicites.
- **Saisie téléphonique intelligente** : le numéro se tape en continu, le pays est détecté dès l'indicatif (+216…), le regroupement des chiffres est automatique et la longueur nationale attendue est contrôlée par pays (8 chiffres pour la Tunisie, etc.) avec indication en direct ; un numéro sans indicatif affiche « 🌐 ? » et demande le pays.
- **Opérateur automatique** : la fiche contact affiche l'opérateur déduit du préfixe du numéro (Tunisie Telecom, Ooredoo, Orange et préfixes de plusieurs pays), avec la mention « selon le préfixe » ; à défaut, le pays est affiché.
- **Import des contacts du téléphone** : en un toucher depuis les préférences ; doublons ignorés même sous une autre forme du numéro, e-mail repris quand il existe.
- **Blocage de numéros** : un contact bloqué disparaît de la liste et de la recherche ; écran « Numéros bloqués » dans les préférences pour débloquer ou supprimer ; le blocage est synchronisé avec le compte.
- **Recherche intelligente** : un numéro inconnu affiche le nom partagé par son propriétaire, uniquement avec son accord (opt-in) ; le répertoire se consulte par numéro complet, sans liste.
- **Quatre langues** : tunisien, arabe, français, anglais, avec bascule RTL et police Cairo. Les numéros restent lisibles de gauche à droite en arabe.
- **Finition** : mode sombre, tri A–Z/Z–A, export/import JSON sans doublons, pays détecté automatiquement parmi 193 indicatifs, animations d'interface (cartes qui apparaissent en fondu montant, boutons qui réagissent au toucher), crédit du développeur au bas des écrans.

## Technique

- Android natif (Java), 10 activités, layouts XML, `ListView` + `SimpleAdapter`
- SQLite (`SQLiteOpenHelper`) + `SharedPreferences`
- Firebase Authentication et Firestore via les API REST officielles (`HttpURLConnection` + JSON) — aucune dépendance Firebase SDK
- ZXing (Reed-Solomon), Credential Manager + Google Identity pour la connexion Google
- Tests automatisés Robolectric (parcours, interface, caméra, décodage, recherche intelligente, import, blocage) et intégration continue GitHub Actions

## Configuration

1. Créez un projet Firebase, activez Authentication (Google) et Firestore.
2. Publiez les règles Firestore : accès en lecture/écriture uniquement à `users/{uid}/**` pour l'utilisateur authentifié correspondant, et `directory/{num}` consultable par numéro complet par les utilisateurs authentifiés (écriture réservée au propriétaire du numéro).
3. Renseignez `API_KEY` et `PROJECT_ID` dans `AuthClient.java`, et le client OAuth Web dans `GoogleAuth.java` (clients Android + Web créés dans Google Cloud Console avec le package `com.example.carnet` et l'empreinte SHA-1 de votre clé de signature).

## Structure

```
app/src/main/java/com/example/carnet/
├── SplashActivity / OnboardingActivity   premier lancement et authentification Google
├── MainActivity                          accueil
├── FormActivity                          ajout / modification, scan du Code MAG
├── ContactListActivity                   liste, recherche, recherche intelligente
├── DetailsActivity                       fiche contact
├── MaCarteActivity                       carte personnelle + Code MAG + NFC
├── PrefsActivity                         thème, tri, langue, sauvegarde, déconnexion
├── BlockedActivity                       numéros bloqués
├── PhoneImport                           import des contacts du téléphone
├── PhoneRules / OperatorDetector         règles téléphoniques par pays et opérateur par préfixe
├── CircularCode / CircularScanActivity   Code MAG et scanner
├── AuthClient / SyncManager              serveur Firebase et synchronisation
└── DbHelper / Contact                    SQLite local
```

Développeur : Mohamed Amine Gharsalli
