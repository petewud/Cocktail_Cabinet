package com.example.cocktailcabinet

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class Ing(val name: String, val amount: String)
data class Recipe(val id: String, val name: String, val category: String,
                  val ingredients: List<Ing>, val method: String, val favourite: Boolean = false)
data class BarItem(val id: String, val name: String, val ml: Int)
data class Saved(val recipes: List<Recipe>, val categories: List<String>, val bar: List<BarItem>)

const val ALL = "All"
const val CAN = "Can make now"

val SUGGEST: List<Pair<String, Int>> = listOf(
    "Gin" to 700, "London Dry Gin" to 700, "Vodka" to 700, "White Rum" to 700, "Dark Rum" to 700, "Spiced Rum" to 700,
    "Tequila" to 700, "Mezcal" to 700, "Bourbon" to 700, "Rye Whiskey" to 700, "Scotch Whisky" to 700, "Irish Whiskey" to 700,
    "Cognac" to 700, "Brandy" to 700, "Triple Sec" to 700, "Cointreau" to 700, "Blue Curacao" to 700, "Amaretto" to 700,
    "Coffee Liqueur" to 700, "Kahlua" to 700, "Baileys Irish Cream" to 700, "Campari" to 700, "Aperol" to 700,
    "Sweet Vermouth" to 750, "Dry Vermouth" to 750, "Peach Schnapps" to 700, "Creme de Cacao" to 700, "Creme de Menthe" to 700,
    "Creme de Cassis" to 500, "Absinthe" to 700, "Orgeat Syrup" to 500, "Sugar Syrup" to 500, "Grenadine" to 500,
    "Angostura Bitters" to 200, "Prosecco" to 750, "Champagne" to 750, "Tonic Water" to 1000, "Soda Water" to 1000,
    "Ginger Beer" to 500, "Cola" to 1000, "Lemonade" to 1000, "Lime Juice" to 250, "Lemon Juice" to 250,
    "Orange Juice" to 1000, "Cranberry Juice" to 1000, "Pineapple Juice" to 1000, "Grapefruit Juice" to 1000,
    "Tomato Juice" to 1000, "Coconut Cream" to 400, "Double Cream" to 300, "Worcestershire Sauce" to 150, "Tabasco" to 60,
    "Peach Puree" to 500, "Espresso" to 250
).sortedBy { it.first }

val SUBS: Map<String, List<String>> = mapOf(
    "triple sec" to listOf("cointreau", "curacao", "curaçao", "grand marnier"),
    "cointreau" to listOf("triple sec", "curacao", "grand marnier"),
    "lime juice" to listOf("lemon juice"), "lemon juice" to listOf("lime juice"),
    "white rum" to listOf("rum", "spiced rum", "dark rum"), "dark rum" to listOf("rum", "spiced rum", "white rum"),
    "bourbon" to listOf("rye", "whiskey", "whisky"), "rye" to listOf("bourbon", "whiskey"),
    "sweet vermouth" to listOf("vermouth"), "dry vermouth" to listOf("vermouth"),
    "sugar syrup" to listOf("simple syrup", "gomme", "agave", "honey"),
    "angostura" to listOf("bitters"), "prosecco" to listOf("champagne", "cava", "sparkling"),
    "champagne" to listOf("prosecco", "cava", "sparkling"), "tequila" to listOf("mezcal"),
    "campari" to listOf("aperol"), "aperol" to listOf("campari"),
    "soda water" to listOf("club soda", "sparkling water", "tonic"),
    "cream" to listOf("double cream", "coconut cream", "baileys"),
    "coffee liqueur" to listOf("kahlua", "tia maria"), "amaretto" to listOf("disaronno"),
    "cognac" to listOf("brandy"), "irish whiskey" to listOf("whiskey", "whisky", "bourbon"),
    "gin" to listOf("london dry"), "espresso" to listOf("coffee")
)

fun norm(s: String) = s.lowercase().trim()
fun matches(barName: String, need: String): Boolean {
    val a = norm(barName); val b = norm(need)
    return a.isNotEmpty() && b.isNotEmpty() && (a.contains(b) || b.contains(a))
}
fun isFree(n: String) = norm(n).let { it == "ice" || it == "water" || it == "crushed ice" }

