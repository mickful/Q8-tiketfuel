# Design

## Context

- Motivazione in `proposal.md`; requisiti in `specs/app-theme/spec.md` e nel delta di `specs/voucher-wallet/spec.md`.
- Oggi `MainActivity` usa `MaterialTheme { ... }` di default e il tema XML `Theme.Material.Light.NoActionBar`; non esiste `ui/theme` né `res/font`. I colori di stato sono in `ui/common/Formatting.kt` (`primary`, `error`, `outline`). L'elenco ha un `FloatingActionButton` con `DropdownMenu` (a mano / foto / immagine / PDF), `VoucherListViewModel` espone `VoucherListUiState` con `items` e `usableTotalCents`.
- Il mockup è quello scelto dall'utente tra più proposte; le palette alternative non sono usate ora.
- La CI esegue solo test JVM; non ci sono screenshot test.

## Goals / Non-Goals

**Goals:**
- Un tema unico (`TiketfuelTheme`) con colori, tipografia e forme; nessun colore o dimensione di testo fissato nelle schermate.
- Elenco a biglietti con filtri; dettaglio a card unica; resto dell'app coerente.
- Contrasti e accessibilità verificati.

**Non-Goals:**
- Colori dinamici (Material You) e interruttore di tema nell'app.
- Storico utilizzi e sezione "Utilizzi" (`add-voucher-history`).
- Modifiche a dati, database, OCR, regole di stato, totale, navigazione.
- Screenshot test e nuove dipendenze.
- Layout nuovi per form, acquisizione, revisione, ricevuta.

## Decisions

### 1. Tema in `ui/theme`
`Color.kt` (token), `Type.kt` (`FontFamily` da `res/font`, `Typography`), `Shape.kt`, `Theme.kt` con `TiketfuelTheme(darkTheme = isSystemInDarkTheme())` che costruisce un `lightColorScheme` o un `darkColorScheme` mappando: `background` = fondo, `surface` = card, `onBackground`/`onSurface` = testo, `onSurfaceVariant` = testo secondario, `primary` = salvia (`onPrimary` bianco). Colori non rappresentabili in `ColorScheme` (matrici e etichette di stato) in una classe `StatusColors` esposta con un `CompositionLocal`. `Formatting.kt` ricava i colori di stato da lì. `MainActivity` usa `TiketfuelTheme`; il tema XML resta chiaro e imposta lo sfondo di finestra al fondo, per evitare il lampo bianco all'avvio.

Token e contrasti (calcolati con la formula WCAG 2.x):

| Coppia | Contrasto |
|---|---|
| testo `#22201D` su fondo `#F2F1EC` | 14,4 |
| testo su card `#FFFFFF` | 16,3 |
| secondario `#6B645B` su card | 5,8 |
| secondario su fondo | 5,2 |
| bianco su accento `#2F5D50` | 7,5 |
| bianco su matrice scura `#22201D` | 16,3 |
| etichetta in scadenza `#A1460F` su card | 6,2 |
| etichetta attivo `#2F6B3A` su card | 6,4 |
| testo `#22201D` su matrice esaurita `#CFC8BD` | 9,8 |

Tutte superano 4,5:1. Il compito 1.3 le verifica con un test.

