## 1. Implementazione

- [x] 1.1 Rotta `receipt/{id}?source={source}` (`camera` predefinito, `image`) in `TiketfuelNavHost`
- [x] 1.2 `ReceiptScreen`: all'apertura `TakePicture` o `PickVisualMedia(ImageOnly)` secondo la sorgente; `ReceiptViewModel.onImagePicked(uri)` (null chiude senza modifiche) con lettura via `DocumentTextSource`
- [x] 1.3 Scelta "Ricevuta dalla galleria" (icona immagine) in "Quanto è rimasto sul buono?", tra foto e a mano; stringhe
- [x] 1.4 Test del ViewModel: immagine con residuo, selettore annullato; aggiornare CLAUDE.md (rotta)

## 2. Verifica

- [x] 2.1 `./gradlew lintDebug testDebugUnitTest assembleDebug`
- [x] 2.2 Emulatore: caricare un'immagine sintetica di ricevuta da `samples/ocr` nella galleria (`adb push` + scansione media), scegliere dalla galleria, confermare il residuo, controllare movimento "Da ricevuta"; annullare il selettore