private fun seed(): Saved {
    var i = 0
    fun r(n: String, c: String, ing: String, m: String) = Recipe("seed-${i++}", n, c,
        ing.split("|").map { val p = it.split("="); Ing(p[0], p[1]) }, m)
    val l = listOf(
        r("Old Fashioned", "Classics", "Bourbon=50 ml|Sugar syrup=1 tsp|Angostura bitters=2 dashes|Ice=cubes|Orange peel=garnish", "Stir bourbon, syrup and bitters with ice for 30 seconds. Strain over a large ice cube. Express orange peel over the top."),
        r("Martini", "Classics", "Gin=60 ml|Dry vermouth=10 ml|Ice=cubes|Olive=garnish", "Stir gin and vermouth with ice until very cold. Strain into a chilled coupe. Garnish with an olive or lemon twist."),
        r("Manhattan", "Classics", "Rye whiskey=50 ml|Sweet vermouth=25 ml|Angostura bitters=2 dashes|Cherry=garnish", "Stir with ice, strain into a chilled coupe, garnish with a cherry."),
        r("Negroni", "Classics", "Gin=30 ml|Campari=30 ml|Sweet vermouth=30 ml|Orange slice=garnish", "Stir with ice, strain over fresh ice in a rocks glass. Garnish with orange."),
        r("Boulevardier", "Classics", "Bourbon=40 ml|Campari=30 ml|Sweet vermouth=30 ml|Orange peel=garnish", "Stir with ice, strain over a large cube. Garnish with orange peel."),
        r("Sazerac", "Classics", "Rye whiskey=50 ml|Sugar syrup=1 tsp|Angostura bitters=3 dashes|Absinthe=rinse|Lemon peel=garnish", "Rinse a chilled glass with absinthe. Stir the rest with ice, strain into the glass. Garnish with lemon peel."),
        r("Espresso Martini", "Classics", "Vodka=50 ml|Coffee liqueur=25 ml|Espresso=30 ml|Ice=cubes", "Shake hard with ice. Double strain into a chilled coupe. Garnish with three coffee beans."),
        r("Margarita", "Sours", "Tequila=50 ml|Triple sec=25 ml|Lime juice=25 ml|Ice=cubes|Salt=rim", "Salt the rim of a glass. Shake with ice, strain over fresh ice."),
        r("Daiquiri", "Sours", "White rum=50 ml|Lime juice=25 ml|Sugar syrup=15 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Whiskey Sour", "Sours", "Bourbon=50 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Ice=cubes", "Shake with ice, strain over fresh ice. Garnish with a cherry."),
        r("Cosmopolitan", "Sours", "Vodka=40 ml|Triple sec=15 ml|Cranberry juice=30 ml|Lime juice=15 ml|Ice=cubes", "Shake with ice and strain into a chilled martini glass. Garnish with orange peel."),
        r("Gimlet", "Sours", "Gin=60 ml|Lime juice=20 ml|Sugar syrup=15 ml|Ice=cubes", "Shake with ice, strain into a chilled coupe."),
        r("Sidecar", "Sours", "Cognac=50 ml|Triple sec=20 ml|Lemon juice=20 ml|Ice=cubes", "Shake with ice, strain into a chilled coupe."),
        r("Amaretto Sour", "Sours", "Amaretto=50 ml|Lemon juice=25 ml|Sugar syrup=10 ml|Ice=cubes", "Shake with ice, strain over fresh ice. Garnish with a cherry."),
        r("Mojito", "Long Drinks", "White rum=50 ml|Lime juice=25 ml|Sugar syrup=15 ml|Mint leaves=8|Soda water=top|Ice=crushed", "Gently press mint with syrup and lime in a tall glass. Add rum and crushed ice, stir, top with soda."),
        r("Moscow Mule", "Long Drinks", "Vodka=50 ml|Lime juice=15 ml|Ginger beer=120 ml|Ice=cubes", "Build over ice in a mug. Stir gently. Garnish with lime."),
        r("Gin and Tonic", "Long Drinks", "Gin=50 ml|Tonic water=150 ml|Ice=cubes|Lime wedge=garnish", "Pour gin over plenty of ice, top with tonic, garnish."),
        r("Tom Collins", "Long Drinks", "Gin=50 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Soda water=top|Ice=cubes", "Shake gin, lemon and syrup with ice. Strain into a tall glass over ice and top with soda."),
        r("Dark and Stormy", "Long Drinks", "Dark rum=50 ml|Ginger beer=120 ml|Lime juice=10 ml|Ice=cubes", "Fill a glass with ice and ginger beer, float the rum on top, add lime."),
        r("Paloma", "Long Drinks", "Tequila=50 ml|Grapefruit juice=60 ml|Lime juice=15 ml|Soda water=top|Ice=cubes", "Build over ice in a salt-rimmed glass. Stir gently."),
        r("Cuba Libre", "Long Drinks", "White rum=50 ml|Cola=120 ml|Lime juice=10 ml|Ice=cubes", "Build over ice and stir. Garnish with a lime wedge."),
        r("Bloody Mary", "Long Drinks", "Vodka=50 ml|Tomato juice=100 ml|Lemon juice=15 ml|Worcestershire sauce=2 dashes|Tabasco=2 dashes|Ice=cubes", "Roll between two glasses with ice. Pour into a tall glass. Garnish with celery."),
        r("Pina Colada", "Tropical", "White rum=50 ml|Coconut cream=30 ml|Pineapple juice=90 ml|Ice=crushed", "Blend with crushed ice until smooth. Garnish with pineapple."),
        r("Mai Tai", "Tropical", "White rum=30 ml|Dark rum=30 ml|Triple sec=15 ml|Lime juice=25 ml|Orgeat syrup=15 ml|Ice=crushed", "Shake with ice, pour unstrained into a rocks glass. Garnish with mint."),
        r("Tequila Sunrise", "Tropical", "Tequila=50 ml|Orange juice=100 ml|Grenadine=15 ml|Ice=cubes", "Build tequila and juice over ice. Pour grenadine slowly so it sinks."),
        r("Sex on the Beach", "Tropical", "Vodka=40 ml|Peach schnapps=20 ml|Orange juice=40 ml|Cranberry juice=40 ml|Ice=cubes", "Shake with ice, strain over fresh ice."),
        r("Blue Lagoon", "Tropical", "Vodka=40 ml|Blue curacao=20 ml|Lemonade=100 ml|Ice=cubes", "Build over ice and stir."),
        r("White Russian", "Creamy", "Vodka=50 ml|Coffee liqueur=25 ml|Double cream=30 ml|Ice=cubes", "Pour vodka and liqueur over ice, float cream on top."),
        r("Brandy Alexander", "Creamy", "Cognac=30 ml|Creme de cacao=30 ml|Double cream=30 ml|Ice=cubes", "Shake with ice, strain into a coupe. Grate nutmeg on top."),
        r("Irish Coffee", "Creamy", "Irish whiskey=40 ml|Hot coffee=120 ml|Sugar syrup=1 tsp|Double cream=float", "Warm the glass. Mix whiskey, coffee and syrup, then float lightly whipped cream on top."),
        r("Grasshopper", "Creamy", "Creme de menthe=30 ml|Creme de cacao=30 ml|Double cream=30 ml|Ice=cubes", "Shake with ice, strain into a chilled coupe."),
        r("Aperol Spritz", "Sparkling", "Prosecco=90 ml|Aperol=60 ml|Soda water=30 ml|Ice=cubes|Orange slice=garnish", "Build over ice in a wine glass, stir gently."),
        r("Mimosa", "Sparkling", "Prosecco=75 ml|Orange juice=75 ml", "Pour juice into a flute and top with chilled Prosecco."),
        r("Bellini", "Sparkling", "Prosecco=100 ml|Peach puree=50 ml", "Add puree to a flute and top slowly with Prosecco."),
        r("Kir Royale", "Sparkling", "Champagne=120 ml|Creme de cassis=15 ml", "Pour cassis into a flute and top with champagne."),
        r("French 75", "Sparkling", "Gin=30 ml|Lemon juice=15 ml|Sugar syrup=10 ml|Prosecco=60 ml|Ice=cubes", "Shake the first three with ice, strain into a flute and top with Prosecco.")
    )
    return Saved(l, listOf("Classics", "Sours", "Long Drinks", "Tropical", "Creamy", "Sparkling"), emptyList())
}

