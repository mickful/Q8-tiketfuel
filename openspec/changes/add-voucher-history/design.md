# Design

## Context

- Motivazione in `proposal.md`; requisiti in `specs/voucher-history/spec.md` e nel delta di `specs/voucher-wallet/spec.md`.
- Oggi il database Room è alla versione 1 (`TiketfuelDatabase`, sola entity `Voucher`, schema esportato in `app/schemas/com.example.tiketfuel.data.db.TiketfuelDatabase/1.json`). Lo schema 1 è definitivo: ogni modifica richiede una `Migration` reale.
- Il residuo cambia da due punti: `VoucherDetailViewModel` (a mano) e `ReceiptViewModel` (da ricevuta), entrambi tramite `VoucherRepository.updateRemaining`. I buoni nascono da `VoucherFormViewModel` (`insert`) e `ScanViewModel` (`insert` dalla revisione OCR); la modifica passa da `VoucherFormViewModel` (`update`); l'eliminazione da `delete`.
- Il repository restituisce `SaveResult` (`Saved`, `Duplicate`, `NotFound`) e non lancia eccezioni per PIN duplicati. `today` arriva da `AppContainer`.
- Il dettaglio (`VoucherDetailScreen`) ha già un punto di estensione sotto la card, senza segnaposto. Sul telefono di prova ci sono solo buoni inventati.

## Goals / Non-Goals

**Goals:**
- Tabella dei movimenti con migrazione 1→2 non distruttiva e testata.
- Buono e movimento scritti nella stessa transazione, dentro il repository.
- Sezione "Utilizzi" nel dettaglio, tema chiaro e scuro.

**Non-Goals:**
- Ricostruire lo storico dei buoni esistenti.
- Esportazione, statistiche, grafici, ricerca nello storico, modifica o cancellazione dei singoli movimenti.
- Storico dei buoni eliminati.
- Sincronizzazione o backup (resta `add-voucher-backup`).

## Decisions

### 1. Entity `VoucherMovement`
Tabella `voucher_movements`: `id` (PK autoincrement), `voucherId` (FK → `vouchers.id`, `ON DELETE CASCADE`, indice), `kind` (testo: `ADDED`, `RECEIPT`, `MANUAL`, `EDITED`), `occurredOn` (`LocalDate` in epoch days, stesso converter), `createdAtMillis` (ordinamento a parità di data), `amountCents` (nullable: valore iniziale per `ADDED`, differenza con segno per `RECEIPT`/`MANUAL`, null per `EDITED`), `field` (nullable: `VALUE` o `EXPIRY` per `EDITED`), `oldValue`/`newValue` (`Long` nullable: centesimi o epoch days). Una riga `EDITED` per campo cambiato.
- `kind` come testo e non intero: leggibile nello schema JSON e stabile se si aggiungono tipi. Enum Kotlin con `TypeConverter`.
- Nessuna colonna testo libero: così il PIN non può finirci per errore. `toString()` generato va bene perché non contiene dati sensibili.
- Alternativa scartata: colonna JSON unica per i dettagli; meno tipizzata e più difficile da migrare.

### 2. Dove nasce il movimento: nel repository
`VoucherRepository` diventa l'unico punto che scrive movimenti, dentro `database.withTransaction { }` (`room-ktx`):
- `insert(voucher)` → inserisce il buono e il movimento `ADDED` (data = `purchasedOn ?: today`).
- `updateRemaining(id, remainingCents, source: RemainingSource)` con `RemainingSource.RECEIPT`/`MANUAL`: legge il residuo attuale, aggiorna e scrive la differenza; nessun movimento se la differenza è zero.
- `update(voucher)`: legge il buono precedente, aggiorna, scrive `EDITED` per valore e/o scadenza e `MANUAL` se il residuo è cambiato. PIN, S/N e data d'acquisto non producono movimenti.
- `delete(id)`: invariato, la cascata elimina i movimenti.
- `observeMovements(id): Flow<List<VoucherMovement>>` ordinato `occurredOn DESC, createdAtMillis DESC, id DESC`.
Il repository riceve `TiketfuelDatabase` (per la transazione) e `today`/clock da `AppContainer`. La transazione è annullata su `SQLiteConstraintException` (PIN duplicato) e su `NotFound`, quindi nessun movimento orfano.
- Alternativa scartata: trigger SQL. Non conosce l'origine (ricevuta o mano) né la data d'acquisto in modo semplice, ed è meno testabile.
- Alternativa scartata: movimento scritto dai ViewModel. Due scritture separate, rischio di incoerenza.

