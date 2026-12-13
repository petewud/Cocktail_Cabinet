@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
package com.example.cocktailcabinet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

data class Tile(val key: String, val label: String, val count: Int, val editable: Boolean)

@Composable
fun App(vm: AppVM) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var editor by remember { mutableStateOf<Recipe?>(null) }

    val open = vm.recipes.firstOrNull { it.id == openId }

    if (editor != null) {
        BackHandler { editor = null }
        RecipeEditor(vm, editor!!, onDone = { editor = null }, onCancel = { editor = null })
    } else if (open != null) {
        BackHandler { openId = null }
        RecipeDetail(vm, open, onBack = { openId = null }, onEdit = { editor = open })
    } else {
        if (tab == 0 && category != null) BackHandler { category = null }
        Scaffold(
            topBar = {
                Column {
                    TopAppBar(title = { Text("Cocktail Cabinet", fontWeight = FontWeight.Bold) })
                    TabRow(selectedTabIndex = tab) {
                        listOf("Recipes", "My Bar", "Favourites").forEachIndexed { i, t ->
                            Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
                        }
                    }
                }
            },
            floatingActionButton = {
                if (tab == 0) FloatingActionButton(onClick = {
                    val cat = category?.takeIf { it != ALL && it != CAN } ?: ""
                    editor = Recipe(vm.newId(), "", cat, listOf(Ing("", "")), "")
                }) { Icon(Icons.Default.Add, "Add recipe") }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> RecipesTab(vm, category, { category = it }, { openId = it })
                    1 -> BarTab(vm)
                    else -> {
                        val favs = vm.recipes.filter { it.favourite }
                        if (favs.isEmpty()) Centered("No favourites yet. Tap the star on a recipe.")
                        else RecipeList(vm, favs) { openId = it }
                    }
                }
            }
        }
    }
}

@Composable
fun Centered(text: String) = Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
    Text(text, textAlign = TextAlign.Center)
}

@Composable
fun RecipesTab(vm: AppVM, category: String?, setCategory: (String?) -> Unit, open: (String) -> Unit) {
    var dialogFor by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    if (category == null) {
        val tiles = buildList {
            add(Tile(ALL, ALL, vm.recipes.size, false))
            add(Tile(CAN, CAN, vm.recipes.count { vm.missing(it).isEmpty() }, false))
            vm.categories.forEach { c -> add(Tile(c, c, vm.recipes.count { it.category == c }, true)) }
        }
        LazyVerticalGrid(
            GridCells.Fixed(2), contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            gridItems(tiles) { t ->
                Card(
                    Modifier.fillMaxWidth().height(100.dp).combinedClickable(
                        onClick = { setCategory(t.key) },
                        onLongClick = { if (t.editable) dialogFor = t.key }),
                    colors = CardDefaults.cardColors(
                        containerColor = if (t.key == CAN) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(t.label, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text("${t.count} recipes", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth().height(100.dp).combinedClickable(onClick = { creating = true })) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Add, null); Text("New category")
                    }
                }
            }
        }
    } else {
        val list = when (category) {
            ALL -> vm.recipes.toList()
            CAN -> vm.recipes.filter { vm.missing(it).isEmpty() }
            else -> vm.recipes.filter { it.category == category }
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { setCategory(null) }) { Icon(Icons.Default.ArrowBack, "Back") }
                Text(category, style = MaterialTheme.typography.titleLarge)
            }
            if (list.isEmpty()) Centered("Nothing here yet.") else RecipeList(vm, list.sortedBy { it.name }, open)
        }
    }

    if (creating) NameDialog("New category", "", null, { creating = false }) { vm.addCategory(it); creating = false }
    dialogFor?.let { c ->
        var confirm by remember { mutableStateOf(false) }
        if (confirm) {
            AlertDialog(onDismissRequest = { dialogFor = null }, title = { Text("Delete \"$c\"?") },
                text = { Text("Recipes in it stay in All but lose this category.") },
                confirmButton = { TextButton(onClick = { vm.deleteCategory(c); dialogFor = null }) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { dialogFor = null }) { Text("Cancel") } })
        } else {
            NameDialog("Edit category", c, { confirm = true }, { dialogFor = null }) { vm.renameCategory(c, it); dialogFor = null }
        }
    }
}

