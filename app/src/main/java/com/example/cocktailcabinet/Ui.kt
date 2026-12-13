@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
package com.example.cocktailcabinet

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

val ICONS: Map<String, ImageVector> = linkedMapOf(
    "bar" to Icons.Filled.LocalBar, "wine" to Icons.Filled.WineBar, "liquor" to Icons.Filled.Liquor,
    "beer" to Icons.Filled.SportsBar, "coffee" to Icons.Filled.Coffee, "icecream" to Icons.Filled.Icecream,
    "cake" to Icons.Filled.Cake, "party" to Icons.Filled.Celebration, "beach" to Icons.Filled.BeachAccess,
    "fire" to Icons.Filled.Whatshot, "ice" to Icons.Filled.AcUnit, "heart" to Icons.Filled.Favorite,
    "trophy" to Icons.Filled.EmojiEvents, "leaf" to Icons.Filled.Eco, "flower" to Icons.Filled.LocalFlorist,
    "night" to Icons.Filled.Nightlife, "sun" to Icons.Filled.WbSunny, "bolt" to Icons.Filled.Bolt,
    "drink" to Icons.Filled.LocalDrink, "spa" to Icons.Filled.Spa, "food" to Icons.Filled.Restaurant,
    "star" to Icons.Filled.Star,
    "anchor" to Icons.Filled.Anchor, "cloud" to Icons.Filled.Cloud, "diamond" to Icons.Filled.Diamond,
    "fastfood" to Icons.Filled.Fastfood, "grain" to Icons.Filled.Grain, "home" to Icons.Filled.Home,
    "cafe" to Icons.Filled.LocalCafe, "music" to Icons.Filled.MusicNote, "park" to Icons.Filled.Park,
    "pool" to Icons.Filled.Pool, "sailing" to Icons.Filled.Sailing, "moon" to Icons.Filled.Nightlight,
    "forest" to Icons.Filled.Forest, "mountain" to Icons.Filled.Landscape, "water" to Icons.Filled.WaterDrop,
    "tea" to Icons.Filled.EmojiFoodBeverage, "flight" to Icons.Filled.Flight, "globe" to Icons.Filled.Public,
    "cottage" to Icons.Filled.Cottage, "casino" to Icons.Filled.Casino, "fireplace" to Icons.Filled.Fireplace,
    "umbrella" to Icons.Filled.Umbrella, "pets" to Icons.Filled.Pets, "mood" to Icons.Filled.Mood,
    "rocket" to Icons.Filled.RocketLaunch, "bed" to Icons.Filled.Bedtime, "idea" to Icons.Filled.Lightbulb,
    "kitchen" to Icons.Filled.Kitchen
)
fun iconFor(k: String): ImageVector = ICONS[k] ?: Icons.Filled.LocalBar

val PALETTE = listOf(Color(0xFFFFB74D), Color(0xFF4DB6AC), Color(0xFFF06292), Color(0xFF9575CD),
    Color(0xFF64B5F6), Color(0xFF81C784), Color(0xFFFF8A65), Color(0xFFFFD54F))
fun catColor(n: String): Color = when (n) {
    ALL -> Color(0xFF9575CD); CAN -> Color(0xFF81C784); RECENT -> Color(0xFF64B5F6)
    else -> PALETTE[Math.abs(n.hashCode()) % PALETTE.size]
}
val BarBg = Color(0xFF2B1B4D)

data class Tile(val key: String, val label: String, val count: Int, val editable: Boolean, val icon: ImageVector, val color: Color)

@Composable
fun PhotoImage(vm: AppVM, name: String, modifier: Modifier, max: Int) {
    val bmp = remember(name) { loadBmp(vm.photoFile(name), max) }
    if (bmp != null) Image(bmp.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop)
}

