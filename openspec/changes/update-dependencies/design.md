# Design

## Context

Modulo unico `:app`. AGP 9 compila Kotlin da sé, KSP non è più legato alla versione di Kotlin e Room richiede almeno la 2.7 con KSP2. Ci sono utenti con dati reali: lo schema Room non deve cambiare.

## Goals / Non-Goals

**Goals:** ultime versioni stabili che funzionano insieme, senza flag di opt-out di AGP 9.

**Non-Goals:** passaggio a `targetSdk` 36 o superiore; sostituzione delle API deprecate; modifiche allo schema Room.

## Versioni

| Componente | Prima | Dopo |
|---|---|---|
| Gradle | 8.14.5 | 9.9.4 |
| Android Gradle Plugin | 8.7.3 | 9.5.3 |
| Kotlin e plugin Compose | 2.0.21 | 2.5.0 |
| KSP | 2.0.21-1.0.28 | 2.3.16 |
| compileSdk | 35 | 37 (37.0) |
| core-ktx | 1.15.0 | 1.20.0 |
| activity-compose | 1.9.3 | 1.13.1 |
| Compose BOM | 2024.12.01 | 2026.09.00 (Compose 1.12.1, Material 3 1.4.0) |
| lifecycle | 2.8.7 | 2.11.1 |
| navigation-compose | 2.8.5 | 2.10.2 |
| datastore | 1.1.1 | 1.3.0 |
| Room | 2.6.1 | 2.8.5 |
| coroutines | 1.9.0 | 1.11.0 |
| ZXing core | 3.5.3 | 3.6.0 |
| Bouncy Castle (da pdfbox-android) | 1.72 | 1.87 |
| Robolectric | 4.14.1 | 4.18.1 |
| androidx.test core | 1.6.1 | 1.7.0 |
| org.json (test) | 20240303 | 20261213 |
| ML Kit text-recognition | 16.0.1 | invariata, è l'ultima |
| pdfbox-android | 2.0.27.0 | invariata, è l'ultima |
| JUnit | 4.13.2 | invariata |

## Decisions

- **Compose BOM 2026.09.00 e non 2026.12.00.** Compose 1.13 (BOM dalla 2026.11.01) richiede `compileSdk` 37.1; in locale c'è la 37.0. La 2026.09.00 è l'ultima che compila con la 37.0. Passare oltre richiede solo di installare la piattaforma nuova.
- **Kotlin integrato di AGP 9.** Il plugin `org.jetbrains.kotlin.android` non si applica più e `kotlinOptions` è tolto: `jvmTarget` segue `targetCompatibility` (17). La versione di Kotlin è decisa dal plugin Compose, che AGP allinea. Nessun flag di opt-out.
- **Oltre i massimi dichiarati da Kotlin.** La tabella di Kotlin 2.5.0 arriva a Gradle 9.8.1 e AGP 9.4.1; oltre sono ammessi, con possibili avvisi. AGP 9.5 chiede Gradle 9.6 o superiore. Lint, test, build debug e release passano senza avvisi di incompatibilità, quindi si tengono le ultime.
- **JDK 17.** È il minimo di AGP 9.5; la build locale e la CI lo usano già. I workflow non cambiano: percorso e nome dell'APK release sono gli stessi, verificati con una firma di prova.
- **Bouncy Castle con `constraints`.** Arriva solo da pdfbox-android, che non ha versioni più nuove; il vincolo alza la versione senza dichiarare una dipendenza diretta.
- **Regola R8 per ML Kit.** Con AGP 9 una regola `-keep class X` non conserva più il costruttore vuoto. La regola di `firebase-components` è di quel tipo: R8 toglieva i costruttori di `TextRegistrar`, `VisionCommonRegistrar` e `CommonComponentRegistrar`, creati per reflection, e l'OCR si sarebbe rotto solo nella build release. La regola in `proguard-rules.pro` li conserva; il confronto dei DEX prima/dopo lo conferma.
- **`MigrationTest` con percorso completo.** Room 2.8 confronta il nome del database tagliando all'ultimo `/`, che su Windows non funziona. Con il percorso completo il confronto riesce ovunque; le verifiche non cambiano.
- **`SettingsRepositoryTest` con Robolectric.** DataStore 1.3 sceglie come sostituire il file in base a `SDK_INT`, che sulla JVM semplice vale 0 e porta a `renameTo`, che su Windows fallisce se il file esiste. Con Robolectric il test segue la strada dei dispositivi reali (API 26+).

## Risks / Trade-offs

- [Compose passa da 1.7 a 1.12 e Material 3 a 1.4: piccole differenze grafiche possibili] → Prova sull'emulatore di tutte le schermate.
- [Il codice minificato non è coperto dai test] → Prova dell'APK release, soprattutto OCR da foto e da PDF.
- [`VisualTransformation`, usata per raggruppare il PIN, risulta deprecata solo con Compose 1.13] → Da affrontare quando si passa a quella versione.
