@page {
    size: A4;
    margin: 18mm 15mm 22mm;
    @bottom-center { content: "Page " counter(page) " / " counter(pages); font-family: "DejaVu Sans"; font-size: 9pt; }
}
body { font-family: "DejaVu Sans"; font-size: 10pt; color: #17243a; }
h1 { font-size: 19pt; font-weight: normal; color: #183d61; margin: 0 0 10pt; }
.brand { color: #426380; font-size: 10pt; margin-bottom: 7pt; }
.meta { color: #4b5868; font-size: 9pt; margin-bottom: 14pt; }
table { border-collapse: collapse; width: 100%; table-layout: fixed; -fs-table-paginate: paginate; }
thead { display: table-header-group; }
tr { page-break-inside: avoid; }
th, td { border: 1px solid #b7c5d4; padding: 6pt; text-align: left; vertical-align: top; word-wrap: break-word; }
th { background: #e3edf6; font-weight: normal; }
.summary { margin-top: 14pt; padding: 8pt; background: #e9f0f6; page-break-inside: avoid; }
.description { white-space: pre-wrap; word-wrap: break-word; }