@Composable
fun App(vm: AppVM) {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var editor by remember { mutableStateOf<Recipe?>(null) }
    var menu by remember { mutableStateOf(false) }
    var online by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var importUri by remember { mutableStateOf<Uri?>(null) }

    val exportL = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) Toast.makeText(ctx, vm.export(uri), Toast.LENGTH_LONG).show()
    }
    val importL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> importUri = uri }

    val open = vm.recipes.firstOrNull { it.id == openId }

    if (online) {
        BackHandler { online = false }
        OnlineScreen(vm) { online = false }
    } else if (editor != null) {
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
                    TopAppBar(
                        title = { Text("Cocktail Cabinet", fontWeight = FontWeight.Bold) },
                        navigationIcon = { Icon(Icons.Filled.LocalBar, null, tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 4.dp)) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = BarBg,
                            titleContentColor = Color.White, actionIconContentColor = Color.White),
                        actions = {
                            IconButton(onClick = { online = true }) { Icon(Icons.Default.Public, "Find recipes online") }
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Menu") }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text("Settings") }, onClick = { menu = false; settings = true })
                                DropdownMenuItem(text = { Text("Export backup") }, onClick = {
                                    menu = false; exportL.launch("cocktail-cabinet-backup.json") })
                                DropdownMenuItem(text = { Text("Import backup") }, onClick = {
                                    menu = false; importL.launch(arrayOf("*/*")) })
                            }
                        })
                    TabRow(selectedTabIndex = tab, containerColor = BarBg, contentColor = Color.White) {
                        listOf("Recipes", "My Bar", "Favourites").forEachIndexed { i, t ->
                            Tab(selected = tab == i, onClick = { tab = i },
                                selectedContentColor = MaterialTheme.colorScheme.primary,
                                unselectedContentColor = Color(0xFFB9AED0), text = {
                                    val n = vm.lowItems().size
                                    if (i == 1 && n > 0) BadgedBox(badge = { Badge { Text("$n") } }) { Text(t) } else Text(t)
                                })
                        }
                    }
                }
            },
            floatingActionButton = {
                if (tab == 0) FloatingActionButton(
                    containerColor = MaterialTheme.colorScheme.primary,
                    onClick = {
                        val cat = category?.takeIf { it != ALL && it != CAN && it != RECENT } ?: ""
                        editor = Recipe(vm.newId(), "", cat, listOf(Ing("", "")), "")
                    }) { Icon(Icons.Default.Add, "Add recipe") }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> RecipesTab(vm, category, { category = it }, { openId = it })
                    1 -> BarTab(vm)
                    else -> {
                        val favs = vm.recipes.filter { it.favourite }.sortedBy { it.name }
                        if (favs.isEmpty()) Centered("No favourites yet. Tap the star on a recipe.")
                        else RecipeList(vm, favs) { openId = it }
                    }
                }
            }
        }
    }

    if (settings) SettingsDialog(vm) { settings = false }
    importUri?.let { u ->
        AlertDialog(onDismissRequest = { importUri = null }, title = { Text("Restore backup?") },
            text = { Text("This replaces all current recipes, categories and bar contents.") },
            confirmButton = { TextButton(onClick = {
                Toast.makeText(ctx, vm.import(u), Toast.LENGTH_LONG).show(); importUri = null }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { importUri = null }) { Text("Cancel") } })
    }
}

@Composable
fun Centered(text: String) = Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
    Text(text, textAlign = TextAlign.Center)
}

