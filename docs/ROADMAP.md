# ROADMAP.md — Suivi d'Avancement du Projet

> Ce fichier trace l'état exact du développement de **Bonne Fête**. L'agent IA doit le consulter pour savoir où en est le projet et le mettre à jour après chaque étape terminée.

Légende : `[x]` Terminé | `[/]` En cours | `[ ]` À faire

---

## Phase 1 : Socle, Base de Données des Saints, Widget Médiéval & Notifications (`v1.0.0`)
- [x] Initialisation du projet Android `fr.antoinehory.bonnefete` (Kotlin, Jetpack Compose, Material 3, Hilt)
- [x] Intégration du calendrier français des saints (`assets/saints.json`) et persistance locale Room (`SaintEntity`, `SaintDao`, `AppDatabase`, `SaintRepository`)
- [x] Création du thème médiéval enluminé (`BonneFeteTheme`, palette `MedievalBlue` / `AntiqueGold` et police personnalisée `medieval_font.otf`)
- [x] Création du widget d'écran d'accueil (`SaintWidget` avec Jetpack Glance)
- [x] Création du système de notifications quotidiennes (`DailyUpdateWorker`, `NotificationService`) et filtrage par contacts (`ContactService`)
- [x] Création des écrans Compose : `HomeScreen`, `MainScreen` (Paramètres), `SaintsListScreen` (Calendrier annuel) et `InfoScreen` (À propos)

## Phase 2 : Alarmes Exactes, BootReceiver & Épuration du Widget (`v1.1.0`)
- [x] Migration de la planification vers `AlarmManager` (`WorkScheduler` avec `USE_EXACT_ALARM`)
- [x] Ajout de `BootReceiver` pour reprogrammer les alarmes au redémarrage du téléphone
- [x] Suppression du préfixe « Saint / Sainte » sur le widget pour un affichage épuré centré sur le prénom
- [x] Extraction des chaînes de caractères dans `res/values/strings.xml`

## Phase 3 : Documentation Source de Vérité, Migration SDK 37, Correctif Widget Minuit (Samsung A56) & Précision Contacts (`v1.2.0`)
- [x] Mise en place de la documentation modulaire orientée IA sur le modèle de *Mon Simple Journal* :
    - `AGENTS.md`
    - `docs/ARCHITECTURE.md`
    - `docs/CODING_STANDARDS.md`
    - `docs/ROADMAP.md`
    - `docs/DECISIONS.md`
    - `PLAY_STORE.md`
- [x] Mise à niveau du SDK pour conformité Google Play Console :
    - Passage à `compileSdk = 37` et `targetSdk = 37` dans `app/build.gradle.kts` (`versionCode = 3`, `versionName = "1.2.0"`)
    - Nettoyage des dépendances dupliquées et ajout des règles R8 Glance (`ActionCallback`) dans `app/proguard-rules.pro`
    - Sous-échantillonnage de l'image de fond du widget en amont de `provideContent` et ajout de `onCompositionError` (conformité Android 17 / API 37)
