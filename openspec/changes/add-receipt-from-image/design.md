# Design

## Context

`ReceiptScreen` all'apertura lancia subito la fotocamera di sistema (`TakePicture` su un file in `cacheDir/scan/` tramite `FileProvider`) e passa il file a `ReceiptViewModel`, che lo legge con `DocumentTextSource` e propone il residuo con `ReceiptTextParser`/`proposeRemaining`. Per i buoni, `ScanScreen` usa già `PickVisualMedia` e `DocumentTextSource` sa leggere un `Uri` di immagine.

## Goals / Non-Goals

**Goals**: ricevuta da un'immagine della galleria con lo stesso riconoscimento e la stessa conferma della foto.

**Non-Goals**: PDF della ricevuta, scelta di più immagini, ritaglio dell'immagine.

## Decisions

### Sorgente come argomento di navigazione
`receipt/{id}?source=camera|image`, predefinito `camera`, sul modello di `scan?source=`. All'apertura `ReceiptScreen` lancia `TakePicture` o `PickVisualMedia(ImageOnly)` secondo la sorgente, una sola volta (stesso flag `launched` di oggi). Alternativa scartata: una scelta dentro la schermata della ricevuta, che aggiungerebbe un passaggio.

### Lettura dell'immagine
`ReceiptViewModel.onImagePicked(uri: Uri?)`: `null` (selettore annullato) chiude la schermata della ricevuta senza modifiche e riporta alla scelta; altrimenti legge l'immagine con `DocumentTextSource` come fa la scansione dei buoni. L'immagine non viene copiata nell'app: si legge dall'`Uri` concesso dal selettore.

## Risks / Trade-offs

- [Immagini grandi o ruotate] → `DocumentTextSource` già gestisce le immagini della scansione dei buoni con la stessa logica.

## Migration Plan

Nessuna.

## Open Questions

Nessuna.