@Composable
fun RecipesTab(vm: AppVM, category: String?, setCategory: (String?) -> Unit, open: (String) -> Unit) {
    var dialogFor by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(query, { query = it }, singleLine = true, placeholder = { Text("Search recipes or ingredients") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear") } },
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp))

        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            val res = vm.recipes.filter { r -> r.name.lowercase().contains(q) || r.ingredients.any { it.name.lowercase().contains(q) } }
                .sortedBy { it.name }
            if (res.isEmpty()) Centered("No matches.") else RecipeList(vm, res, open)
        } else if (category == null) {
            val tiles = buildList {
                add(Tile(ALL, ALL, vm.recipes.size, false, Icons.Filled.Apps, catColor(ALL)))
                add(Tile(CAN, CAN, vm.recipes.count { vm.missing(it).isEmpty() }, false, Icons.Filled.CheckCircle, catColor(CAN)))
                add(Tile(RECENT, RECENT, vm.recentRecipes().size, false, Icons.Filled.History, catColor(RECENT)))
                vm.categories.forEach { c ->
                    add(Tile(c.name, c.name, vm.recipes.count { it.category == c.name }, true, iconFor(c.icon), catColor(c.name)))
                }
            }
            LazyVerticalGrid(
                GridCells.Fixed(2), contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                gridItems(tiles) { t ->
                    Card(
                        Modifier.fillMaxWidth().height(108.dp).combinedClickable(
                            onClick = { setCategory(t.key) },
                            onLongClick = { if (t.editable) dialogFor = t.key }),
                        colors = CardDefaults.cardColors(containerColor = t.color.copy(alpha = 0.16f)),
                        border = BorderStroke(1.dp, t.color.copy(alpha = 0.55f))
                    ) {
                        Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(t.icon, null, tint = t.color, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(t.label, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text("${t.count} recipes", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth().height(108.dp).combinedClickable(onClick = { creating = true }),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = BorderStroke(1.dp, Color(0xFF6D6485))) {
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
                RECENT -> vm.recentRecipes()
                else -> vm.recipes.filter { it.category == category }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { setCategory(null) }) { Icon(Icons.Default.ArrowBack, "Back") }
                Text(category, style = MaterialTheme.typography.titleLarge, color = catColor(category))
            }
            if (list.isEmpty()) Centered("Nothing here yet.") else RecipeList(vm, if (category == RECENT) list else list.sortedBy { it.name }, open)
        }
    }

    if (creating) CategoryDialog("New category", "", "bar", null, { creating = false }) { n, ic ->
        vm.addCategory(n, ic); creating = false }
    dialogFor?.let { c ->
        var confirm by remember { mutableStateOf(false) }
        val cat = vm.categories.firstOrNull { it.name == c }
        if (cat == null) dialogFor = null
        else if (confirm) {
            AlertDialog(onDismissRequest = { dialogFor = null }, title = { Text("Delete \"$c\"?") },
                text = { Text("Recipes in it stay in All but lose this category.") },
                confirmButton = { TextButton(onClick = { vm.deleteCategory(c); dialogFor = null }) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { dialogFor = null }) { Text("Cancel") } })
        } else {
            CategoryDialog("Edit category", cat.name, cat.icon, { confirm = true }, { dialogFor = null }) { n, ic ->
                vm.updateCategory(c, n, ic); dialogFor = null }
        }
    }
}

@Composable
fun CategoryDialog(title: String, initialName: String, initialIcon: String, onDelete: (() -> Unit)?,
                   onCancel: () -> Unit, onSave: (String, String) -> Unit) {
    var t by remember { mutableStateOf(initialName) }
    var icon by remember { mutableStateOf(initialIcon) }
    AlertDialog(onDismissRequest = onCancel, title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(t, { t = it }, singleLine = true, label = { Text("Name") })
                Spacer(Modifier.height(12.dp))
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                ICONS.entries.chunked(6).forEach { row ->
                    Row {
                        row.forEach { (k, v) ->
                            IconButton(onClick = { icon = k },
                                modifier = Modifier.background(
                                    if (icon == k) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent, CircleShape)) {
                                Icon(v, k, tint = if (icon == k) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = t.isNotBlank(), onClick = { onSave(t, icon) }) { Text("Save") } },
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
            val sw = vm.swaps(r)
            val cat = vm.categories.firstOrNull { it.name == r.category }
            val col = catColor(r.category)
            ListItem(
                modifier = Modifier.combinedClickable(onClick = { open(r.id) }),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                leadingContent = {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(col.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                        if (r.photo.isNotBlank()) PhotoImage(vm, r.photo, Modifier.fillMaxSize(), 160)
                        else Icon(iconFor(cat?.icon ?: "bar"), null, tint = col)
                    }
                },
                headlineContent = { Text(r.name, fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text((if (r.category.isBlank()) "Uncategorised" else r.category) + (if (r.rating > 0) "   \u2605 ${r.rating}" else ""), color = col) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (miss > 0) {
                            Icon(Icons.Default.Warning, "Missing", tint = MaterialTheme.colorScheme.error)
                            Text("$miss", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        } else if (sw > 0) {
                            Icon(Icons.Default.SwapHoriz, "Swaps", tint = MaterialTheme.colorScheme.primary)
                            Text("$sw", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        } else Icon(Icons.Default.CheckCircle, "Ready", tint = MaterialTheme.colorScheme.secondary)
                        IconButton(onClick = { vm.toggleFav(r.id) }) {
                            Icon(if (r.favourite) Icons.Default.Star else Icons.Outlined.StarBorder, "Favourite",
                                tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                })
            HorizontalDivider(color = Color(0x22FFFFFF))
        }
    }
}

@Composable
fun RecipeDetail(vm: AppVM, r: Recipe, onBack: () -> Unit, onEdit: () -> Unit) {
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    var makeDlg by remember { mutableStateOf(false) }
    var servings by remember(r.id) { mutableIntStateOf(1) }
    var notes by remember(r.id) { mutableStateOf(r.notes) }
    Scaffold(topBar = {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BarBg, titleContentColor = Color.White,
                navigationIconContentColor = Color.White, actionIconContentColor = Color.White),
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
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
            if (r.photo.isNotBlank()) PhotoImage(vm, r.photo, Modifier.fillMaxWidth().height(220.dp), 1000)
            Column(Modifier.padding(16.dp)) {
                val made = vm.timesMade(r.id)
                Text((if (r.category.isBlank()) "Uncategorised" else r.category) +
                    (if (made > 0) "  -  made $made time" + (if (made == 1) "" else "s") else ""),
                    style = MaterialTheme.typography.labelLarge, color = catColor(r.category))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    (1..5).forEach { i ->
                        IconButton(onClick = { vm.setRating(r.id, if (r.rating == i) 0 else i) }, modifier = Modifier.size(40.dp)) {
                            Icon(if (i <= r.rating) Icons.Default.Star else Icons.Outlined.StarBorder, "Rate $i",
                                tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ingredients", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f))
                    Text("Servings", style = MaterialTheme.typography.labelLarge)
                    IconButton(onClick = { if (servings > 1) servings-- }) { Icon(Icons.Default.Remove, "Fewer") }
                    Text("$servings", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { if (servings < 20) servings++ }) { Icon(Icons.Default.Add, "More") }
                }
                r.ingredients.forEach { ing ->
                    val st = vm.status(ing)
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Icon(when (st) { 0 -> Icons.Default.Check; 1 -> Icons.Default.SwapHoriz; else -> Icons.Default.Close }, null,
                            tint = when (st) { 0 -> MaterialTheme.colorScheme.secondary; 1 -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.error })
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("${scaleAmount(ing.amount, servings)} ${ing.name}".trim())
                            if (st == 1) Text("Swap: use ${vm.alternatives(ing.name).joinToString(", ")}" +
                                (if (!vm.allowSubs) " (substitutes are off in Settings)" else ""),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            if (st == 2) Text("Missing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Method", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(r.method)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { makeDlg = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.LocalBar, null); Spacer(Modifier.width(8.dp)); Text("Make this drink")
                }
                Spacer(Modifier.height(20.dp))
                Text("Notes", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(notes, { notes = it }, placeholder = { Text("Your tweaks, tasting notes...") },
                    minLines = 2, modifier = Modifier.fillMaxWidth())
                if (notes != r.notes) TextButton(onClick = { vm.upsert(r.copy(notes = notes)) }) { Text("Save notes") }
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Delete recipe?") },
        text = { Text("Are you sure you want to delete \"${r.name}\"?") },
        confirmButton = { TextButton(onClick = { confirm = false; vm.delete(r.id); onBack() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
    if (makeDlg) {
        val plan = vm.plan(r, servings)
        AlertDialog(onDismissRequest = { makeDlg = false },
            title = { Text("Make " + (if (servings > 1) "$servings x " else "") + r.name + "?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("This takes these amounts out of your bar:")
                    Spacer(Modifier.height(8.dp))
                    if (plan.isEmpty()) Text("Nothing measurable to deduct.")
                    plan.forEach { u ->
                        val it = u.item
                        val line = if (it == null) "${u.ing.name}: not in your bar, skipped"
                        else "${it.name}: -${minOf(u.ml, it.ml)} ml (${it.ml} to ${maxOf(0, it.ml - u.ml)} ml)" +
                            (if (u.viaAlt) ", used instead of ${u.ing.name}" else "")
                        Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = {
                val low = vm.make(r, plan); makeDlg = false
                Toast.makeText(ctx, "Bar levels updated. Enjoy!" +
                    (if (low.isNotEmpty()) "\nRunning low: ${low.joinToString(", ")}" else ""), Toast.LENGTH_LONG).show() }) { Text("Make it") } },
            dismissButton = { TextButton(onClick = { makeDlg = false }) { Text("Cancel") } })
    }
}

@Composable
fun RecipeEditor(vm: AppVM, start: Recipe, onDone: () -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf(start.name) }
    var cat by remember { mutableStateOf(start.category) }
    var method by remember { mutableStateOf(start.method) }
    var photo by remember { mutableStateOf(start.photo) }
    val names = remember { mutableStateListOf<String>().apply { addAll(start.ingredients.map { it.name }) } }
    val amts = remember { mutableStateListOf<String>().apply { addAll(start.ingredients.map { it.amount }) } }
    var menu by remember { mutableStateOf(false) }
    val isNew = vm.recipes.none { it.id == start.id }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.savePhoto(uri)?.let { photo = it }
    }

    Scaffold(topBar = {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BarBg, titleContentColor = Color.White,
                navigationIconContentColor = Color.White, actionIconContentColor = MaterialTheme.colorScheme.primary),
            navigationIcon = { IconButton(onClick = onCancel) { Icon(Icons.Default.Close, "Cancel") } },
            title = { Text(if (isNew) "New recipe" else "Edit recipe") },
            actions = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    val ings = names.indices.filter { names[it].isNotBlank() }.map { Ing(names[it].trim(), amts[it].trim()) }
                    vm.upsert(start.copy(name = name.trim(), category = cat, ingredients = ings,
                        method = method.trim(), photo = photo))
                    onDone()
                }) { Text("Save") }
            })
    }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (photo.isNotBlank()) PhotoImage(vm, photo, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)), 800)
            Row {
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp))
                    Text(if (photo.isBlank()) "Add photo" else "Change photo")
                }
                if (photo.isNotBlank()) TextButton(onClick = { photo = "" }) { Text("Remove photo") }
            }
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Box {
                OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Category: " + cat.ifBlank { "None" })
                }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { cat = ""; menu = false })
                    vm.categories.forEach { c ->
                        DropdownMenuItem(text = { Text(c.name) },
                            leadingIcon = { Icon(iconFor(c.icon), null, tint = catColor(c.name)) },
                            onClick = { cat = c.name; menu = false })
                    }
                }
            }
            Text("Ingredients", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
fun BottlesView(vm: AppVM) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var ml by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var editId by remember { mutableStateOf<String?>(null) }
    val sugg = if (name.isBlank()) emptyList()
    else SUGGEST.filter { it.first.contains(name, true) && !it.first.equals(name, true) }.take(5)

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        val low = vm.lowItems()
        if (low.isNotEmpty()) Card(Modifier.fillMaxWidth().padding(bottom = 8.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0x33FF8A65)),
            border = BorderStroke(1.dp, Color(0xFFFF8A65))) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = Color(0xFFFF8A65))
                Spacer(Modifier.width(8.dp))
                Text("Running low (${vm.lowPct}% or less): " + low.joinToString(", ") { "${it.name} (${it.ml} ml)" },
                    style = MaterialTheme.typography.bodySmall)
            }
        }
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
            }) { Icon(Icons.Default.QrCodeScanner, "Scan barcode", tint = MaterialTheme.colorScheme.primary) }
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
                val full = if (b.size > 0) b.size else maxOf(b.ml, 1)
                val frac = (b.ml.toFloat() / full).coerceIn(0f, 1f)
                val col = when { b.ml == 0 -> MaterialTheme.colorScheme.error
                    frac < 0.2f -> Color(0xFFFF8A65); else -> MaterialTheme.colorScheme.secondary }
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(b.name, fontWeight = FontWeight.SemiBold) },
                    supportingContent = {
                        LinearProgressIndicator(progress = { frac }, color = col, trackColor = Color(0x33FFFFFF),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(CircleShape))
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AssistChip(onClick = { editId = b.id }, label = { Text("${b.ml} / $full ml") },
                                leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(16.dp)) })
                            IconButton(onClick = { vm.removeBar(b.id) }) { Icon(Icons.Default.Delete, "Remove") }
                        }
                    })
                HorizontalDivider(color = Color(0x22FFFFFF))
            }
        }
    }
    editId?.let { id ->
        val item = vm.bar.firstOrNull { it.id == id }
        if (item == null) editId = null else {
            val full0 = if (item.size > 0) item.size else maxOf(item.ml, 1)
            var left by remember { mutableStateOf(item.ml.toString()) }
            var size by remember { mutableStateOf(full0.toString()) }
            AlertDialog(onDismissRequest = { editId = null }, title = { Text(item.name) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(left, { left = it.filter(Char::isDigit) }, label = { Text("Amount left (ml)") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(size, { size = it.filter(Char::isDigit) }, label = { Text("Bottle size (ml)") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        TextButton(onClick = { left = size }) { Text("Set to full bottle") }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    val s = size.toIntOrNull() ?: full0
                    vm.setBar(id, (left.toIntOrNull() ?: item.ml).coerceAtLeast(0), s); editId = null }) { Text("Save") } },
                dismissButton = { TextButton(onClick = { editId = null }) { Text("Cancel") } })
        }
    }
}

@Composable
fun BarTab(vm: AppVM) {
    var view by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = view == 0, onClick = { view = 0 }, label = { Text("Bottles") },
                leadingIcon = { Icon(Icons.Default.LocalBar, null, Modifier.size(18.dp)) })
            FilterChip(selected = view == 1, onClick = { view = 1 }, label = { Text("Shopping list") },
                leadingIcon = { Icon(Icons.Default.ShoppingCart, null, Modifier.size(18.dp)) })
        }
        if (view == 0) BottlesView(vm) else ShoppingView(vm)
    }
}

