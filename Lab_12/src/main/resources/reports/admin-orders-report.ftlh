<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
    <meta charset="UTF-8"/>
    <title>Реєстр замовлень</title>
    <style><#include "_style.ftlh"></style>
</head>
<body>
<table class="header-table">
    <tr>
        <td>
            <div class="doc-title">Адміністративний звіт: реєстр замовлень</div>
            <div>Кількість записів у вибірці: <strong>${report.totalCount?c}</strong></div>
        </td>
        <td class="num">
            <div>Згенеровано: ${report.generatedAt}</div>
            <div>Зона: ${report.timezone}</div>
        </td>
    </tr>
</table>
<table class="items-table">
    <thead>
    <tr>
        <th>ID зам.</th>
        <th>Дата та час</th>
        <th>Клієнт</th>
        <th>Статус</th>
        <th class="num">Підсумок, грн</th>
    </tr>
    </thead>
    <tbody>
    <#list report.rows as row>
        <tr>
            <td>#${row.orderId?c}</td>
            <td>${row.createdAtFormatted}</td>
            <td>${row.customerName}</td>
            <td>${row.status!""}</td>
            <td class="num">${row.totalAmount?string["#,##0.00"]}</td>
        </tr>
    </#list>
    </tbody>
</table>
<table class="totals-table">
    <tr class="grand-total">
        <td>Загальна сума по реєстру:</td>
        <td class="num">${report.grandTotal?string["#,##0.00"]} грн</td>
    </tr>
</table>
</body>
</html>