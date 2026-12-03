<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" lang="en">
<head><meta charset="UTF-8"/><style type="text/css"><#include "styles.ftl"></style></head>
<body>
<div class="brand">TASK MANAGER / CONFIRMATION</div>
<h1>${report.title}</h1>
<div class="meta">Issued at: ${report.generatedAt} (${report.zone})</div>
<p>This document confirms that the task was registered in Task Manager and records its status at the time of issue.</p>
<table>
<thead><tr><th style="width:30%">Field</th><th>Value</th></tr></thead>
<tbody>
<#list report.rows as task>
<tr><td>Document number</td><td>TM-${task.id?c}</td></tr>
<tr><td>Task title</td><td>${task.title}</td></tr>
<tr><td>Status</td><td>${task.status}</td></tr>
<tr><td>Registered at</td><td>${task.createdAt}</td></tr>
</#list>
</tbody>
</table>
<div class="summary">Confirmed tasks: ${report.total?c}. Completed: ${report.completed?c}. Pending: ${report.pending?c}.</div>
</body></html>
