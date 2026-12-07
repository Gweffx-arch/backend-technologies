<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
    <meta charset="UTF-8"/>
    <title>Рахунок ${invoice.documentNumber}</title>
    <style><#include "_style.ftlh"></style>
</head>
<body>
<table class="header-table">
    <tr>
        <td>
            <div class="doc-title">${invoice.documentTitle}</div>
            <div>Постачальник: <strong>${invoice.sellerName}</strong> (${invoice.sellerTaxId})</div>
        </td>
        <td class="num">
            <div><strong>${invoice.documentNumber}</strong></div>
            <div>Дата: ${invoice.formattedDate}</div>
            <div>Часовий пояс: ${invoice.timezone}</div>
        </td>
    </tr>
</table>
<div class="meta-box">
    <div><strong>Платник / Отримувач:</strong> ${invoice.customerName} (${invoice.customerEmail})</div>
    <div><strong>Статус замовлення:</strong> ${invoice.orderStatus}</div>
</div>
<table class="items-table">
    <thead>
    <tr>
        <th>№</th>
        <th>Артикул</th>
        <th>Найменування</th>
        <th class="num">К-сть</th>
        <th class="num">Ціна, грн</th>
        <th class="num">Сума, грн</th>
    </tr>
    </thead>
    <tbody>
    <#list invoice.lines as line>
        <tr>
            <td>${line?index + 1}</td>
            <td>${line.sku}</td>
            <td>${line.title}</td>
            <td class="num">${line.quantity?c}</td>
            <td class="num">${line.unitPrice?string["#,##0.00"]}</td>
            <td class="num">${line.lineTotal?string["#,##0.00"]}</td>
        </tr>
    </#list>
    </tbody>
</table>
<table class="totals-table">
    <tr>
        <td>Проміжний підсумок:</td>
        <td class="num">${invoice.subtotal?string["#,##0.00"]} грн</td>
    </tr>
    <#if (invoice.discountAmount > 0)>
        <tr>
            <td>Знижка (${invoice.discountPercent}%):</td>
            <td class="num">-${invoice.discountAmount?string["#,##0.00"]} грн</td>
        </tr>
    </#if>
    <tr class="grand-total">
        <td>До сплати:</td>
        <td class="num">${invoice.totalPayable?string["#,##0.00"]} грн</td>
    </tr>
</table>
<div class="footer-note">Документ сформовано автоматично системою обліку замовлень.</div>
</body>
</html>