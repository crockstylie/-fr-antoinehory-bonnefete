# 📋 Changelog - Bonne Fête !

Toutes les modifications notables apportées à ce projet sont documentées dans ce fichier.

---

## [1.4.0] - 2026-12-13

### ✨ Ajouté
- **Personnalisation complète du widget** depuis l'écran **Paramètres** (`MainScreen` désormais scrollable avec `WidgetCustomizationSection`) :
    - **Aperçu en direct (*Live Preview*)** réutilisant le même moteur de rendu `Canvas` que le widget réel.
    - **6 thèmes prédéfinis** : *Enluminure Royale* (défaut), *Parchemin d'Abbaye*, *Pourpre Impérial*, *Émeraude & Or*, *Minimaliste Moderne*, *Verre Givré* (+ bascule automatique en *Personnalisé*).
    - **5 polices d'écriture** : *Médiévale*, *Classique (Serif)*, *Moderne (Sans)*, *Calligraphie*, *Machine*.
    - **Couleurs libres** (palette rapide, curseurs HSV et code `#RRGGBB`) pour le **fond**, le **titre « Bonne Fête ! »**, le **prénom du saint**, la **bordure du texte** et le **cadre & ornements**.
    - **Curseur d'opacité** du fond (mode translucide *Verre Givré* géré en `ARGB_8888`) et interrupteurs d'ornements (**Fleurs de lys**, **Cadre enluminé**, **Contour & ombre du texte**).
    - **Bouton de réinitialisation** et synchronisation instantanée sur l'écran d'accueil via `PreferencesGlanceStateDefinition`.
- **Tests unitaires JVM** : Ajout de `WidgetSkinConfigTest` et extension de `MainViewModelTest`.

### ⚡ Amélioré
- **Rendu vectoriel/Canvas procédural du widget (`WidgetBackgroundRenderer`)** : Remplacement complet de l'image raster `res/drawable/widget_background.png` (10,7 Mo).
    - Zéro déformation ni rognage quel que soit le ratio du widget (`2×1`, `3×1`, `4×1`, `4×2`).
    - Fleurs de lys vectorielles nettes et cadre double filet à coins ornés adaptés aux dimensions exactes.
    - **Allègement d'environ 10 Mo** sur la taille de l'APK/AAB tout en respectant le plafond mémoire Bitmap Android 17 (API 37).
- **Accessibilité (TalkBack)** : Libellés sémantiques fusionnés sur les switchs, sélecteurs de thèmes/polices et lignes de couleur.

### 🐛 Corrigé
- **Contraste de la bordure du titre « Bonne Fête ! »** : Correction du seuil de luminance qui appliquait un contour crème clair au lieu de noir profond autour de l'or vieilli (`#D4AF37`, luminance `0.4493`), et découplage de la couleur du titre par rapport à la couleur du cadre.

---

## [1.3.0] - 2026-12-13 *(version `versionCode = 4` publiée sur le Store)*

### 🐛 Corrigé
- Corrections de bugs divers et stabilisation.

---

## [1.2.0] - 2026-11-10

### ✨ Ajouté
- **Documentation Source de Vérité** : Ajout de `AGENTS.md`, `docs/ARCHITECTURE.md`, `docs/CODING_STANDARDS.md`, `docs/ROADMAP.md`, `docs/DECISIONS.md` et `PLAY_STORE.md`.
- **Compatibilité Android 17 (API 37)** : Mise à niveau de `compileSdk` et `targetSdk` vers `37` pour répondre aux exigences de la Google Play Console, avec sous-échantillonnage Bitmap conforme au plafond mémoire `RemoteViews` d'Android 17 et fallback `onCompositionError`.

### 🐛 Corrigé
- **Rafraîchissement automatique du Widget à minuit (Samsung Galaxy A56 & tous appareils)** :
    - Intégration de `PreferencesGlanceStateDefinition` (`updateAppWidgetState` + `widget.update`) via `SaintWidget.pushWidgetUpdate()` pour forcer la recomposition du widget à minuit sans avoir besoin de le redimensionner manuellement.
    - Ajout de `goAsync()` sur `Dispatchers.IO` et de la reprogrammation automatique de l'alarme du lendemain (`workScheduler.scheduleMidnightRefresh()`) dans `WidgetRefreshReceiver`.
    - Écoute des événements système `ACTION_DATE_CHANGED`, `ACTION_TIME_SET` et `ACTION_TIMEZONE_CHANGED` dans `SaintWidgetReceiver` et activation d'un intervalle de secours `updatePeriodMillis="1800000"` dans `saint_widget_info.xml`.
- **Précision de la détection des contacts (`Clément` ≠ `Clémentine`)** :
    - Remplacement de la recherche par sous-chaîne (`.contains()`) par une comparaison lexicale stricte par **mot entier (token exact)** dans `ContactService`. Un saint comme *« Clément »* ne déclenche plus de notification erronée pour un contact nommé *« Clémentine »*, tout en gérant les prénoms composés (*Jean-Baptiste*) et les épithètes historiques (*François d'Assise*).
- **Lisibilité du Widget & Libellé des Notifications** :
    - Texte de notification corrigé : *« Aujourd'hui on souhaite une bonne fête à [Prénom] »* et canal de notification haute priorité (`IMPORTANCE_HIGH`).
    - Agrandissement du texte du widget avec mise à l'échelle automatique (`createFittedTextBitmap` + contour sombre et ombre portée) pour une lisibilité optimale quelle que soit la taille du widget.
    - Correction d'un crash `NullPointerException` dans `SaintWidgetReceiver.onUpdate` dû au double appel de `goAsync()`.

---

## [1.1.0] - 2026-05-03

### Ajouté
- **Gestion de la résilience** : Ajout d'un `BootReceiver` pour reprogrammer automatiquement les notifications et le rafraîchissement du widget après un redémarrage du téléphone.
- **Rafraîchissement automatique du Widget** : Alarme quotidienne pour actualiser le prénom du jour.
- **Internationalisation** : Extraction des chaînes de caractères vers `strings.xml`.
- **Documentation technique** : Ajout de KDoc pour les classes et méthodes principales.

### Corrigé
- **Précision des Notifications** : Migration vers `AlarmManager` (Exact Alarms) pour assurer un déclenchement à la seconde près.
- **Permission Système** : Utilisation de `USE_EXACT_ALARM` pour Android 14+.

### Modifié
- **Épuration visuelle du Widget** : Suppression du préfixe "Saint" ou "Sainte" devant le prénom pour un design plus épuré.

---

## [1.0.0] - 2026-04-24
- Lancement initial de l'application sur le Google Play Store.
- Widget médiéval avec police personnalisée.
- Système de notifications basé sur le répertoire de contacts.
- Base de données locale Room contenant le calendrier des saints français.
