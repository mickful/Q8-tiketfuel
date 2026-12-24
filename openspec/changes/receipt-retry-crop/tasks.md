## 1. Riconoscimento con posizioni e ritaglio

- [x] 1.1 `TextRecognizer.recognize` restituisce `Recognized(rows, lines)`; adattare `MlKitTextRecognizer`, `DocumentTextSource` e i fake dei test
- [x] 1.2 `ReceiptCrop.labelBand` in `domain/ocr` con test (posizione, altezza 2,5×, angolo, bordi, etichetta con importo, nessuna etichetta)
- [x] 1.3 `BitmapCropper` in `data/ocr`: rotazione, ritaglio, ingrandimento a ~64 px di altezza del testo

## 2. Lettura della ricevuta

- [x] 2.1 `ReceiptViewModel`: secondo tentativo quando manca il residuo e c'è l'etichetta; ritaglio nello stato quando fallisce; test con riconoscitore finto
- [x] 2.2 `ReceiptScreen`: ritaglio sopra il campo del residuo con didascalia e descrizione per i lettori di schermo; stringhe
- [x] 2.3 Esempio sintetico di ricevuta stropicciata e inclinata con dati inventati in `samples/ocr` (generatore in `samples/ocr/tools`), con il valore atteso

## 3. Verifica

- [x] 3.1 `./gradlew lintDebug testDebugUnitTest assembleDebug`
- [ ] 3.2 Emulatore: esempio sintetico nuovo e foto vera dell'utente (solo in locale, mai nel repository)