**Buoni esauriti, riga sbiadita per intero** (decisione dell'utente, come nel mockup). Per tenere il contrasto ≥4,5:1, sui biglietti esauriti tutto il testo usa il colore primario `#22201D` (non il secondario, che già a piena opacità vale 5,8:1 e sbiadito scenderebbe sotto soglia) e la matrice è `#CFC8BD`. L'opacità della riga è 0,65. Calcolo: il colore effettivo di un elemento è `0,65 * colore + 0,35 * fondo` con fondo `#F2F1EC`. Testo effettivo `#22201D` -> circa `#6B6965`; card bianca effettiva -> circa `#FAFAF8`; contrasto 5,24:1 (4,84:1 anche sul fondo pagina). Con opacità 0,6 il contrasto scende a 4,45:1, sotto soglia, quindi 0,65 è il valore adottato (0,5 darebbe 3,3:1). Nella palette scura: testo `#ECEAE4` e superficie `#1E211E` su fondo `#141614` a 0,65 danno 6,48:1. Il contrasto della riga esaurita è verificato da un test JVM (vedi Decisione 8).

### 1b. Palette "Salvia scura"
Si segue l'impostazione di sistema (`isSystemInDarkTheme()`); nessun interruttore in app (decisione: meno impostazioni, comportamento atteso su Android). La perforazione (incavi e tratteggio) usa sempre il colore di fondo della pagina, così appare come un taglio in entrambe le palette. Nella palette scura la matrice "in scadenza" è invertita (`#ECEAE4` con testo `#141614`), perché una matrice `#22201D` non si distinguerebbe dalla superficie; la matrice attiva è in accento chiaro `#8FBFAE` con testo `#10201A`; la pillola selezionata è `#ECEAE4` con testo `#141614`, le altre sulla superficie.

| Coppia (palette scura) | Contrasto |
|---|---|
| testo `#ECEAE4` su fondo `#141614` | 15,1 |
| testo su superficie `#1E211E` | 13,5 |
| secondario `#A8A398` su superficie | 6,5 |
| secondario su fondo | 7,2 |
| `#10201A` su accento `#8FBFAE` | 8,2 |
| accento su superficie | 7,9 |
| accento su fondo | 8,9 |
| etichetta in scadenza `#F2B66D` su superficie | 9,1 |
| etichetta attivo `#8FD19E` su superficie | 9,1 |
| testo `#ECEAE4` su matrice esaurita `#3A3D39` | 9,2 |
| testo `#141614` su matrice in scadenza `#ECEAE4` | 15,1 |

Nota: il secondario `#A8A398` su matrice esaurita `#3A3D39` vale 4,4:1 (sotto soglia), per questo sugli esauriti si usa solo il testo primario. Tutte le altre coppie superano 4,5:1; le proposte di partenza dell'utente non hanno richiesto correzioni.

### 2. Font
Plus Jakarta Sans (OFL 1.1) in `res/font` come file statici per i pesi 400/500/600/700/800 (nomi in minuscolo con underscore, es. `plus_jakarta_sans_800.ttf`), con il testo della licenza in `app/src/main/assets/licenses/` o equivalente e voce nelle note di terze parti. Niente font scaricabili (`downloadable fonts`). Importi: stile con `fontWeight = 800`, `letterSpacing` leggermente negativo (circa -0,02em) e `fontFeatureSettings = "tnum"`. Da verificare sul telefono che Plus Jakarta Sans esponga le cifre tabulari; se non le espone, si usa una larghezza fissa per le cifre solo dove serve l'allineamento (nota in Open Questions).

### 3. Elenco
- Intestazione: titolo "Disponibili", totale utilizzabile a 40sp peso 800, pulsante tondo "+" (accento, 56dp) con `contentDescription` e lo stesso `DropdownMenu` esistente.
- Filtri: `enum VoucherFilter { ALL, EXPIRING, EXHAUSTED }` nello stato del `VoucherListViewModel` (`MutableStateFlow`, combinato con archivio e giorno corrente). Il filtro è applicato dopo `sortedForList`; `usableTotalCents` si calcola sull'archivio intero. Il filtro non sopravvive alla chiusura dell'app (stato di sessione, `SavedStateHandle` non necessario). Pillole alte 48dp: selezionata `#22201D` con testo bianco, le altre bianche.
- Biglietto (`VoucherTicket`): riga con altezza minima, forma con angoli arrotondati e card bianca. A sinistra matrice larga 96dp con il taglio ("50" con "€") nel colore di stato; il "taglio a 50/100" del mockup è l'incavo semicircolare nel bordo della matrice. A destra: PIN mascherato, etichetta di stato in testo, residuo (24sp, 800) e "scade gg/mm/aa". Tra matrice e corpo, bordo tratteggiato verticale (`PathEffect.dashPathEffect`) come perforazione. Il biglietto è un unico target toccabile che apre il dettaglio, descrizione per accessibilità unificata ("Buono da 50 euro, residuo 32,40, scade il ..., in scadenza").
- Font scaling 1,3: il corpo del biglietto va a capo anziché tagliare; altezza non fissa ma minima; la matrice mantiene 96dp con taglio in dimensione scalabile ma con tetto.
- Stato vuoto e "nessun buono per il filtro": testi in `strings.xml`.

### 4. Dettaglio
Pulsante indietro tondo bianco (48dp) con `contentDescription`. Card unica: parte alta in accento con "Buono 50 €", stato in maiuscoletto, residuo 56sp 800, riga "residuo, scade il ..."; perforazione tratteggiata orizzontale con incavi laterali; parte bassa a griglia di 2 colonne (PIN mascherato, Valore, S/N, Acquistato; S/N e acquisto assenti si mostrano come "-"). Sotto: pulsanti a pillola "Mostra codice" (nero, testo bianco) e "Aggiorna residuo" (bianco), poi modifica ed eliminazione invariati. Decisione dell'utente: un solo pulsante per il residuo, non due; apre un menu (come quello del "+" nell'elenco) con due voci, "Da ricevuta (foto)" (flusso `receipt/{id}` esistente) e "A mano" (dialogo manuale esistente). Il residuo a 56sp scala con il font: usa `autoSize`/riduzione fino a un minimo per importi lunghi.

