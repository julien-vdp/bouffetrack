<p align="center">
  <img src="docs/assets/icon.png" width="96" alt="Icône Bouffetrack" />
</p>

# Bouffetrack — Suivi alimentaire Android (gratuit, local-first & IA)

<p align="center">
  <img src="docs/assets/meal_hero.jpg" width="600" alt="Aperçu Bouffetrack" />
</p>

Application Android moderne de suivi alimentaire global (**calories, macronutriments, fibres, qualité Nutri-Score & NOVA**), sans pub, sans compte obligatoire et 100 % local-first.

## Fonctionnalités

- **Suivi global quotidien** : calories, protéines, glucides, lipides, fibres, sucres, sel, **score de qualité sur 100** et part d'aliments ultra-transformés (**NOVA 4**).
- **Scan de codes-barres** (CameraX + ML Kit) connecté à **Open Food Facts** (avec mise en cache locale).
- **Reconnaissance de plats par Photo IA** : prends une photo (ou choisis dans ta galerie), **Gemini 2.5 Flash** décompose l'assiette en aliments avec poids, macros, Nutri-Score et NOVA estimés, modifiables en un tap avant validation.
- **Recherche locale hors-ligne** : table d'aliments bruts français issue d'**ANSES Ciqual** pré-chargée + favoris + recherche Open Food Facts en ligne + saisie manuelle.
- **Bilan & tendances (7j / 30j)** : graphique d'évolution calorique, moyennes macros et qualité.
- **Google Health (Health Connect)** : remontée automatique des **pas**, **calories actives brûlées**, **dernier poids** (et variation sur 7j/30j) + synchronisation optionnelle des repas vers Health Connect.
- **Export CSV simple** : export compatible Excel / LibreOffice (UTF-8 BOM, séparateur `;`) via le sélecteur de fichiers Android.
- **Mises à jour via GitHub Releases** : vérification intégrée dans les réglages (et compatible **Obtainium**).

## Stack technique

- **Kotlin 2.1+** · Coroutines & Flow · `kotlinx.serialization`
- **Jetpack Compose** + **Material 3** (Dynamic Color & Dark Mode)
- **Room (SQLite)** + **DataStore Preferences**
- **Hilt** (Injection de dépendances)
- **Ktor Client (OkHttp)**
- **CameraX** + **ML Kit Barcode Scanning**
- **Coil 3**

---

## Démarrage rapide (obtenir ton APK via GitHub)

1. **Crée un dépôt GitHub** (public ou privé) et pousse ce projet :
   ```bash
   git init -b main
   git add .
   git commit -m "Initial commit: Bouffetrack Android MVP"
   gh repo create bouffetrack --private --source=. --remote=origin --push
   ```
2. **Déclenche la première release APK** :
   ```bash
   git tag v0.1.0
   git push origin v0.1.0
   ```
3. **GitHub Actions** compile automatiquement les tests unitaires et l'APK release, puis le publie dans **Releases** (`Bouffetrack-v0.1.0.apk`).
4. Installe l'APK sur ton téléphone Android. Pour les mises à jour suivantes, crée simplement un nouveau tag (`v0.2.0`, etc.) : l'app détecte la nouvelle version depuis **Réglages → Vérifier les mises à jour** (ou automatiquement via [Obtainium](https://github.com/ImranR98/Obtainium)).

### Option recommandée : garder la même signature APK entre les mises à jour

Pour pouvoir installer chaque nouvelle version **par-dessus l'ancienne sans désinstaller** (et conserver ta base locale), génère une seule fois ton keystore Android :

```bash
keytool -genkey -v -keystore release.keystore -alias bouffetrack \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 release.keystore
```

Puis ajoute ces 4 secrets dans **Settings → Secrets and variables → Actions** de ton dépôt GitHub :
- `ANDROID_KEYSTORE_BASE64` (sortie de la commande `base64`)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS` (`bouffetrack`)
- `ANDROID_KEY_PASSWORD`

---

## Activer l'analyse photo par IA (100 % gratuit)

1. Rends-toi sur [Google AI Studio](https://aistudio.google.com/apikey) et crée une clé API gratuite (aucune carte bancaire requise pour le tier gratuit).
2. Dans l'app **Bouffetrack → Réglages → IA Photo de plat**, colle ta clé et enregistre.
3. La clé reste stockée uniquement sur ton téléphone.

---

## Importer la table complète ANSES Ciqual (3 000+ aliments)

Un jeu de ~65 aliments bruts courants est déjà embarqué dans `app/src/main/assets/ciqual_foods.json`. Pour intégrer la table complète ANSES Ciqual :

1. Télécharge la table officielle sur [ciqual.anses.fr](https://ciqual.anses.fr/) (export CSV).
2. Lance :
   ```bash
   python3 scripts/import_ciqual.py --csv Table_Ciqual.csv --out app/src/main/assets/ciqual_foods.json
   ```
3. Recompile l'APK.
