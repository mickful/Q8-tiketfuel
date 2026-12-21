# Campioni OCR per le prove su dispositivo

Documenti SINTETICI con dati inventati (vedi `app/src/test/resources/ocr-samples/README.md`): PDF testuali `A1`–`A5` (scontrino del supermercato, A4 su più pagine) e PNG `B1`, `B2`, `C1`–`C3`, `D1`–`D3` che imitano scontrini termici. Copiali sul dispositivo o inquadrali da uno schermo.

Rigenerazione (dalla radice del repo):

    python samples/ocr/tools/gen_samples.py      # testi, expected.json, PDF
    pwsh samples/ocr/tools/render_png.ps1        # PNG (System.Drawing, solo Windows)
