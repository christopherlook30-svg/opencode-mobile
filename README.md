# OpenCode Mobile

Client Android natif (Kotlin + Jetpack Compose) pour [OpenCode](https://opencode.ai). Il se connecte à un serveur `opencode serve` local (Termux) ou distant et permet de :

- **discuter** avec l'agent, avec streaming par polling ;
- **joindre des fichiers** : photos, PDF, vidéos, audio (8 Mo max par fichier) ;
- **dicter** au lieu d'écrire (moteur de reconnaissance vocale du téléphone) ;
- **choisir le modèle** parmi tous ceux exposés par le serveur, avec filtre « gratuits » ;
- **activer des skills** et demander à l'agent d'en installer ;
- **approuver les autorisations** demandées par l'agent (une fois / toujours / refuser) et **interrompre** une exécution ;
- **piloter l'appareil** via les outils du serveur (shell, Termux:API) — l'app ne demande aucune permission dangereuse.

## Limites connues

- OpenCode ne transmet au modèle que le **texte, les images (PNG/JPEG/GIF/WebP) et les PDF**. Les vidéos et l'audio sont bien envoyés comme pièces jointes, mais le modèle ne les analyse pas.
- « N'importe quelle IA gratuite » dépend des fournisseurs configurés **sur le serveur** : l'app liste les modèles disponibles et ne crée pas d'accès qui n'existe pas.
- L'APK produite par la CI est une **debug** (signature de debug), pas une version Play Store.

## Serveur

```sh
opencode serve --port 4099 --hostname 0.0.0.0
```

Le mot de passe s'affiche au démarrage. Auth : Basic `opencode:<mot de passe>`.

- Serveur sur le même téléphone : `http://127.0.0.1:4099`.
- Serveur sur un PC du réseau : `http://<ip-locale>:4099` (le téléphone et le PC sur le même Wi-Fi).
- Serveur distant : tunnel HTTPS (Cloudflare Tunnel, Tailscale, etc.).

## Compiler

La compilation se fait via GitHub Actions (`.github/workflows/android.yml`) : Java 17, Android SDK 35, Gradle 8.9, puis `:app:assembleDebug`. L'APK est publiée en artefact `opencode-mobile-debug`.

En local, avec un SDK Android installé :

```sh
gradle :app:assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

## Structure

```
app/src/main/java/com/christopherlook/opencodemobile/
├── MainActivity.kt
├── data/Api.kt           # client HTTP (sessions, messages, modèles, skills)
├── data/Attachments.kt   # lecture fichier -> data URI base64
├── data/Prefs.kt         # URL + mot de passe
└── ui/                   # Compose : connexion, sessions, chat, thème
```

## Sécurité

L'URL et le mot de passe sont stockés dans les `SharedPreferences` privées de l'app. Le trafic HTTP en clair est autorisé (`usesCleartextTraffic`) pour joindre un serveur local ; pour un serveur distant, préfère un tunnel HTTPS.
