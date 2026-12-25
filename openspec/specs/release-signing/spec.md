# release-signing Specification

## Purpose

Firma e pubblicazione dell'APK di rilascio: dopo il tag vX.Y.Z la CI costruisce l'APK firmato con la chiave dai segreti del repository e lo allega a una GitHub Release.

## Requirements

### Requirement: APK firmato per ogni rilascio
Dopo la creazione del tag `vX.Y.Z`, il sistema MUST compilare l'APK di release dal commit taggato, firmarlo e allegarlo a una GitHub Release di nome `vX.Y.Z`. Un APK non firmato o con firma non valida MUST NOT essere pubblicato.

#### Scenario: Rilascio completato
- **WHEN** il tag `v1.3.0` viene creato da un merge su `main`
- **THEN** esiste la GitHub Release `v1.3.0` con allegato l'APK firmato `tiketfuel-v1.3.0.apk`

#### Scenario: Segreto mancante
- **WHEN** uno dei segreti di firma non è configurato
- **THEN** l'esecuzione fallisce indicando il segreto mancante e non viene creata alcuna release

### Requirement: Chiave di firma fuori dal repository
Keystore e password MUST NOT essere nel repository né nei log. La pipeline MUST leggerli dai segreti di GitHub e MUST cancellare il keystore decodificato al termine, anche in caso di errore.

#### Scenario: Keystore copiato nella cartella del progetto
- **WHEN** nella cartella del progetto c'è un file `.jks` o `.keystore`
- **THEN** git lo ignora

### Requirement: Build senza chiave
Le build di sviluppo e i controlli delle pull request MUST funzionare senza chiave di firma. Una configurazione di firma incompleta MUST far fallire la build indicando i valori mancanti.

#### Scenario: Release senza chiave
- **WHEN** si compila la release senza alcun valore di firma
- **THEN** si ottiene un APK non firmato

#### Scenario: Configurazione parziale
- **WHEN** è impostato solo l'alias della chiave
- **THEN** la build fallisce ed elenca i valori mancanti
