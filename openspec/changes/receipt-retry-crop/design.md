# Design

## Context

`MlKitTextRecognizer` passa le righe di ML Kit con riquadro e angolo a `OcrLayout.toRows`, che ricostruisce le righe come testo; posizioni e bitmap si perdono prima di `ReceiptTextParser`. Sulla ricevuta del caso reale l'etichetta "Residuo codice:" è una riga a sé con riquadro corretto, mentre il valore è stato assorbito in una riga diagonale sbagliata.

## Goals / Non-Goals

**Goals**: recuperare il valore del residuo quando l'etichetta c'è; quando non si recupera, rendere l'inserimento a mano immediato.

**Non-Goals**: modelli generativi, cloud, scanner di documenti, correzione delle pieghe, secondo tentativo per il totale erogato o per i buoni.

## Decisions

### Riconoscimento con posizioni
`TextRecognizer.recognize(bitmap)` restituisce `Recognized(rows: List<String>, lines: List<OcrLine>)`: le righe di testo di oggi più le righe di ML Kit con riquadro e angolo, nelle coordinate della bitmap. Chi usa solo il testo legge `rows`.

### Dove ritagliare (dominio, puro)
`ReceiptCrop.labelBand(lines, imageWidth, imageHeight): CropBand?`: cerca la riga che corrisponde all'etichetta del residuo (stessa regex di `ReceiptTextParser`) e non contiene importi. Il ritaglio parte dal bordo sinistro dell'etichetta e arriva al bordo destro dell'immagine; in altezza è centrato sulla riga con altezza pari a 2,5 volte quella dell'etichetta; segue l'angolo della riga (se manca, 0). Il rettangolo è limitato ai bordi dell'immagine. Nessuna etichetta, o etichetta già con un importo → null.

Includere l'etichetta nel ritaglio dà a ML Kit una riga completa "Residuo codice: 12,99", che `ReceiptTextParser` legge come oggi.

### Ritaglio della bitmap (dati)
`BitmapCropper.crop(bitmap, band)`: ruota della controrotazione dell'angolo attorno al centro della fascia, ritaglia, e ingrandisce in modo che l'altezza del testo sia circa 64 px (ML Kit lavora meglio con caratteri alti almeno 20-30 px; la fascia resta piccola, quindi il costo è basso). Il risultato passa a `TextRecognizer` e poi a `ReceiptTextParser.parse(rows)`.

### Uso nel ViewModel
Dopo la prima lettura: se `remainingCents == null` e `labelBand` non è null, secondo tentativo sul ritaglio. Se legge un residuo, la lettura diventa `ReceiptReading(remaining = letto, dispensed = come prima)` e `proposeRemaining` lavora come oggi (letto, incoerente, ecc.). Se non legge, la proposta resta quella della prima lettura e lo stato della UI riceve il ritaglio (`ImageBitmap`), mostrato sopra il campo del residuo con la didascalia "Zona del residuo sulla ricevuta". Il ritaglio vive nello stato del ViewModel e si perde alla sua distruzione; non va su disco.

Per le pagine PDF non serve: la ricevuta non è accettata in PDF.

## Risks / Trade-offs

- [Il valore è su una riga sotto l'etichetta, non accanto] → la fascia alta 2,5 volte la riga copre anche la riga successiva solo in parte; se succede, resta il ritaglio mostrato. Accettato.
- [Tempo] → un secondo riconoscimento su una fascia piccola costa poco, ed è solo nel caso di fallimento.
- [Il ritaglio può contenere altri numeri della ricevuta] → è solo mostrato, non salvato; la ricevuta non contiene il PIN del buono.

## Migration Plan

Nessuna.

## Open Questions

Nessuna.