- [x] Correction du bug de non-rafraîchissement automatique du widget à minuit (notamment sur Samsung Galaxy A56) :
    - Intégration de `PreferencesGlanceStateDefinition` et `SaintWidget.pushWidgetUpdate()` utilisant `updateAppWidgetState` (`KEY_DATE_KEY`, `KEY_SAINT_NAME`, `KEY_REVISION`) suivi de `widget.update()` pour forcer la recomposition sans avoir besoin de redimensionner le widget
    - Utilisation de `goAsync()` sur `Dispatchers.IO` dans `WidgetRefreshReceiver` + reprogrammation automatique de l'alarme du minuit suivant (`workScheduler.scheduleMidnightRefresh()`)
    - Activation de `updatePeriodMillis="1800000"` dans `saint_widget_info.xml` et écoute de `ACTION_DATE_CHANGED`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED` dans `SaintWidgetReceiver`
    - Initialisation automatique au démarrage de l'application dans `BonneFeteApp` et lors des mises à jour d'application (`ACTION_MY_PACKAGE_REPLACED` dans `BootReceiver`)
- [x] Correction du bug de correspondance des contacts (`"Clément"` ne doit plus notifier pour `"Clémentine"`) :
    - Remplacement du `.contains()` en sous-chaîne par une tokenisation lexicale stricte par mot entier (`doesContactMatchSaint`) dans `ContactService`
    - Gestion des prénoms composés (`Jean-Baptiste`), des épithètes historiques (`François d'Assise`, `Antoine de Padoue`) et exclusion des fêtes non-prénoms (`Jour de l'An`, `Fête Nationale`, etc.)
- [x] Amélioration de la lisibilité du Widget, du texte de notification et de la stabilité sur Android 17 (Pixel 10 Pro XL) :
    - Mise à jour du texte de notification par défaut : *« Aujourd'hui on souhaite une bonne fête à %1$s »* et passage du canal en `IMPORTANCE_HIGH` avec `BigTextStyle`
    - Agrandissement dynamique et amélioration du contraste du texte du Widget (`createFittedTextBitmap` avec contour sombre, ombre portée et mise à l'échelle `ContentScale.Fit` occupant toute la largeur)
    - Correction du double appel `goAsync()` dans `SaintWidgetReceiver.onUpdate()` (car `GlanceAppWidgetReceiver.onUpdate()` l'appelle déjà en interne)
- [x] Mise à jour et validation des tests unitaires JVM (`ContactServiceTest`, `MainViewModelTest`, `SaintRepositoryTest`)

---

## Phase 4 : Personnalisation des Skins du Widget & Rendu Vectoriel/Canvas (`v1.4.0`)
> **Objectif** : Corriger définitivement le rendu cassé/déformé du fond bleu actuel (`widget_background.png`, 10,7 Mo) via un rendu procédural `Canvas` net et adaptatif à tous les ratios, et permettre à l'utilisateur de personnaliser l'apparence du widget depuis les Paramètres.

- [x] **Modèle de configuration & Persistance (`DataStore`)** :
    - [x] Créer `WidgetSkinConfig` (`model/WidgetSkinConfig.kt`) avec `WidgetPresetSkin` (6 presets + `CUSTOM`) et `WidgetFontStyle` (Médiévale + 4 familles système Android)
    - [x] Étendre `UserPreferencesRepository` pour persister `presetId`, `fontStyle`, `backgroundColorArgb`, `backgroundAlpha`, `titleColorArgb`, `nameColorArgb`, `textOutlineColorArgb`, `ornamentColorArgb`, `showFleurDeLis`, `showBorder`, `showTextOutline`
- [x] **Moteur de rendu vectoriel/Canvas du Widget (`widget/WidgetBackgroundRenderer.kt` & `SaintWidget.kt`)** :
    - [x] Remplacer le PNG `R.drawable.widget_background` (10,7 Mo) par un fond généré dynamiquement sur `Canvas` aux dimensions exactes du widget (dégradé subtil + vignettage léger + semis géométrique net de fleurs de lys vectorielles + cadre double filet à coins ornés)
    - [x] Respecter strictement le plafond mémoire Bitmap Android 17 (`calculateWidgetMemoryCapBytes(context)`), gérer `ARGB_8888` pour le mode translucide (Verre Givré) et `RGB_565` lorsque opaque
    - [x] Supporter les 5 polices (`MEDIEVAL`, `SERIF`, `SANS_SERIF`, `CURSIVE`, `MONOSPACE`), les couleurs personnalisées et le contour contrasté (`textOutlineColorArgb`) dans `renderFittedTextBitmap`
    - [x] Nettoyer `res/drawable/widget_background.png` une fois le rendu Canvas validé (gain d'environ 10 Mo sur l'APK/AAB)
- [x] **Synchronisation instantanée Glance (`SaintWidget.pushWidgetUpdate`)** :
    - [x] Injecter l'état / la signature du skin dans `PreferencesGlanceStateDefinition` (`updateAppWidgetState` + `widget.update`) pour que toute modification dans les Paramètres se reflète immédiatement sur l'écran d'accueil sans redimensionnement manuel
    - [x] Mettre à jour `SaintWidgetReceiver`, `WidgetRefreshReceiver`, `DailyUpdateWorker`, `BonneFeteApp`, `BootReceiver` et `MainViewModel` (`preferencesRepository` passé explicitement)
- [x] **Interface de personnalisation dans Paramètres (`MainScreen` & `ui/components/WidgetCustomizationSection.kt`)** :
    - [x] Rendre `MainScreen` scrollable (`verticalScroll`)
    - [x] Ajouter une carte d'aperçu en direct (*Live Preview*) du widget avec le saint du jour et le skin actif (réutilisant le même moteur de rendu `Canvas`)
    - [x] Ajouter le sélecteur horizontal des **6 skins prédéterminés** : *Enluminure Royale*, *Parchemin d'Abbaye*, *Pourpre Impérial*, *Émeraude & Or*, *Minimaliste Moderne*, *Verre Givré*
    - [x] Ajouter le sélecteur de **5 polices** (avec aperçu visuel dans la police correspondante)
    - [x] Ajouter les sélecteurs libres de **couleurs** (fond, titre « Bonne Fête ! », prénom du saint, bordure du texte, cadre & ornements via palette + curseurs HSV + saisie hex `#RRGGBB`), le curseur d'**opacité du fond**, et les interrupteurs d'ornements (**Fleurs de lys**, **Cadre enluminé**, **Contour du texte**)
    - [x] Extraire toutes les nouvelles chaînes de caractères dans `res/values/strings.xml`
- [x] **Tests & Recettage** :
    - [x] Ajouter des tests unitaires JVM pour `WidgetSkinConfig` (`WidgetSkinConfigTest`) et mettre à jour `MainViewModelTest` (`:app:testDebugUnitTest` & `:app:assembleDebug` validés)
    - [x] Recetter le rendu sur appareil réel/émulateur (validation visuelle OK, correctif contraste bordure du titre « Bonne Fête ! » appliqué)
    - [x] Mettre à jour `README.md`, `CHANGELOG.md`, `PLAY_STORE.md` et créer `docs/RELEASE_NOTE_PLAY_CONSOLE.md`