### 3. Foreign key e cascata
`@ForeignKey(entity = Voucher::class, parentColumns = ["id"], childColumns = ["voucherId"], onDelete = CASCADE)`. Room abilita `foreign_keys` sulle connessioni che apre, quindi `deleteById` elimina anche i movimenti; un test del repository lo verifica.

### 4. UI "Utilizzi"
`VoucherDetailViewModel` combina `observe(id)` e `observeMovements(id)` nello stato. La sezione sotto la card mostra righe `data · etichetta` a sinistra e importo a destra (`Money`, segno `−`/`+`, `amountStyle`), colori da `MaterialTheme.colorScheme`/`TiketfuelTheme`, testi in `strings.xml`. Data breve italiana ("21 dic"; con l'anno se diverso dall'anno corrente). Righe `EDITED`: vedi Open Questions. `@Preview` chiara e scura con movimenti inventati e con lista vuota.

## Migration

- `TiketfuelDatabase` passa a `version = 2`, con `MIGRATION_1_2` esplicita registrata nel builder (`addMigrations`). Nessun `fallbackToDestructiveMigration`.
- `MIGRATION_1_2` esegue solo `CREATE TABLE voucher_movements (...)` con la FK `ON DELETE CASCADE` e `CREATE INDEX index_voucher_movements_voucherId`, con SQL identico a quello di `2.json` generato da Room. La tabella `vouchers` non viene toccata.
- Nessun backfill: i buoni esistenti non ricevono movimenti (decisione dell'utente: sul telefono ci sono solo dati di prova); la UI mostra "Nessun movimento registrato".
- `2.json` viene esportato dalla build e committato; `1.json` resta.
- Test JVM con `MigrationTestHelper` (`androidx.room:room-testing`, stessa versione di Room) su Robolectric, con gli schemi esportati aggiunti agli asset dei test (`sourceSets["test"].assets.srcDir("$projectDir/schemas")`): crea il DB alla versione 1, inserisce due buoni inventati con SQL, esegue `runMigrationsAndValidate(2, true, MIGRATION_1_2)`, verifica che i buoni siano identici e che `voucher_movements` sia vuota; poi apre il DB con Room e verifica che un nuovo movimento si scriva e che eliminare il buono lo cancelli.
- Rollback: un downgrade dell'app non è supportato (Room fallirebbe); accettabile per dati di prova, da rivedere prima del primo rilascio con dati reali.

## Risks / Trade-offs

- [Migrazione sbagliata cancella o blocca i dati] → test di migrazione obbligatorio in CI e `validateDroppedTables = true`.
- [Movimenti mancanti se un nuovo punto di scrittura bypassa il repository] → il DAO del buono non viene usato fuori dal repository; i test del repository coprono ogni operazione.
- [Crescita della tabella] → pochi movimenti per buono (decine); nessuna paginazione necessaria.
- [Storico con dati sensibili] → nessuna colonna testo; PIN mai passato alla creazione del movimento; esclusione dal backup già attiva sull'intero DB.
- [Ordinamento per data di acquisto nel passato] → il movimento "Aggiunto" con data d'acquisto può risultare dopo movimenti successivi solo se la data d'acquisto è futura; il form la limita, quindi l'ordine resta corretto.

## Open Questions

Le specs adottano già le raccomandazioni; se l'utente sceglie diversamente si aggiornano specs e task prima dell'implementazione.

1. **Nessun movimento.** (a) messaggio "Nessun movimento registrato"; (b) sezione nascosta. **Raccomandazione: (a)**, rende chiaro che lo storico esiste e spiega i buoni vecchi.
2. **Quanti movimenti mostrare.** (a) tutti; (b) ultimi 5 con "Mostra tutti". **Raccomandazione: (b)**: un buono ha di solito pochi movimenti, ma con 5 la card resta visibile senza scorrere; "Mostra tutti" espande sul posto, senza nuova schermata. (Le specs oggi richiedono solo l'ordine; il limite si aggiunge come scenario se approvato.)
3. **Riga "Modificato" con vecchio→nuovo.** (a) solo "Modificato · scadenza"; (b) "Modificato · scadenza 16/12/2028 → 18/12/2028" e "valore 50,00 → 100,00 €". **Raccomandazione: (b)**, i valori sono già salvati e aiutano a capire la correzione; non contengono il PIN.
4. **Ordinamento.** (a) più recente in alto; (b) cronologico. **Raccomandazione: (a)**, l'ultimo rifornimento è l'informazione più cercata.