class AppVM(app: Application) : AndroidViewModel(app) {
    val recipes = mutableStateListOf<Recipe>()
    val categories = mutableStateListOf<String>()
    val bar = mutableStateListOf<BarItem>()
    private val file = File(app.filesDir, "state.json")
    private val gson = Gson()

    init {
        val s: Saved = try {
            if (file.exists()) gson.fromJson(file.readText(), object : TypeToken<Saved>() {}.type) else seed()
        } catch (e: Exception) { seed() }
        recipes.addAll(s.recipes); categories.addAll(s.categories); bar.addAll(s.bar)
        save()
    }

    private fun save() {
        try { file.writeText(gson.toJson(Saved(recipes.toList(), categories.toList(), bar.toList()))) } catch (_: Exception) {}
    }

    fun upsert(r: Recipe) {
        val i = recipes.indexOfFirst { it.id == r.id }
        if (i >= 0) recipes[i] = r else recipes.add(r)
        save()
    }
    fun newId() = UUID.randomUUID().toString()
    fun delete(id: String) { recipes.removeAll { it.id == id }; save() }
    fun toggleFav(id: String) {
        val i = recipes.indexOfFirst { it.id == id }
        if (i >= 0) { recipes[i] = recipes[i].copy(favourite = !recipes[i].favourite); save() }
    }
    fun addCategory(n: String) { if (n.isNotBlank() && n.trim() !in categories) { categories.add(n.trim()); save() } }
    fun renameCategory(old: String, new: String) {
        val n = new.trim(); if (n.isBlank()) return
        val i = categories.indexOf(old); if (i < 0) return
        categories[i] = n
        for (k in recipes.indices) if (recipes[k].category == old) recipes[k] = recipes[k].copy(category = n)
        save()
    }
    fun deleteCategory(c: String) {
        categories.remove(c)
        for (k in recipes.indices) if (recipes[k].category == c) recipes[k] = recipes[k].copy(category = "")
        save()
    }
    fun addBar(name: String, ml: Int) {
        if (name.isBlank()) return
        bar.add(BarItem(newId(), name.trim(), ml)); save()
    }
    fun setMl(id: String, ml: Int) {
        val i = bar.indexOfFirst { it.id == id }
        if (i >= 0) { bar[i] = bar[i].copy(ml = ml); save() }
    }
    fun removeBar(id: String) { bar.removeAll { it.id == id }; save() }

