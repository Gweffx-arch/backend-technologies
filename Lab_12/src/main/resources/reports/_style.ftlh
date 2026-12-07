@page {
    size: A4;
    margin: 18mm 15mm 20mm 15mm;
    @bottom-center {
        content: "Сторінка " counter(page) " з " counter(pages);
        font-family: "CyrillicDoc", sans-serif;
        font-size: 9pt;
        color: #555555;
    }
}
body {
    font-family: "CyrillicDoc", sans-serif;
    font-size: 10pt;
    color: #1f2937;
}
.header-table {
    width: 100%;
    border-collapse: collapse;
    margin-bottom: 16px;
    border-bottom: 2px solid #1e3a8a;
}
.doc-title {
    font-size: 16pt;
    font-weight: bold;
    color: #1e3a8a;
}
.meta-box {
    background-color: #f3f4f6;
    border: 1px solid #d1d5db;
    padding: 10px;
    margin-bottom: 16px;
}
.items-table {
    width: 100%;
    border-collapse: collapse;
    margin-bottom: 16px;
}
.items-table thead {
    display: table-header-group;
}
.items-table th {
    background-color: #1e3a8a;
    color: #ffffff;
    padding: 8px;
    border: 1px solid #1e3a8a;
    text-align: left;
}
.items-table td {
    padding: 8px;
    height: 32px;
    border: 1px solid #d1d5db;
}
.items-table tr {
    page-break-inside: avoid;
}
.num {
    text-align: right;
}
.totals-table {
    width: 50%;
    margin-left: auto;
    border-collapse: collapse;
}
.totals-table td {
    padding: 6px 8px;
    border-bottom: 1px solid #e5e7eb;
}
.grand-total td {
    font-weight: bold;
    background-color: #eff6ff;
    border-top: 2px solid #1e3a8a;
    border-bottom: 2px solid #1e3a8a;
}
.footer-note {
    margin-top: 20px;
    font-size: 8.5pt;
    color: #6b7280;
}