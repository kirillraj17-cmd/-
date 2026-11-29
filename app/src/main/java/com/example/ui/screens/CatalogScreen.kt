package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PartEntity
import com.example.data.local.WorkCatalogEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.viewmodel.ServiceViewModel
import java.util.UUID

@Composable
fun CatalogScreen(
    viewModel: ServiceViewModel,
    canEdit: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Parts, 1 = Works
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val partsCount by viewModel.partsCount.collectAsStateWithLifecycle()
    val worksCount by viewModel.worksCount.collectAsStateWithLifecycle()
    val partModels by viewModel.partModels.collectAsStateWithLifecycle()
    val workModels by viewModel.workModels.collectAsStateWithLifecycle()
    val partFilter by viewModel.partFilter.collectAsStateWithLifecycle()
    val workFilter by viewModel.workFilter.collectAsStateWithLifecycle()
    val parts by viewModel.filteredParts.collectAsStateWithLifecycle()
    val works by viewModel.filteredWorks.collectAsStateWithLifecycle()

    var editingPartArticle by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingPart by rememberSaveable { mutableStateOf(false) }
    var editingWorkCode by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingWork by rememberSaveable { mutableStateOf(false) }

    val editingPart = remember(parts, editingPartArticle) {
        editingPartArticle?.let { art -> parts.firstOrNull { it.article == art } }
    }
    val editingWork = remember(works, editingWorkCode) {
        editingWorkCode?.let { code -> works.firstOrNull { it.code == code } }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = { if (selectedTab == 0) creatingPart = true else creatingWork = true },
                    modifier = Modifier.testTag("fab_catalog_add")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить в каталог")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) { Text("Запчасти ($partsCount)") }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) { Text("Работы ($worksCount)") }
                }

                if (importState.isImporting) {
                    Surface(shape = MaterialTheme.shapes.small, color = IndigoSoft, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(importState.statusText, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                val currentSearch = if (selectedTab == 0) partFilter.search else workFilter.search
                val currentCc = if (selectedTab == 0) partFilter.ccCategory else workFilter.ccCategory
                val currentModel = if (selectedTab == 0) partFilter.model else workFilter.model
                val allModels = if (selectedTab == 0) partModels else workModels
                val ccCategories = remember(allModels) { viewModel.ccCategoriesForModels(allModels) }
                val modelsInCc = remember(allModels, currentCc) { viewModel.modelsInCcCategory(allModels, currentCc) }

                OutlinedTextField(
                    value = currentSearch,
                    onValueChange = { q ->
                        if (selectedTab == 0) viewModel.updatePartFilter { it.copy(search = q) }
                        else viewModel.updateWorkFilter { it.copy(search = q) }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("catalog_search_input"),
                    placeholder = { Text(if (selectedTab == 0) "Артикул, название, группа..." else "Название работы или модель...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true
                )

                // CC category chips
                if (ccCategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = currentCc.isEmpty(),
                            onClick = {
                                if (selectedTab == 0) viewModel.updatePartFilter { it.copy(ccCategory = "", model = "") }
                                else viewModel.updateWorkFilter { it.copy(ccCategory = "", model = "") }
                            },
                            label = { Text("Все кубатуры") }
                        )
                        ccCategories.forEach { cc ->
                            FilterChip(
                                selected = currentCc == cc,
                                onClick = {
                                    val next = if (currentCc == cc) "" else cc
                                    if (selectedTab == 0) viewModel.updatePartFilter { it.copy(ccCategory = next, model = "") }
                                    else viewModel.updateWorkFilter { it.copy(ccCategory = next, model = "") }
                                },
                                label = { Text(if (cc.all { it.isDigit() }) "$cc cc" else cc) }
                            )
                        }
                    }
                }

                // Models in selected CC
                if (currentCc.isNotEmpty() && modelsInCc.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = currentModel.isEmpty(),
                            onClick = {
                                if (selectedTab == 0) viewModel.updatePartFilter { it.copy(model = "") }
                                else viewModel.updateWorkFilter { it.copy(model = "") }
                            },
                            label = { Text("Все модели") }
                        )
                        modelsInCc.take(20).forEach { m ->
                            FilterChip(
                                selected = currentModel == m,
                                onClick = {
                                    val next = if (currentModel == m) "" else m
                                    if (selectedTab == 0) viewModel.updatePartFilter { it.copy(model = next) }
                                    else viewModel.updateWorkFilter { it.copy(model = next) }
                                },
                                label = { Text(m) }
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (parts.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.Inventory2,
                        title = "Запчасти не найдены",
                        subtitle = "Попробуйте изменить поиск или кубатуру"
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(parts, key = { it.article }) { p ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = canEdit) { editingPartArticle = p.article },
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                        Text(
                                            "${p.article} · ${p.category}${if (p.partCategory.isNotBlank()) " · ${p.partCategory}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${p.price} ₽", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (p.stock > 0) {
                                            Surface(shape = MaterialTheme.shapes.small, color = EmeraldSoft) {
                                                Text(
                                                    "Ост: ${p.stock}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldDark,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (works.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.Inventory2,
                        title = "Работы не найдены",
                        subtitle = "Попробуйте изменить поиск или модель"
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(works, key = { it.code }) { w ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = canEdit) { editingWorkCode = w.code },
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(w.name, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                        Text("${w.model} · ${w.normHours} н/ч", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text("${w.price} ₽", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creatingPart || editingPart != null) {
        val target = editingPart
        var article by rememberSaveable(target?.article) { mutableStateOf(target?.article ?: "") }
        var name by rememberSaveable(target?.article) { mutableStateOf(target?.name ?: "") }
        var price by rememberSaveable(target?.article) { mutableStateOf((target?.price ?: 0).toString()) }
        var stock by rememberSaveable(target?.article) { mutableStateOf((target?.stock ?: 0).toString()) }
        var model by rememberSaveable(target?.article) { mutableStateOf(target?.category ?: "") }
        var group by rememberSaveable(target?.article) { mutableStateOf(target?.partCategory ?: "") }

        AlertDialog(
            onDismissRequest = { creatingPart = false; editingPartArticle = null },
            title = { Text(if (target == null) "Новая запчасть" else "Редактировать запчасть") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = article,
                        onValueChange = { if (target == null) article = it },
                        readOnly = target != null,
                        label = { Text("Артикул *") },
                        singleLine = true
                    )
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it.filter { c -> c.isDigit() } },
                            label = { Text("Цена ₽") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = stock,
                            onValueChange = { stock = it.filter { c -> c.isDigit() } },
                            label = { Text("Остаток") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Модель техники") }, singleLine = true)
                    OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Группа (узел)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (article.isNotBlank() && name.isNotBlank()) {
                        viewModel.savePart(
                            PartEntity(
                                article = article.trim(),
                                name = name.trim(),
                                price = price.toIntOrNull() ?: 0,
                                cost = target?.cost ?: 0,
                                stock = stock.toIntOrNull() ?: 0,
                                sold = target?.sold ?: 0,
                                category = model.trim(),
                                partCategory = group.trim()
                            )
                        )
                        creatingPart = false; editingPartArticle = null
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = {
                Row {
                    if (target != null) {
                        IconButton(onClick = {
                            viewModel.deletePart(target.article)
                            editingPartArticle = null
                        }) { Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = RoseAccent) }
                    }
                    TextButton(onClick = { creatingPart = false; editingPartArticle = null }) { Text("Отмена") }
                }
            }
        )
    }

    if (creatingWork || editingWork != null) {
        val target = editingWork
        var name by rememberSaveable(target?.code) { mutableStateOf(target?.name ?: "") }
        var model by rememberSaveable(target?.code) { mutableStateOf(target?.model ?: "Общая") }
        var normHours by rememberSaveable(target?.code) { mutableStateOf((target?.normHours ?: 1.0).toString()) }
        var price by rememberSaveable(target?.code) { mutableStateOf((target?.price ?: 3000).toString()) }

        AlertDialog(
            onDismissRequest = { creatingWork = false; editingWorkCode = null },
            title = { Text(if (target == null) "Новая работа" else "Редактировать работу") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название работы *") })
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Модель техники") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = normHours,
                            onValueChange = { normHours = it },
                            label = { Text("Нормо-часы") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it.filter { c -> c.isDigit() } },
                            label = { Text("Цена ₽") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveWorkCatalog(
                            WorkCatalogEntity(
                                code = target?.code ?: "W-${UUID.randomUUID().toString().take(8)}",
                                model = model.trim().ifEmpty { "Общая" },
                                name = name.trim(),
                                normHours = normHours.replace(',', '.').toDoubleOrNull() ?: 0.0,
                                price = price.toIntOrNull() ?: 0,
                                category = target?.category ?: "Общая"
                            )
                        )
                        creatingWork = false; editingWorkCode = null
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = {
                Row {
                    if (target != null) {
                        IconButton(onClick = {
                            viewModel.deleteWorkCatalog(target.code)
                            editingWorkCode = null
                        }) { Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = RoseAccent) }
                    }
                    TextButton(onClick = { creatingWork = false; editingWorkCode = null }) { Text("Отмена") }
                }
            }
        )
    }
}