    fun has(n: String) = isFree(n) || bar.any { matches(it.name, n) }
    fun missing(r: Recipe): List<Ing> =
        r.ingredients.filter { !it.amount.lowercase().contains("garnish") && !it.amount.lowercase().contains("rim") && !has(it.name) }
    fun alternatives(n: String): List<String> {
        val key = norm(n)
        val alts = SUBS.entries.filter { key.contains(it.key) }.flatMap { it.value }
        return bar.filter { b -> alts.any { norm(b.name).contains(it) } }.map { it.name }.distinct()
    }
}

fun defaultSize(name: String): Int =
    SUGGEST.firstOrNull { it.first.equals(name.trim(), true) }?.second
        ?: SUGGEST.firstOrNull { name.contains(it.first, true) }?.second ?: 700

fun parseMl(q: String?): Int? {
    if (q == null) return null
    val m = Regex("(\\d+(?:[.,]\\d+)?)\\s*(ml|cl|l)\\b", RegexOption.IGNORE_CASE).find(q) ?: return null
    val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
    return when (m.groupValues[2].lowercase()) { "cl" -> v * 10; "l" -> v * 1000; else -> v }.toInt()
}

fun lookupBarcode(code: String): Pair<String, Int?>? {
    return try {
        val c = URL("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=product_name,brands,quantity")
            .openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "CocktailCabinet/1.0")
        val o = JSONObject(c.inputStream.bufferedReader().readText())
        if (o.optInt("status") != 1) return null
        val p = o.getJSONObject("product")
        val name = p.optString("product_name").ifBlank { p.optString("brands") }
        if (name.isBlank()) null else name to parseMl(p.optString("quantity"))
    } catch (e: Exception) { null }
}
