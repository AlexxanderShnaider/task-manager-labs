<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" lang="en">
<head><meta charset="UTF-8"/><style type="text/css"><#include "styles.ftl"></style></head>
<body>
<div class="brand">TASK MANAGER / ADMIN</div>
<h1>${report.title}</h1>
<div class="meta">Generated at: ${report.generatedAt} (${report.zone})</div>
<table>
<thead><tr><th style="width:8%">ID</th><th style="width:26%">Title</th><th style="width:30%">Description</th><th style="width:15%">Status</th><th style="width:21%">Created at</th></tr></thead>
<tbody>
<#list report.rows as task>
<tr><td>${task.id?c}</td><td>${task.title}</td><td>${task.description}</td><td>${task.status}</td><td>${task.createdAt}</td></tr>
<#else>
<tr><td colspan="5">No tasks found</td></tr>
</#list>
</tbody>
</table>
<div class="summary">Total: ${report.total?c}. Completed: ${report.completed?c}. Pending: ${report.pending?c}.</div>
</body></html>
