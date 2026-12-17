# StopScroll

Appli Android qui bloque les **Reels Instagram** et les **Shorts YouTube** dans les applis officielles.
Dès qu'un lecteur de Reels ou de Shorts s'ouvre (onglet Reels, Reel partagé en DM, Short dans le fil…),
l'appli appuie sur « Retour » à ta place. Le reste d'Instagram et de YouTube fonctionne normalement.

**Reels envoyés en message :** un Reel que tu ouvres depuis une conversation privée est autorisé (option activée par défaut,
désactivable dans l'appli). Si tu fais défiler vers un autre Reel à partir de là, il est bloqué et tu reviens à la conversation.

Elle utilise un service d'accessibilité limité à Instagram et YouTube. Aucune donnée n'est envoyée, il n'y a aucune permission Internet.

## Obtenir l'APK

### Option A : sans ordinateur (GitHub, gratuit)
1. Crée un compte sur github.com puis un nouveau dépôt (privé si tu veux).
2. Envoie-y tout le contenu de ce dossier (bouton « Add file › Upload files », en gardant les sous-dossiers, y compris `.github`).
3. Onglet **Actions** : la compilation « Construire l'APK » démarre toute seule (~3 min).
4. Ouvre l'exécution terminée, télécharge l'artefact **StopScroll-apk** (un .zip qui contient `app-debug.apk`).

### Option B : avec un ordinateur
Ouvre le dossier dans Android Studio, puis **Build › Build APK(s)**.
L'APK se trouve dans `app/build/outputs/apk/debug/`.

## Installer et activer
1. Ouvre l'APK sur ton téléphone et autorise l'installation depuis cette source.
   Play Protect peut afficher un avertissement (appli inconnue) : choisis « Installer quand même ».
2. Lance StopScroll puis touche **Activer dans les réglages d'accessibilité** › StopScroll › active-le.
3. **Interrupteur grisé ?** (Android 13 et plus) Va dans Paramètres › Applications › StopScroll ›
   menu ⋮ en haut à droite › **Autoriser les paramètres restreints**, puis recommence l'étape 2.
4. Certains téléphones (Xiaomi, Huawei, Samsung…) coupent les services en arrière-plan.
   Si le blocage s'arrête tout seul, désactive l'optimisation de batterie pour StopScroll.

## Si Instagram ou YouTube change d'interface
Le blocage repose sur les identifiants internes des écrans Reels et Shorts.
Si une mise à jour les renomme, ajoute les nouveaux dans `REELS_IDS` / `SHORTS_IDS` / `DM_THREAD_IDS` (écran de conversation)
de `app/src/main/java/fr/stopscroll/BlockerService.java`
(l'outil « Layout Inspector » d'Android Studio, ou une appli comme « Developer Assistant », permet de les trouver).