Punto di estensione: la parte bassa della card è un `Column` di sezioni dopo la griglia; `add-voucher-history` aggiungerà lì (o subito sotto la card) la sezione "Utilizzi" senza cambiare la struttura. Questa change non mostra segnaposto.

### 5. Altre schermate
Form, acquisizione, revisione, ricevuta: solo tema (colori, font, forme dei campi e dei pulsanti), nessun cambio di struttura. Schermata del codice: sempre chiara, anche in modalità scura (si avvolge il contenuto in `TiketfuelTheme(darkTheme = false)` e sfondo bianco, testo `#000000`), barcode invariato, nessuna decorazione; usa il font dell'app per il PIN; mantiene `FLAG_SECURE` e schermo acceso. Le barre di sistema della schermata seguono lo sfondo chiaro.

### 6. Accessibilità
Target ≥48dp per pillole, "+", indietro, righe; `contentDescription` per "+", indietro e simboli della matrice; stato in testo; verifica a 1,3x manuale.

### 7. Test
- Funzione pura `contrastRatio(a, b)` (WCAG 2.x) in `ui/theme`, testata su JVM con valori noti (nero su bianco 21:1); un test controlla tutte le coppie testo/sfondo di entrambe le palette (≥4,5:1) e la riga esaurita con opacità 0,65.
- Test JVM di `VoucherListViewModel` (repository finto): filtro Tutti/In scadenza/Esauriti, totale invariato col filtro, filtro vuoto, ritorno a Tutti.
- Test Compose/Robolectric (se la configurazione esistente lo consente senza nuove dipendenze) per `VoucherTicket` e le pillole: etichetta di stato presente, stato selezionato.
- Verifica manuale su telefono, con buoni inventati: tutti gli stati, testo 1,3x, modalità aereo, tema scuro del sistema, schermata del codice.

## Decisioni dell'utente (ex Open Questions)

1. **Filtri**: "Tutti" mostra tutti i buoni, scaduti compresi, nell'ordine esistente; "In scadenza" solo gli in scadenza; "Esauriti" solo gli esauriti. Nessun filtro dedicato agli scaduti ora (eventuale quarto filtro in una change successiva).
2. **Filtro non persistente**: riparte da "Tutti" a ogni apertura.
3. **Esauriti**: riga sbiadita per intero, con le regole di contrasto della Decisione 1.
4. **Tema scuro**: sì, in questa change, secondo il sistema e senza interruttore (Decisione 1b).

## Open Questions

1. **Cifre tabulari del font.** Da verificare sul telefono: se la versione statica non espone `tnum`, tenere gli importi in 800 senza `tnum` e controllare l'allineamento; valutare la variante con cifre tabulari solo se l'elenco appare disallineato.

## Risks / Trade-offs

- [Opacità dei buoni esauriti riduce il contrasto] → testo primario e opacità 0,65, calcolo nella Decisione 1, verificato da test.
- [Due palette da mantenere coerenti] → token centralizzati in `ui/theme` e test dei contrasti su entrambe.
- [Biglietto con testo ingrandito] → altezza non fissa e a capo; verifica a 1,3x.
- [Peso APK dei font] → cinque pesi statici, qualche centinaio di KB; accettato.
- [Rendering di perforazioni e incavi con `Canvas`] → forma disegnata a mano, più codice; limitata a due composable condivisi.

## Migration Plan

Nessuna migrazione: database e dati invariati. Rollback ripristinando `MaterialTheme` e le schermate precedenti.
