<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" lang="en">
<head><meta charset="UTF-8"/><style type="text/css"><#include "styles.ftl"></style></head>
<body>
<div class="brand">TASK MANAGER / LAB 12</div>
<h1>${report.title}</h1>
<div class="meta">Generated at: ${report.generatedAt} (${report.zone})</div>
<table>
<thead><tr><th style="width:30%">Field</th><th>Value</th></tr></thead>
<tbody>
<#list report.rows as task>
<tr><td>ID</td><td>${task.id?c}</td></tr>
<tr><td>Title</td><td>${task.title}</td></tr>
<tr><td>Description</td><td class="description">${task.description}</td></tr>
<tr><td>Status</td><td>${task.status}</td></tr>
<tr><td>Created at</td><td>${task.createdAt}</td></tr>
<tr><td>Updated at</td><td>${task.updatedAt}</td></tr>
</#list>
</tbody>
</table>
<div class="summary">Total: ${report.total?c}. Completed: ${report.completed?c}. Pending: ${report.pending?c}.</div>
</body></html>