@Composable
fun NameDialog(title: String, initial: String, onDelete: (() -> Unit)?, onCancel: () -> Unit, onSave: (String) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = onCancel, title = { Text(title) },
        text = { OutlinedTextField(t, { t = it }, singleLine = true, label = { Text("Name") }) },
        confirmButton = { TextButton(onClick = { onSave(t) }) { Text("Save") } },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete") }
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        })
}

@Composable
fun RecipeList(vm: AppVM, list: List<Recipe>, open: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(list, key = { it.id }) { r ->
            val miss = vm.missing(r).size
            ListItem(
                modifier = Modifier.combinedClickable(onClick = { open(r.id) }),
                headlineContent = { Text(r.name) },
                supportingContent = { Text(if (r.category.isBlank()) "Uncategorised" else r.category) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (miss > 0) {
                            Icon(Icons.Default.Warning, "Missing", tint = MaterialTheme.colorScheme.error)
                            Text("$miss", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        } else Icon(Icons.Default.CheckCircle, "Ready", tint = MaterialTheme.colorScheme.secondary)
                        IconButton(onClick = { vm.toggleFav(r.id) }) {
                            Icon(if (r.favourite) Icons.Default.Star else Icons.Outlined.StarBorder, "Favourite",
                                tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                })
            HorizontalDivider()
        }
    }
}

@Composable
fun RecipeDetail(vm: AppVM, r: Recipe, onBack: () -> Unit, onEdit: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Scaffold(topBar = {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
            title = { Text(r.name, maxLines = 1) },
            actions = {
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Edit") }
                IconButton(onClick = { confirm = true }) { Icon(Icons.Default.Close, "Delete") }
                IconButton(onClick = { vm.toggleFav(r.id) }) {
                    Icon(if (r.favourite) Icons.Default.Star else Icons.Outlined.StarBorder, "Favourite",
                        tint = MaterialTheme.colorScheme.primary)
                }
            })
    }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            Text(if (r.category.isBlank()) "Uncategorised" else r.category, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(12.dp))
            Text("Ingredients", style = MaterialTheme.typography.titleMedium)
            r.ingredients.forEach { ing ->
                val missing = vm.missing(r).any { it === ing }
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                    Icon(if (missing) Icons.Default.Close else Icons.Default.Check, null,
                        tint = if (missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("${ing.amount} ${ing.name}".trim())
                        if (missing) {
                            val alts = vm.alternatives(ing.name)
                            Text(
                                if (alts.isEmpty()) "Missing" else "Missing. You could use: ${alts.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (alts.isEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Method", style = MaterialTheme.typography.titleMedium)
            Text(r.method)
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Delete recipe?") },
        text = { Text("Are you sure you want to delete \"${r.name}\"?") },
        confirmButton = { TextButton(onClick = { confirm = false; vm.delete(r.id); onBack() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}

@Composable
fun RecipeEditor(vm: AppVM, start: Recipe, onDone: () -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf(start.name) }
    var cat by remember { mutableStateOf(start.category) }
    var method by remember { mutableStateOf(start.method) }
    val names = remember { mutableStateListOf<String>().apply { addAll(start.ingredients.map { it.name }) } }
    val amts = remember { mutableStateListOf<String>().apply { addAll(start.ingredients.map { it.amount }) } }
    var menu by remember { mutableStateOf(false) }
    val isNew = vm.recipes.none { it.id == start.id }

    Scaffold(topBar = {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onCancel) { Icon(Icons.Default.Close, "Cancel") } },
            title = { Text(if (isNew) "New recipe" else "Edit recipe") },
            actions = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    val ings = names.indices.filter { names[it].isNotBlank() }.map { Ing(names[it].trim(), amts[it].trim()) }
                    vm.upsert(start.copy(name = name.trim(), category = cat, ingredients = ings, method = method.trim()))
                    onDone()
                }) { Text("Save") }
            })
    }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Box {
                OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Category: " + cat.ifBlank { "None" })
                }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { cat = ""; menu = false })
                    vm.categories.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { cat = c; menu = false }) }
                }
            }
            Text("Ingredients", style = MaterialTheme.typography.titleMedium)
            names.indices.forEach { i ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(amts[i], { amts[i] = it }, label = { Text("Amount") }, singleLine = true,
                        modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(names[i], { names[i] = it }, label = { Text("Ingredient") }, singleLine = true,
                        modifier = Modifier.weight(1.5f))
                    IconButton(onClick = { names.removeAt(i); amts.removeAt(i) }) { Icon(Icons.Default.Close, "Remove") }
                }
            }
            TextButton(onClick = { names.add(""); amts.add("") }) { Icon(Icons.Default.Add, null); Text("Add ingredient") }
            OutlinedTextField(method, { method = it }, label = { Text("Method") }, minLines = 4, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun BarTab(vm: AppVM) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var ml by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var editId by remember { mutableStateOf<String?>(null) }
    val sugg = if (name.isBlank()) emptyList()
    else SUGGEST.filter { it.first.contains(name, true) && !it.first.equals(name, true) }.take(5)

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(name, { name = it; ml = defaultSize(it).toString() }, label = { Text("Product") },
                singleLine = true, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                status = "Opening scanner..."
                GmsBarcodeScanning.getClient(ctx).startScan()
                    .addOnSuccessListener { b ->
                        val code = b.rawValue ?: return@addOnSuccessListener
                        status = "Looking up $code..."
                        Thread {
                            val res = lookupBarcode(code)
                            if (res != null) {
                                name = res.first; ml = (res.second ?: defaultSize(res.first)).toString()
                                status = "Found: ${res.first}. Check the size, then tap Add."
                            } else status = "Barcode $code not found. Type the product name instead."
                        }.start()
                    }
                    .addOnFailureListener { status = "Scan failed: ${it.message}" }
            }) { Icon(Icons.Default.QrCodeScanner, "Scan barcode") }
        }
        sugg.forEach { s ->
            Text("${s.first}  (${s.second} ml)", modifier = Modifier.fillMaxWidth()
                .combinedClickable(onClick = { name = s.first; ml = s.second.toString() }).padding(10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(ml, { ml = it.filter(Char::isDigit) }, label = { Text("Bottle size (ml)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Button(enabled = name.isNotBlank(), onClick = {
                vm.addBar(name, ml.toIntOrNull() ?: defaultSize(name)); name = ""; ml = ""; status = ""
            }) { Text("Add") }
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        if (vm.bar.isEmpty()) Centered("Your bar is empty. Add what you have above.")
        LazyColumn {
            items(vm.bar, key = { it.id }) { b ->
                ListItem(headlineContent = { Text(b.name) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AssistChip(onClick = { editId = b.id }, label = { Text("${b.ml} ml") },
                                leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(16.dp)) })
                            IconButton(onClick = { vm.removeBar(b.id) }) { Icon(Icons.Default.Delete, "Remove") }
                        }
                    })
                HorizontalDivider()
            }
        }
    }
    editId?.let { id ->
        val item = vm.bar.firstOrNull { it.id == id }
        if (item == null) editId = null else {
            var t by remember { mutableStateOf(item.ml.toString()) }
            AlertDialog(onDismissRequest = { editId = null }, title = { Text(item.name) },
                text = { OutlinedTextField(t, { t = it.filter(Char::isDigit) }, label = { Text("Amount (ml)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) },
                confirmButton = { TextButton(onClick = { vm.setMl(id, t.toIntOrNull() ?: item.ml); editId = null }) { Text("Save") } },
                dismissButton = { TextButton(onClick = { editId = null }) { Text("Cancel") } })
        }
    }
}