@Composable
fun ShoppingView(vm: AppVM) {
    val list = vm.shopping()
    val low = vm.lowItems()
    if (list.isEmpty() && low.isEmpty()) {
        Centered("Nothing to suggest. You can already make everything, or your bar is empty.")
    } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 12.dp)) {
        if (low.isNotEmpty()) {
            item { Text("Restock", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFF8A65),
                modifier = Modifier.padding(bottom = 4.dp)) }
            items(low, key = { "low-" + it.id }) { b ->
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(b.name, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text("${b.ml} ml left of ${b.size} ml", style = MaterialTheme.typography.bodySmall) },
                    trailingContent = {
                        TextButton(onClick = { vm.setBar(b.id, b.size, b.size) }) {
                            Icon(Icons.Default.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Refilled")
                        }
                    })
                HorizontalDivider(color = Color(0x22FFFFFF))
            }
        }
        item {
            Text("Buy these to unlock more cocktails. Tap + once you have one to add it to your bar.",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 8.dp))
        }
        items(list, key = { it.name }) { s ->
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(s.name, fontWeight = FontWeight.SemiBold) },
                supportingContent = {
                    Text(
                        if (s.unlocks.isNotEmpty())
                            s.unlocks.take(4).joinToString(", ") + (if (s.unlocks.size > 4) " +${s.unlocks.size - 4} more" else "")
                        else "In ${s.total} recipes that also need other items",
                        style = MaterialTheme.typography.bodySmall)
                },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (s.unlocks.isNotEmpty()) Surface(shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)) {
                            Text("Unlocks ${s.unlocks.size}", color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        IconButton(onClick = { vm.addBar(s.name, defaultSize(s.name)) }) {
                            Icon(Icons.Default.AddCircle, "Add to bar", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                })
            HorizontalDivider(color = Color(0x22FFFFFF))
        }
    }
}

@Composable
fun SettingsDialog(vm: AppVM, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Low stock alert at ${vm.lowPct}% or less")
                Slider(value = vm.lowPct.toFloat(), onValueChange = { vm.updateLow(Math.round(it / 5f) * 5) },
                    valueRange = 5f..50f, steps = 8)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Count substitutes")
                        Text("A recipe counts as makeable if something in your bar can replace a missing ingredient.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = vm.allowSubs, onCheckedChange = { vm.updateSubs(it) })
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } })
}

@Composable
fun OnlineScreen(vm: AppVM, onBack: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BarBg, titleContentColor = Color.White,
                navigationIconContentColor = Color.White),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
            title = { Text("Find recipes online") })
    }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Searches TheCocktailDB for cocktails you can make with the bottles in your bar. " +
                    "Ice, sugar, salt, mint and common fruit are assumed to be in your kitchen.",
                    style = MaterialTheme.typography.bodySmall)
            }
            item {
                Button(onClick = { vm.searchOnline() }, enabled = !vm.onlineBusy, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Search, null); Spacer(Modifier.width(8.dp))
                    Text(if (vm.onlineBusy) "Searching..." else "Find recipes I can make")
                }
            }
            if (vm.onlineBusy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (vm.onlineStatus.isNotBlank()) item { Text(vm.onlineStatus) }
            if (vm.onlineResults.size > 1) item {
                OutlinedButton(onClick = { vm.onlineResults.toList().forEach { vm.addOnline(it) } }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add all ${vm.onlineResults.size} to my recipes")
                }
            }
            items(vm.onlineResults.toList(), key = { it.id }) { o ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(o.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(o.ingredients.joinToString(", ") { "${it.amount} ${it.name}".trim() },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(4.dp))
                        Text(o.instructions, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(onClick = { vm.addOnline(o) }) {
                                Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Add to my recipes")
                            }
                        }
                    }
                }
            }
        }
    }
}
