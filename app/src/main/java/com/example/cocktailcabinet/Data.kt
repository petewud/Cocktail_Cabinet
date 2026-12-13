package com.example.cocktailcabinet

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.os.Handler
import android.os.Looper
import java.net.URLEncoder
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import androidx.lifecycle.AndroidViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class Ing(val name: String, val amount: String)
data class Category(val name: String, val icon: String)
data class Recipe(val id: String, val name: String, val category: String,
                  val ingredients: List<Ing>, val method: String,
                  val favourite: Boolean = false, val photo: String = "",
                  val notes: String = "", val rating: Int = 0)
data class BarItem(val id: String, val name: String, val ml: Int, val size: Int = 0)
data class Made(val id: String, val name: String, val time: Long)
data class Online(val id: String, val name: String, val ingredients: List<Ing>, val instructions: String, val thumb: String)
data class Saved(val recipes: List<Recipe>, val categories: List<Category>, val bar: List<BarItem>, val history: List<Made> = emptyList())
data class Backup(val saved: Saved, val photos: Map<String, String>)
data class Shop(val name: String, val unlocks: List<String>, val total: Int)
data class Use(val ing: Ing, val item: BarItem?, val ml: Int, val viaAlt: Boolean)

const val ALL = "All"
const val CAN = "Can make now"
const val RECENT = "Recently made"

val SUGGEST: List<Pair<String, Int>> = listOf(
    "Gin" to 700, "London Dry Gin" to 700, "Sloe Gin" to 700, "Vodka" to 700, "White Rum" to 700, "Dark Rum" to 700,
    "Spiced Rum" to 700, "Coconut Rum" to 700, "Cachaca" to 700, "Tequila" to 700, "Mezcal" to 700, "Pisco" to 700,
    "Bourbon" to 700, "Rye Whiskey" to 700, "Scotch Whisky" to 700, "Irish Whiskey" to 700, "Cognac" to 700, "Brandy" to 700,
    "Triple Sec" to 700, "Cointreau" to 700, "Blue Curacao" to 700, "Amaretto" to 700, "Coffee Liqueur" to 700,
    "Kahlua" to 700, "Baileys Irish Cream" to 700, "Campari" to 700, "Aperol" to 700, "Pimms No.1" to 700,
    "Sweet Vermouth" to 750, "Dry Vermouth" to 750, "Peach Schnapps" to 700, "Creme de Cacao" to 700,
    "Creme de Menthe" to 700, "Creme de Cassis" to 500, "Creme de Violette" to 700, "Absinthe" to 700,
    "Elderflower Liqueur" to 500, "Maraschino Liqueur" to 700, "Green Chartreuse" to 700, "Drambuie" to 700,
    "Galliano" to 700, "Sambuca" to 700, "Jagermeister" to 700, "Advocaat" to 700, "Midori" to 700, "Limoncello" to 700,
    "Chambord" to 500, "Cherry Brandy" to 700, "Apricot Brandy" to 700, "Ginger Liqueur" to 700, "Orange Liqueur" to 700,
    "Sugar Syrup" to 500, "Honey Syrup" to 350, "Orgeat Syrup" to 500, "Grenadine" to 500, "Angostura Bitters" to 200,
    "Orange Bitters" to 150, "Peychauds Bitters" to 150, "Prosecco" to 750, "Champagne" to 750, "Red Wine" to 750,
    "Dry Cider" to 500, "Guinness" to 440, "Tonic Water" to 1000, "Soda Water" to 1000, "Ginger Beer" to 500,
    "Ginger Ale" to 1000, "Cola" to 1000, "Lemonade" to 1000, "Lime Juice" to 250, "Lemon Juice" to 250,
    "Orange Juice" to 1000, "Cranberry Juice" to 1000, "Pineapple Juice" to 1000, "Grapefruit Juice" to 1000,
    "Apple Juice" to 1000, "Tomato Juice" to 1000, "Passion Fruit Puree" to 500, "Peach Puree" to 500, "Strawberry Puree" to 500, "Mango Puree" to 500, "Apple Liqueur" to 700, "Benedictine" to 700,
    "Coconut Cream" to 400, "Double Cream" to 300, "Single Cream" to 300, "Milk" to 1000, "Hot Chocolate" to 500,
    "Worcestershire Sauce" to 150, "Tabasco" to 60, "Espresso" to 250, "Egg White" to 100, "Black Tea" to 500
).sortedBy { it.first }

val SUBS: Map<String, List<String>> = mapOf(
    "triple sec" to listOf("cointreau", "curacao", "orange liqueur", "grand marnier"),
    "cointreau" to listOf("triple sec", "curacao", "orange liqueur"),
    "lime juice" to listOf("lemon juice"), "lemon juice" to listOf("lime juice"),
    "white rum" to listOf("rum", "spiced rum", "dark rum"), "dark rum" to listOf("rum", "spiced rum", "white rum"),
    "bourbon" to listOf("rye", "whiskey", "whisky"), "rye" to listOf("bourbon", "whiskey"),
    "scotch" to listOf("whisky", "whiskey", "bourbon"), "irish whiskey" to listOf("whiskey", "whisky", "bourbon"),
    "sweet vermouth" to listOf("vermouth"), "dry vermouth" to listOf("vermouth"),
    "sugar syrup" to listOf("simple syrup", "gomme", "agave", "honey"),
    "honey syrup" to listOf("sugar syrup", "honey"),
    "angostura" to listOf("bitters"), "orange bitters" to listOf("angostura", "bitters"),
    "prosecco" to listOf("champagne", "cava", "sparkling"), "champagne" to listOf("prosecco", "cava", "sparkling"),
    "tequila" to listOf("mezcal"), "campari" to listOf("aperol"), "aperol" to listOf("campari"),
    "soda water" to listOf("club soda", "sparkling water", "tonic"),
    "double cream" to listOf("single cream", "coconut cream", "milk"), "single cream" to listOf("double cream", "milk"),
    "coffee liqueur" to listOf("kahlua", "tia maria"), "amaretto" to listOf("disaronno"),
    "cognac" to listOf("brandy"), "brandy" to listOf("cognac"),
    "ginger beer" to listOf("ginger ale"), "ginger ale" to listOf("ginger beer"),
    "elderflower" to listOf("st germain"), "espresso" to listOf("coffee"),
    "kahlua" to listOf("coffee liqueur", "tia maria"),
    "orgeat" to listOf("amaretto"), "pisco" to listOf("white rum", "vodka")
)

private val MOD = setOf("white", "dark", "spiced", "london", "dry", "sweet", "golden", "light", "gold", "aged", "extra",
    "fresh", "freshly", "squeezed", "premium", "irish", "scotch", "blended", "single", "malt", "silver", "reposado",
    "blanco", "anejo", "black", "the", "of")
private val EXCL = setOf("sloe", "ginger", "elderflower", "pink", "coconut", "cream")

fun norm(s: String) = s.lowercase().trim()
fun toks(s: String): List<String> = s.lowercase().replace("whisky", "whiskey").replace("curaçao", "curacao")
    .replace("puree", "puree").split(Regex("[^a-z]+")).filter { it.isNotEmpty() }

fun matches(barName: String, need: String): Boolean {
    val b = toks(barName); val n = toks(need)
    if (b.isEmpty() || n.isEmpty()) return false
    val bs = b.toSet(); val ns = n.toSet()
    if (bs == ns) return true
    if (bs.containsAll(ns) && (bs - ns).all { it in MOD }) return true
    if (ns.containsAll(bs) && (ns - bs).all { it in MOD }) return true
    if (bs.containsAll(ns) && b.last() == n.last() && (bs - ns).none { it in EXCL }) return true
    return false
}
fun isFree(n: String) = norm(n).let { it == "ice" || it == "water" || it == "crushed ice" }

fun parseMl(q: String?): Int? {
    if (q == null) return null
    val m = Regex("(\\d+(?:[.,]\\d+)?)\\s*(ml|cl|l)\\b", RegexOption.IGNORE_CASE).find(q) ?: return null
    val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
    return when (m.groupValues[2].lowercase()) { "cl" -> v * 10; "l" -> v * 1000; else -> v }.toInt()
}
fun usedMl(a: String): Int? {
    val s = a.lowercase()
    parseMl(s)?.let { return it }
    val n = Regex("(\\d+(?:\\.\\d+)?)").find(s)?.value?.toDoubleOrNull() ?: 1.0
    return when {
        s.contains("tsp") -> (n * 5).toInt()
        s.contains("dash") -> n.toInt().coerceAtLeast(1)
        else -> null
    }
}
fun defaultSize(name: String): Int =
    SUGGEST.firstOrNull { it.first.equals(name.trim(), true) }?.second
        ?: SUGGEST.firstOrNull { name.contains(it.first, true) }?.second ?: 700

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

fun loadBmp(f: File, max: Int): Bitmap? = try {
    if (!f.exists()) null else {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var s = 1
        while (o.outWidth / s > max * 2 || o.outHeight / s > max * 2) s *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    }
} catch (e: Exception) { null }

fun fix(r: Recipe) = r.copy(notes = (r.notes as String?) ?: "", photo = (r.photo as String?) ?: "")

fun fmtNum(v: Double) = if (v == Math.floor(v)) v.toInt().toString() else String.format("%.1f", v)
fun scaleAmount(a: String, f: Int): String {
    if (f == 1) return a
    val m = Regex("^(\\d+(?:\\.\\d+)?)(.*)$").find(a.trim()) ?: return a
    return fmtNum(m.groupValues[1].toDouble() * f) + m.groupValues[2]
}

private val ALIAS = mapOf("light rum" to "White rum", "scotch" to "Scotch whisky", "simple syrup" to "Sugar syrup",
    "club soda" to "Soda water", "carbonated water" to "Soda water", "coca-cola" to "Cola", "coke" to "Cola",
    "heavy cream" to "Double cream", "light cream" to "Single cream", "half-and-half" to "Single cream",
    "whipping cream" to "Double cream", "7-up" to "Lemonade", "sprite" to "Lemonade", "gold rum" to "Dark rum")
fun alias(n: String) = ALIAS[norm(n)] ?: n.trim()

private val PANTRY = setOf("ice", "water", "sugar", "salt", "mint", "lime", "lemon", "orange", "cherry", "olive", "cucumber",
    "nutmeg", "cinnamon", "egg", "pepper", "celery", "peel", "slice", "wedge", "twist", "leaves", "powdered", "brown",
    "white", "cubes", "crushed", "cube", "apple", "strawberries", "strawberry", "raspberries", "pineapple", "cloves", "whipped")
fun isPantry(n: String) = toks(n).let { t -> t.isNotEmpty() && t.all { it in PANTRY } }

fun convertMeasure(m: String): String {
    val s = m.trim(); if (s.isEmpty()) return ""
    val g = Regex("^(?:(\\d+)\\s+)?(?:(\\d+)\\s*/\\s*(\\d+)|(\\d+(?:\\.\\d+)?))\\s*(.*)$").find(s) ?: return s
    val whole = g.groupValues[1].toDoubleOrNull() ?: 0.0
    val den = g.groupValues[3].toDoubleOrNull() ?: 0.0
    val frac = if (den != 0.0) (g.groupValues[2].toDoubleOrNull() ?: 0.0) / den else 0.0
    val dec = g.groupValues[4].toDoubleOrNull() ?: 0.0
    val n = whole + frac + dec
    val rest = g.groupValues[5].lowercase().trim()
    fun ml(f: Double) = "${Math.round(n * f)} ml"
    return when {
        rest.startsWith("oz") -> ml(30.0)
        rest.startsWith("cl") -> ml(10.0)
        rest.startsWith("ml") -> ml(1.0)
        rest.startsWith("tblsp") || rest.startsWith("tbsp") || rest.startsWith("tablespoon") -> ml(15.0)
        rest.startsWith("tsp") || rest.startsWith("teaspoon") -> "${fmtNum(n)} tsp"
        rest.startsWith("dash") -> "${fmtNum(n)} dashes"
        rest.startsWith("part") -> ml(30.0)
        rest.startsWith("shot") || rest.startsWith("jigger") -> ml(45.0)
        rest.startsWith("cup") -> ml(240.0)
        else -> s
    }
}

fun apiTerms(n: String): List<String> {
    val s = norm(n); val tk = toks(n).toSet(); val out = mutableListOf<String>()
    fun a(k: String, vararg t: String) { if (k in tk || (k.contains(' ') && s.contains(k))) out.addAll(t) }
    a("gin", "Gin"); a("vodka", "Vodka"); a("tequila", "Tequila"); a("bourbon", "Bourbon"); a("scotch", "Scotch")
    a("whiskey", "Scotch", "Bourbon"); a("irish", "Irish whiskey"); a("brandy", "Brandy"); a("cognac", "Cognac")
    if ("rum" in tk) { if ("dark" in tk) out.add("Dark rum") else if ("white" in tk || "light" in tk) out.add("Light rum") else out.addAll(listOf("Light rum", "Dark rum")) }
    if ("vermouth" in tk) { if ("dry" in tk) out.add("Dry Vermouth") else if ("sweet" in tk) out.add("Sweet Vermouth") else out.addAll(listOf("Dry Vermouth", "Sweet Vermouth")) }
    a("triple sec", "Triple sec"); a("cointreau", "Triple sec", "Cointreau"); a("amaretto", "Amaretto"); a("campari", "Campari")
    a("aperol", "Aperol"); a("kahlua", "Kahlua"); a("coffee liqueur", "Kahlua", "Coffee liqueur"); a("baileys", "Baileys irish cream")
    a("champagne", "Champagne"); a("prosecco", "Champagne"); a("curacao", "Blue Curacao"); a("peach schnapps", "Peach schnapps")
    a("cacao", "Creme de Cacao"); a("menthe", "Creme de Menthe"); a("cassis", "Creme de Cassis"); a("midori", "Midori melon liqueur")
    a("sambuca", "Sambuca"); a("absinthe", "Absinthe"); a("drambuie", "Drambuie"); a("galliano", "Galliano")
    a("sloe gin", "Sloe gin"); a("cherry brandy", "Cherry brandy"); a("apricot brandy", "Apricot brandy"); a("pimms", "Pimm's No.1")
    return if (out.isEmpty()) listOf(n.trim()) else out.distinct()
}

private fun seed(): Saved {
    var i = 0
    fun r(n: String, c: String, ing: String, m: String) = Recipe("seed-${i++}", n, c,
        ing.split("|").map { val p = it.split("="); Ing(p[0], p[1]) }, m)
    val l = listOf(
        // Classics
        r("Old Fashioned", "Classics", "Bourbon=50 ml|Sugar syrup=1 tsp|Angostura bitters=2 dashes|Ice=cubes|Orange peel=garnish", "Stir bourbon, syrup and bitters with ice for 30 seconds. Strain over a large ice cube and express orange peel over the top."),
        r("Martini", "Classics", "Gin=60 ml|Dry vermouth=10 ml|Ice=cubes|Olive=garnish", "Stir with ice until very cold, strain into a chilled coupe and garnish with an olive or lemon twist."),
        r("Manhattan", "Classics", "Rye whiskey=50 ml|Sweet vermouth=25 ml|Angostura bitters=2 dashes|Cherry=garnish", "Stir with ice, strain into a chilled coupe and garnish with a cherry."),
        r("Negroni", "Classics", "Gin=30 ml|Campari=30 ml|Sweet vermouth=30 ml|Orange slice=garnish", "Stir with ice, strain over fresh ice in a rocks glass. Garnish with orange."),
        r("Boulevardier", "Classics", "Bourbon=40 ml|Campari=30 ml|Sweet vermouth=30 ml|Orange peel=garnish", "Stir with ice, strain over a large cube and garnish with orange peel."),
        r("Sazerac", "Classics", "Rye whiskey=50 ml|Sugar syrup=1 tsp|Angostura bitters=3 dashes|Absinthe=rinse|Lemon peel=garnish", "Rinse a chilled glass with absinthe. Stir the rest with ice, strain in and garnish with lemon peel."),
        r("Espresso Martini", "Classics", "Vodka=50 ml|Coffee liqueur=25 ml|Espresso=30 ml|Ice=cubes", "Shake hard with ice and double strain into a chilled coupe. Garnish with three coffee beans."),
        r("Vesper", "Classics", "Gin=60 ml|Vodka=20 ml|Dry vermouth=10 ml|Lemon peel=garnish", "Shake with ice, strain into a chilled glass and garnish with a lemon peel."),
        r("Gibson", "Classics", "Gin=60 ml|Dry vermouth=10 ml|Cocktail onion=garnish", "Stir with ice, strain into a chilled coupe and garnish with a cocktail onion."),
        r("Rob Roy", "Classics", "Scotch whisky=50 ml|Sweet vermouth=25 ml|Angostura bitters=2 dashes|Cherry=garnish", "Stir with ice, strain into a chilled coupe and garnish with a cherry."),
        r("Americano", "Classics", "Campari=30 ml|Sweet vermouth=30 ml|Soda water=top|Ice=cubes|Orange slice=garnish", "Build over ice in a tumbler and top with soda."),
        r("Rusty Nail", "Classics", "Scotch whisky=50 ml|Drambuie=25 ml|Ice=cubes", "Build over ice in a rocks glass and stir."),
        r("Godfather", "Classics", "Scotch whisky=45 ml|Amaretto=15 ml|Ice=cubes", "Build over ice in a rocks glass and stir."),
        r("Stinger", "Classics", "Cognac=50 ml|Creme de menthe=20 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Black Russian", "Classics", "Vodka=50 ml|Coffee liqueur=25 ml|Ice=cubes", "Build over ice in a rocks glass and stir."),
        r("Vieux Carre", "Classics", "Rye whiskey=25 ml|Cognac=25 ml|Sweet vermouth=25 ml|Angostura bitters=2 dashes|Peychauds bitters=2 dashes", "Stir with ice and strain over fresh ice."),
        // Sours
        r("Margarita", "Sours", "Tequila=50 ml|Triple sec=25 ml|Lime juice=25 ml|Ice=cubes|Salt=rim", "Salt the rim of a glass. Shake with ice and strain over fresh ice."),
        r("Daiquiri", "Sours", "White rum=50 ml|Lime juice=25 ml|Sugar syrup=15 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Whiskey Sour", "Sours", "Bourbon=50 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Ice=cubes", "Shake with ice, strain over fresh ice and garnish with a cherry."),
        r("Cosmopolitan", "Sours", "Vodka=40 ml|Triple sec=15 ml|Cranberry juice=30 ml|Lime juice=15 ml|Ice=cubes", "Shake with ice and strain into a chilled martini glass."),
        r("Gimlet", "Sours", "Gin=60 ml|Lime juice=20 ml|Sugar syrup=15 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Sidecar", "Sours", "Cognac=50 ml|Triple sec=20 ml|Lemon juice=20 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Amaretto Sour", "Sours", "Amaretto=50 ml|Lemon juice=25 ml|Sugar syrup=10 ml|Ice=cubes", "Shake with ice, strain over fresh ice and garnish with a cherry."),
        r("Pisco Sour", "Sours", "Pisco=50 ml|Lime juice=25 ml|Sugar syrup=20 ml|Egg white=1|Angostura bitters=3 dashes|Ice=cubes", "Dry shake, then shake with ice. Strain into a coupe and dot bitters on the foam."),
        r("Clover Club", "Sours", "Gin=50 ml|Lemon juice=20 ml|Sugar syrup=15 ml|Raspberries=4|Egg white=1|Ice=cubes", "Muddle raspberries, add the rest, dry shake, then shake with ice and double strain."),
        r("Bramble", "Sours", "Gin=50 ml|Lemon juice=25 ml|Sugar syrup=12 ml|Creme de mure=15 ml|Ice=crushed", "Shake gin, lemon and syrup, strain over crushed ice and drizzle blackberry liqueur on top."),
        r("Aviation", "Sours", "Gin=45 ml|Maraschino liqueur=15 ml|Lemon juice=20 ml|Creme de violette=5 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Last Word", "Sours", "Gin=22 ml|Green chartreuse=22 ml|Maraschino liqueur=22 ml|Lime juice=22 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Penicillin", "Sours", "Scotch whisky=50 ml|Lemon juice=25 ml|Honey syrup=20 ml|Ginger liqueur=10 ml|Ice=cubes", "Shake with ice and strain over a large cube."),
        r("Paper Plane", "Sours", "Bourbon=25 ml|Aperol=25 ml|Amaretto=25 ml|Lemon juice=25 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Southside", "Sours", "Gin=50 ml|Lime juice=25 ml|Sugar syrup=15 ml|Mint leaves=6|Ice=cubes", "Shake with mint and ice, double strain into a chilled coupe."),
        r("Kamikaze", "Sours", "Vodka=30 ml|Triple sec=30 ml|Lime juice=30 ml|Ice=cubes", "Shake with ice and strain into a chilled glass."),
        r("Lemon Drop", "Sours", "Vodka=50 ml|Triple sec=15 ml|Lemon juice=25 ml|Sugar syrup=10 ml|Ice=cubes|Sugar=rim", "Sugar the rim. Shake with ice and strain into a chilled martini glass."),
        r("Bees Knees", "Sours", "Gin=50 ml|Lemon juice=25 ml|Honey syrup=20 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Hemingway Daiquiri", "Sours", "White rum=50 ml|Lime juice=20 ml|Grapefruit juice=20 ml|Maraschino liqueur=10 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Whiskey Smash", "Sours", "Bourbon=50 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Mint leaves=8|Ice=crushed", "Muddle mint, add the rest, shake and strain over crushed ice."),
        r("Brown Derby", "Sours", "Bourbon=50 ml|Grapefruit juice=40 ml|Honey syrup=15 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        // Long drinks
        r("Mojito", "Long Drinks", "White rum=50 ml|Lime juice=25 ml|Sugar syrup=15 ml|Mint leaves=8|Soda water=top|Ice=crushed", "Gently press mint with syrup and lime in a tall glass. Add rum and crushed ice, stir and top with soda."),
        r("Moscow Mule", "Long Drinks", "Vodka=50 ml|Lime juice=15 ml|Ginger beer=120 ml|Ice=cubes", "Build over ice in a mug and stir gently. Garnish with lime."),
        r("Gin and Tonic", "Long Drinks", "Gin=50 ml|Tonic water=150 ml|Ice=cubes|Lime wedge=garnish", "Pour gin over plenty of ice, top with tonic and garnish."),
        r("Tom Collins", "Long Drinks", "Gin=50 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Soda water=top|Ice=cubes", "Shake gin, lemon and syrup with ice. Strain into a tall glass over ice and top with soda."),
        r("Dark and Stormy", "Long Drinks", "Dark rum=50 ml|Ginger beer=120 ml|Lime juice=10 ml|Ice=cubes", "Fill a glass with ice and ginger beer, float the rum on top and add lime."),
        r("Paloma", "Long Drinks", "Tequila=50 ml|Grapefruit juice=60 ml|Lime juice=15 ml|Soda water=top|Ice=cubes", "Build over ice in a salt-rimmed glass and stir gently."),
        r("Cuba Libre", "Long Drinks", "White rum=50 ml|Cola=120 ml|Lime juice=10 ml|Ice=cubes", "Build over ice and stir. Garnish with a lime wedge."),
        r("Bloody Mary", "Long Drinks", "Vodka=50 ml|Tomato juice=100 ml|Lemon juice=15 ml|Worcestershire sauce=2 dashes|Tabasco=2 dashes|Ice=cubes", "Roll between two glasses with ice, pour into a tall glass and garnish with celery."),
        r("Gin Rickey", "Long Drinks", "Gin=50 ml|Lime juice=15 ml|Soda water=top|Ice=cubes", "Build over ice in a highball and stir."),
        r("Long Island Iced Tea", "Long Drinks", "Vodka=15 ml|Gin=15 ml|White rum=15 ml|Tequila=15 ml|Triple sec=15 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Cola=top|Ice=cubes", "Build over ice, top with cola and stir gently."),
        r("Singapore Sling", "Long Drinks", "Gin=30 ml|Cherry brandy=15 ml|Orange liqueur=7 ml|Pineapple juice=120 ml|Lime juice=15 ml|Grenadine=10 ml|Ice=cubes", "Shake with ice and strain into a tall glass over fresh ice."),
        r("Horses Neck", "Long Drinks", "Brandy=50 ml|Ginger ale=top|Angostura bitters=2 dashes|Ice=cubes|Lemon peel=garnish", "Spiral a lemon peel in a tall glass, add ice, brandy and bitters, then top with ginger ale."),
        r("Mint Julep", "Long Drinks", "Bourbon=60 ml|Sugar syrup=10 ml|Mint leaves=10|Ice=crushed", "Gently press mint with syrup, add bourbon and crushed ice, and stir until the glass frosts."),
        r("Whisky Highball", "Long Drinks", "Scotch whisky=50 ml|Soda water=top|Ice=cubes", "Build over ice in a tall glass, top with soda and stir once."),
        r("Gin Fizz", "Long Drinks", "Gin=50 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Soda water=top|Ice=cubes", "Shake the first three with ice, strain into a glass and top with soda."),
        r("Screwdriver", "Long Drinks", "Vodka=50 ml|Orange juice=120 ml|Ice=cubes", "Build over ice and stir."),
        r("Harvey Wallbanger", "Long Drinks", "Vodka=40 ml|Orange juice=120 ml|Galliano=15 ml|Ice=cubes", "Build vodka and juice over ice and float Galliano on top."),
        r("Vodka Tonic", "Long Drinks", "Vodka=50 ml|Tonic water=150 ml|Ice=cubes|Lime wedge=garnish", "Build over ice and garnish with lime."),
        r("Cape Codder", "Long Drinks", "Vodka=50 ml|Cranberry juice=100 ml|Lime juice=10 ml|Ice=cubes", "Build over ice and stir."),
        r("Sea Breeze", "Long Drinks", "Vodka=40 ml|Cranberry juice=90 ml|Grapefruit juice=30 ml|Ice=cubes", "Build over ice and stir."),
        r("Greyhound", "Long Drinks", "Vodka=50 ml|Grapefruit juice=120 ml|Ice=cubes", "Build over ice and stir."),
        r("Pimms Cup", "Long Drinks", "Pimms No.1=50 ml|Lemonade=100 ml|Ginger ale=50 ml|Cucumber=garnish|Mint leaves=4|Strawberries=garnish|Ice=cubes", "Fill a jug or tall glass with ice and fruit, add Pimm's and top with lemonade and ginger ale."),
        r("Jack and Coke", "Long Drinks", "Bourbon=50 ml|Cola=120 ml|Ice=cubes", "Build over ice and stir."),
        r("Whisky Mac", "Long Drinks", "Scotch whisky=50 ml|Ginger wine=25 ml", "Stir together in a tumbler, with or without ice."),
        r("Gin Basil Smash", "Long Drinks", "Gin=60 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Basil leaves=8|Ice=cubes", "Muddle basil, add the rest, shake hard and double strain over fresh ice."),
        r("Sloe Gin Fizz", "Long Drinks", "Sloe gin=50 ml|Lemon juice=20 ml|Sugar syrup=10 ml|Soda water=top|Ice=cubes", "Shake the first three with ice, strain over ice and top with soda."),
        // Tropical
        r("Pina Colada", "Tropical", "White rum=50 ml|Coconut cream=30 ml|Pineapple juice=90 ml|Ice=crushed", "Blend with crushed ice until smooth and garnish with pineapple."),
        r("Mai Tai", "Tropical", "White rum=30 ml|Dark rum=30 ml|Triple sec=15 ml|Lime juice=25 ml|Orgeat syrup=15 ml|Ice=crushed", "Shake with ice and pour unstrained into a rocks glass. Garnish with mint."),
        r("Tequila Sunrise", "Tropical", "Tequila=50 ml|Orange juice=100 ml|Grenadine=15 ml|Ice=cubes", "Build tequila and juice over ice, then pour grenadine slowly so it sinks."),
        r("Sex on the Beach", "Tropical", "Vodka=40 ml|Peach schnapps=20 ml|Orange juice=40 ml|Cranberry juice=40 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Blue Lagoon", "Tropical", "Vodka=40 ml|Blue curacao=20 ml|Lemonade=100 ml|Ice=cubes", "Build over ice and stir."),
        r("Jungle Bird", "Tropical", "Dark rum=45 ml|Campari=22 ml|Pineapple juice=45 ml|Lime juice=15 ml|Sugar syrup=15 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Hurricane", "Tropical", "White rum=30 ml|Dark rum=30 ml|Passion fruit puree=30 ml|Orange juice=30 ml|Lime juice=15 ml|Grenadine=10 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Painkiller", "Tropical", "Dark rum=60 ml|Pineapple juice=120 ml|Orange juice=30 ml|Coconut cream=30 ml|Ice=cubes", "Shake with ice, strain over crushed ice and grate nutmeg on top."),
        r("Caipirinha", "Tropical", "Cachaca=50 ml|Lime=half|Sugar=2 tsp|Ice=crushed", "Muddle lime with sugar, add cachaca and crushed ice, and stir."),
        r("Caipiroska", "Tropical", "Vodka=50 ml|Lime=half|Sugar=2 tsp|Ice=crushed", "Muddle lime with sugar, add vodka and crushed ice, and stir."),
        r("Planters Punch", "Tropical", "Dark rum=50 ml|Orange juice=40 ml|Pineapple juice=40 ml|Lime juice=20 ml|Grenadine=10 ml|Angostura bitters=2 dashes|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Blue Hawaiian", "Tropical", "White rum=30 ml|Blue curacao=20 ml|Coconut cream=30 ml|Pineapple juice=90 ml|Ice=crushed", "Blend with ice until smooth."),
        r("Malibu Sunset", "Tropical", "Coconut rum=40 ml|Pineapple juice=80 ml|Orange juice=40 ml|Grenadine=10 ml|Ice=cubes", "Build over ice and drizzle grenadine on top."),
        r("Rum Punch", "Tropical", "Dark rum=40 ml|White rum=20 ml|Orange juice=60 ml|Pineapple juice=60 ml|Lime juice=15 ml|Grenadine=10 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        // Creamy
        r("White Russian", "Creamy", "Vodka=50 ml|Coffee liqueur=25 ml|Double cream=30 ml|Ice=cubes", "Pour vodka and liqueur over ice and float cream on top."),
        r("Brandy Alexander", "Creamy", "Cognac=30 ml|Creme de cacao=30 ml|Double cream=30 ml|Ice=cubes", "Shake with ice, strain into a coupe and grate nutmeg on top."),
        r("Grasshopper", "Creamy", "Creme de menthe=30 ml|Creme de cacao=30 ml|Double cream=30 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Mudslide", "Creamy", "Vodka=30 ml|Coffee liqueur=30 ml|Baileys Irish Cream=30 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Baileys on Ice", "Creamy", "Baileys Irish Cream=50 ml|Ice=cubes", "Pour over plenty of ice."),
        r("Golden Cadillac", "Creamy", "Galliano=30 ml|Creme de cacao=30 ml|Double cream=30 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Snowball", "Creamy", "Advocaat=50 ml|Lime juice=10 ml|Lemonade=top|Ice=cubes|Cherry=garnish", "Pour advocaat and lime into a glass with ice, top with lemonade and stir gently."),
        r("Toasted Almond", "Creamy", "Amaretto=30 ml|Coffee liqueur=30 ml|Double cream=30 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Pink Squirrel", "Creamy", "Amaretto=30 ml|Creme de cacao=30 ml|Double cream=30 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Irish Cream Coffee Shake", "Creamy", "Baileys Irish Cream=40 ml|Espresso=30 ml|Single cream=30 ml|Ice=cubes", "Shake hard with ice and strain into a glass."),
        // Sparkling
        r("Aperol Spritz", "Sparkling", "Prosecco=90 ml|Aperol=60 ml|Soda water=30 ml|Ice=cubes|Orange slice=garnish", "Build over ice in a wine glass and stir gently."),
        r("Mimosa", "Sparkling", "Prosecco=75 ml|Orange juice=75 ml", "Pour juice into a flute and top with chilled Prosecco."),
        r("Bucks Fizz", "Sparkling", "Champagne=100 ml|Orange juice=50 ml", "Pour juice into a flute and top with champagne."),
        r("Bellini", "Sparkling", "Prosecco=100 ml|Peach puree=50 ml", "Add puree to a flute and top slowly with Prosecco."),
        r("Rossini", "Sparkling", "Prosecco=100 ml|Strawberry puree=50 ml", "Add puree to a flute and top slowly with Prosecco."),
        r("Kir Royale", "Sparkling", "Champagne=120 ml|Creme de cassis=15 ml", "Pour cassis into a flute and top with champagne."),
        r("French 75", "Sparkling", "Gin=30 ml|Lemon juice=15 ml|Sugar syrup=10 ml|Prosecco=60 ml|Ice=cubes", "Shake the first three with ice, strain into a flute and top with Prosecco."),
        r("Negroni Sbagliato", "Sparkling", "Campari=30 ml|Sweet vermouth=30 ml|Prosecco=60 ml|Ice=cubes|Orange slice=garnish", "Build over ice in a rocks glass and stir gently."),
        r("Hugo Spritz", "Sparkling", "Prosecco=90 ml|Elderflower liqueur=30 ml|Soda water=30 ml|Mint leaves=6|Ice=cubes", "Build over ice with mint in a wine glass and stir gently."),
        r("Black Velvet", "Sparkling", "Champagne=100 ml|Guinness=100 ml", "Pour the stout into a flute, then float the champagne over a spoon."),
        r("Champagne Cocktail", "Sparkling", "Champagne=120 ml|Angostura bitters=3 dashes|Sugar=1 cube|Cognac=10 ml", "Soak the sugar cube in bitters in a flute, add cognac and top with champagne."),
        r("Limoncello Spritz", "Sparkling", "Prosecco=90 ml|Limoncello=45 ml|Soda water=30 ml|Ice=cubes|Lemon slice=garnish", "Build over ice in a wine glass and stir gently."),
        // Shots
        r("B-52", "Shots", "Coffee liqueur=15 ml|Baileys Irish Cream=15 ml|Triple sec=15 ml", "Layer in a shot glass in order, pouring over the back of a spoon."),
        r("Jagerbomb", "Shots", "Jagermeister=35 ml|Energy drink=120 ml", "Drop a shot of Jagermeister into a glass of energy drink."),
        r("Tequila Slammer", "Shots", "Tequila=35 ml|Lemonade=35 ml", "Pour into a short glass, cover, slam on the table and drink while fizzing."),
        r("Slippery Nipple", "Shots", "Sambuca=25 ml|Baileys Irish Cream=15 ml", "Pour the sambuca, then float the Baileys on top."),
        r("Baby Guinness", "Shots", "Coffee liqueur=25 ml|Baileys Irish Cream=15 ml", "Pour the coffee liqueur, then float the Baileys on top to look like a pint of stout."),
        r("Kamikaze Shot", "Shots", "Vodka=25 ml|Triple sec=25 ml|Lime juice=25 ml|Ice=cubes", "Shake with ice and strain into two shot glasses."),
        // Hot drinks
        r("Irish Coffee", "Hot Drinks", "Irish whiskey=40 ml|Hot coffee=120 ml|Sugar syrup=1 tsp|Double cream=float", "Warm the glass. Mix whiskey, coffee and syrup, then float lightly whipped cream on top."),
        r("Hot Toddy", "Hot Drinks", "Scotch whisky=50 ml|Honey syrup=15 ml|Lemon juice=15 ml|Hot water=120 ml|Cinnamon stick=garnish", "Combine in a mug, stir and garnish with a cinnamon stick."),
        r("Mulled Wine", "Hot Drinks", "Red wine=750 ml|Orange juice=100 ml|Brandy=50 ml|Sugar=3 tbsp|Cinnamon stick=2|Cloves=6", "Warm gently without boiling for 20 minutes. Strain and serve hot. Makes about 6 servings."),
        r("Hot Buttered Rum", "Hot Drinks", "Dark rum=50 ml|Butter=1 tsp|Honey syrup=15 ml|Hot water=150 ml", "Stir everything together in a mug until the butter melts."),
        r("Spiked Hot Chocolate", "Hot Drinks", "Hot chocolate=200 ml|Baileys Irish Cream=40 ml|Double cream=garnish", "Pour Baileys into hot chocolate and top with cream."),
        r("Mulled Cider", "Hot Drinks", "Dry cider=500 ml|Apple juice=250 ml|Brandy=50 ml|Cinnamon stick=2|Cloves=6|Sugar=2 tbsp", "Warm gently with the spices for 15 minutes and strain. Makes about 4 servings."),
        // Mocktails
        r("Virgin Mojito", "Mocktails", "Lime juice=25 ml|Sugar syrup=15 ml|Mint leaves=8|Soda water=top|Ice=crushed", "Press mint with syrup and lime, add crushed ice and top with soda."),
        r("Shirley Temple", "Mocktails", "Ginger ale=150 ml|Grenadine=15 ml|Lime juice=10 ml|Ice=cubes|Cherry=garnish", "Build over ice and garnish with a cherry."),
        r("Virgin Colada", "Mocktails", "Coconut cream=30 ml|Pineapple juice=120 ml|Ice=crushed", "Blend with ice until smooth."),
        r("Virgin Mary", "Mocktails", "Tomato juice=150 ml|Lemon juice=15 ml|Worcestershire sauce=2 dashes|Tabasco=2 dashes|Ice=cubes", "Roll between two glasses with ice and garnish with celery."),
        r("Arnold Palmer", "Mocktails", "Black tea=100 ml|Lemonade=100 ml|Ice=cubes", "Combine over ice and garnish with lemon."),
        r("Cinderella", "Mocktails", "Orange juice=50 ml|Pineapple juice=50 ml|Lemon juice=25 ml|Grenadine=10 ml|Ginger ale=top|Ice=cubes", "Shake the juices with ice, strain over ice and top with ginger ale."),
        r("Lime and Soda", "Mocktails", "Lime juice=25 ml|Sugar syrup=10 ml|Soda water=top|Ice=cubes", "Build over ice and stir."),
        r("Ginger Lime Fizz", "Mocktails", "Ginger beer=120 ml|Lime juice=20 ml|Sugar syrup=10 ml|Ice=cubes", "Build over ice and garnish with lime."),
        // Classics (more)
        r("Bobby Burns", "Classics", "Scotch whisky=50 ml|Sweet vermouth=25 ml|Drambuie=5 ml|Lemon peel=garnish", "Stir with ice and strain into a chilled coupe."),
        r("Bronx", "Classics", "Gin=40 ml|Dry vermouth=10 ml|Sweet vermouth=10 ml|Orange juice=30 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Martinez", "Classics", "Gin=50 ml|Sweet vermouth=25 ml|Maraschino liqueur=10 ml|Orange bitters=2 dashes|Orange peel=garnish", "Stir with ice and strain into a chilled coupe."),
        r("Blood and Sand", "Classics", "Scotch whisky=25 ml|Cherry brandy=25 ml|Sweet vermouth=25 ml|Orange juice=25 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Dirty Martini", "Classics", "Vodka=60 ml|Dry vermouth=10 ml|Olive brine=10 ml|Olive=garnish|Ice=cubes", "Shake or stir with ice, strain into a chilled glass and garnish with olives."),
        r("Appletini", "Classics", "Vodka=40 ml|Apple liqueur=20 ml|Apple juice=30 ml|Lemon juice=10 ml|Ice=cubes", "Shake with ice and strain into a chilled martini glass."),
        r("Corpse Reviver No 2", "Classics", "Gin=25 ml|Cointreau=25 ml|Dry vermouth=25 ml|Lemon juice=25 ml|Absinthe=rinse|Ice=cubes", "Rinse a chilled coupe with absinthe. Shake the rest with ice and strain in."),
        r("Between the Sheets", "Classics", "White rum=25 ml|Cognac=25 ml|Triple sec=25 ml|Lemon juice=20 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        // Sours (more)
        r("Tommys Margarita", "Sours", "Tequila=50 ml|Lime juice=25 ml|Sugar syrup=12 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Strawberry Daiquiri", "Sours", "White rum=50 ml|Lime juice=25 ml|Strawberry puree=50 ml|Sugar syrup=10 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe, or blend with ice for a frozen version."),
        r("Jack Rose", "Sours", "Brandy=50 ml|Lemon juice=25 ml|Grenadine=15 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Ward Eight", "Sours", "Rye whiskey=50 ml|Lemon juice=20 ml|Orange juice=20 ml|Grenadine=10 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("New York Sour", "Sours", "Rye whiskey=50 ml|Lemon juice=25 ml|Sugar syrup=15 ml|Red wine=15 ml|Ice=cubes", "Shake the first three with ice, strain over ice and float red wine on top."),
        r("Gold Rush", "Sours", "Bourbon=60 ml|Lemon juice=22 ml|Honey syrup=22 ml|Ice=cubes", "Shake with ice and strain over a large cube."),
        r("Naked and Famous", "Sours", "Mezcal=22 ml|Aperol=22 ml|Green chartreuse=22 ml|Lime juice=22 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Oaxaca Old Fashioned", "Sours", "Tequila=45 ml|Mezcal=5 ml|Sugar syrup=1 tsp|Angostura bitters=2 dashes|Ice=cubes", "Stir with ice and strain over a large cube."),
        r("Midori Sour", "Sours", "Midori=40 ml|Lemon juice=20 ml|Sugar syrup=10 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Porn Star Martini", "Sours", "Vodka=50 ml|Passion fruit puree=30 ml|Sugar syrup=15 ml|Lime juice=15 ml|Prosecco=60 ml|Ice=cubes", "Shake the first four with ice and double strain into a coupe. Serve with a shot of Prosecco on the side."),
        // Long drinks (more)
        r("Elderflower Collins", "Long Drinks", "Gin=40 ml|Elderflower liqueur=20 ml|Lemon juice=20 ml|Soda water=top|Ice=cubes", "Shake the first three with ice, strain over ice and top with soda."),
        r("Gin Buck", "Long Drinks", "Gin=50 ml|Ginger beer=100 ml|Lemon juice=15 ml|Ice=cubes", "Build over ice and stir gently."),
        r("Kentucky Mule", "Long Drinks", "Bourbon=50 ml|Ginger beer=120 ml|Lime juice=15 ml|Ice=cubes", "Build over ice in a mug and stir gently."),
        r("Ranch Water", "Long Drinks", "Tequila=50 ml|Lime juice=25 ml|Soda water=top|Ice=cubes", "Build over ice in a tall glass and stir."),
        r("Woo Woo", "Long Drinks", "Vodka=40 ml|Peach schnapps=20 ml|Cranberry juice=60 ml|Ice=cubes", "Build over ice and stir."),
        r("Bay Breeze", "Long Drinks", "Vodka=40 ml|Cranberry juice=90 ml|Pineapple juice=30 ml|Ice=cubes", "Build over ice and stir."),
        r("Gin and It", "Long Drinks", "Gin=50 ml|Sweet vermouth=50 ml", "Stir together in a glass, with or without ice."),
        r("Gin and Lemonade", "Long Drinks", "Gin=50 ml|Lemonade=150 ml|Ice=cubes|Lemon slice=garnish", "Build over ice and garnish with lemon."),
        r("Whisky and Ginger", "Long Drinks", "Scotch whisky=50 ml|Ginger ale=top|Ice=cubes", "Build over ice and top with ginger ale."),
        r("Vodka Lime and Soda", "Long Drinks", "Vodka=50 ml|Lime juice=20 ml|Soda water=top|Ice=cubes", "Build over ice and stir."),
        r("Tequila and Tonic", "Long Drinks", "Tequila=50 ml|Tonic water=150 ml|Lime juice=10 ml|Ice=cubes", "Build over ice and garnish with lime."),
        r("Rum and Ginger", "Long Drinks", "Dark rum=50 ml|Ginger ale=top|Lime juice=10 ml|Ice=cubes", "Build over ice and stir."),
        // Tropical (more)
        r("Bahama Mama", "Tropical", "Dark rum=20 ml|Coconut rum=20 ml|Orange juice=60 ml|Pineapple juice=60 ml|Grenadine=10 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Miami Vice", "Tropical", "White rum=30 ml|Strawberry puree=60 ml|Coconut cream=30 ml|Pineapple juice=60 ml|Ice=crushed", "Blend the strawberry layer and the colada layer separately, then pour side by side."),
        r("Fuzzy Navel", "Tropical", "Peach schnapps=40 ml|Orange juice=100 ml|Ice=cubes", "Build over ice and stir."),
        r("Mango Daiquiri", "Tropical", "White rum=50 ml|Lime juice=25 ml|Mango puree=50 ml|Sugar syrup=10 ml|Ice=cubes", "Blend with ice until smooth."),
        r("Melon Ball", "Tropical", "Vodka=30 ml|Midori=30 ml|Orange juice=90 ml|Ice=cubes", "Build over ice and stir."),
        // Creamy (more)
        r("Gin Alexander", "Creamy", "Gin=30 ml|Creme de cacao=30 ml|Double cream=30 ml|Ice=cubes", "Shake with ice and strain into a chilled coupe."),
        r("Chocolate Martini", "Creamy", "Vodka=40 ml|Creme de cacao=30 ml|Double cream=20 ml|Ice=cubes", "Shake with ice and strain into a chilled martini glass."),
        r("Dirty Banana", "Creamy", "Dark rum=30 ml|Coffee liqueur=30 ml|Milk=60 ml|Banana=1|Ice=cubes", "Blend with ice until smooth."),
        // Sparkling (more)
        r("Pimms Royale", "Sparkling", "Pimms No.1=25 ml|Prosecco=100 ml|Cucumber=garnish", "Pour Pimm's into a flute and top with Prosecco."),
        r("Elderflower Fizz", "Sparkling", "Prosecco=100 ml|Elderflower liqueur=25 ml|Mint leaves=2", "Pour liqueur into a flute and top with Prosecco."),
        r("Chambord Royale", "Sparkling", "Prosecco=120 ml|Chambord=15 ml|Raspberries=2", "Pour Chambord into a flute and top with Prosecco."),
        r("Death in the Afternoon", "Sparkling", "Absinthe=30 ml|Champagne=100 ml", "Pour absinthe into a flute and top slowly with champagne."),
        r("Sgroppino", "Sparkling", "Prosecco=60 ml|Vodka=20 ml|Lemon sorbet=1 scoop", "Whisk the sorbet and vodka until creamy, then stir in Prosecco."),
        r("Campari Spritz", "Sparkling", "Prosecco=90 ml|Campari=60 ml|Soda water=30 ml|Ice=cubes|Orange slice=garnish", "Build over ice in a wine glass and stir gently."),
        // Shots (more)
        r("Melon Ball Shot", "Shots", "Vodka=20 ml|Midori=20 ml|Pineapple juice=20 ml|Ice=cubes", "Shake with ice and strain into a shot glass."),
        r("Irish Car Bomb", "Shots", "Guinness=150 ml|Baileys Irish Cream=15 ml|Irish whiskey=15 ml", "Layer the Baileys and whiskey in a shot glass, drop it into the stout and drink quickly."),
        r("Green Tea Shot", "Shots", "Irish whiskey=20 ml|Peach schnapps=20 ml|Lemon juice=20 ml|Soda water=splash|Ice=cubes", "Shake the first three with ice, strain into shot glasses and add a splash of soda."),
        r("Pickleback", "Shots", "Irish whiskey=35 ml|Pickle brine=35 ml", "Take the whiskey shot, then chase it with the pickle brine."),
        // Hot drinks (more)
        r("Baileys Coffee", "Hot Drinks", "Baileys Irish Cream=40 ml|Hot coffee=120 ml|Double cream=float", "Pour Baileys into hot coffee and top with cream."),
        r("Spiced Apple Rum", "Hot Drinks", "Spiced rum=40 ml|Apple juice=150 ml|Cinnamon stick=1|Honey syrup=10 ml", "Warm the juice with the cinnamon, add rum and honey, and serve hot."),
        r("Amaretto Coffee", "Hot Drinks", "Amaretto=40 ml|Hot coffee=120 ml|Double cream=float", "Pour amaretto into hot coffee and top with cream."),
        // Mocktails (more)
        r("Roy Rogers", "Mocktails", "Cola=150 ml|Grenadine=15 ml|Cherry=garnish|Ice=cubes", "Build over ice and garnish with a cherry."),
        r("Safe Sex on the Beach", "Mocktails", "Orange juice=60 ml|Cranberry juice=60 ml|Pineapple juice=60 ml|Peach puree=20 ml|Ice=cubes", "Shake with ice and strain over fresh ice."),
        r("Cranberry Spritz", "Mocktails", "Cranberry juice=60 ml|Lime juice=15 ml|Soda water=top|Ice=cubes", "Build over ice and stir gently."),
        r("Pineapple Ginger Cooler", "Mocktails", "Pineapple juice=100 ml|Ginger beer=100 ml|Lime juice=10 ml|Ice=cubes", "Build over ice and stir."),
        r("Lemon Lime and Bitters", "Mocktails", "Lemonade=top|Lime juice=20 ml|Angostura bitters=3 dashes|Ice=cubes", "Build over ice and stir gently."),
        // Festive
        r("Eggnog", "Festive", "Brandy=40 ml|Dark rum=20 ml|Milk=100 ml|Double cream=50 ml|Sugar syrup=20 ml|Egg=1", "Shake everything hard with ice, strain into a glass and grate nutmeg on top."),
        r("Poinsettia", "Festive", "Prosecco=100 ml|Cranberry juice=50 ml|Triple sec=15 ml", "Pour juice and triple sec into a flute and top with Prosecco."),
        r("Cranberry Mimosa", "Festive", "Prosecco=75 ml|Cranberry juice=75 ml|Cranberries=garnish", "Pour juice into a flute and top with Prosecco."),
        r("Christmas Mule", "Festive", "Vodka=50 ml|Cranberry juice=40 ml|Ginger beer=100 ml|Lime juice=10 ml|Ice=cubes", "Build over ice in a mug and garnish with cranberries and rosemary."),
        r("Sloe Gin Royale", "Festive", "Sloe gin=25 ml|Prosecco=100 ml", "Pour sloe gin into a flute and top with Prosecco."),
        r("Christmas Punch", "Festive", "Dark rum=40 ml|Cranberry juice=100 ml|Orange juice=50 ml|Ginger ale=top|Ice=cubes", "Build over ice and garnish with orange and cranberries."),
        r("Brandy Milk Punch", "Festive", "Brandy=50 ml|Milk=120 ml|Sugar syrup=15 ml|Ice=cubes", "Shake with ice, strain into a glass and grate nutmeg on top.")
    )
    val cats = listOf(Category("Classics", "bar"), Category("Sours", "sun"), Category("Long Drinks", "drink"),
        Category("Tropical", "beach"), Category("Creamy", "icecream"), Category("Sparkling", "party"),
        Category("Shots", "fire"), Category("Hot Drinks", "coffee"), Category("Mocktails", "leaf"), Category("Festive", "ice"))
    return Saved(l, cats, emptyList())
}

class AppVM(app: Application) : AndroidViewModel(app) {
    val recipes = mutableStateListOf<Recipe>()
    val categories = mutableStateListOf<Category>()
    val bar = mutableStateListOf<BarItem>()
    val history = mutableStateListOf<Made>()
    val onlineResults = mutableStateListOf<Online>()
    var onlineStatus by mutableStateOf("")
    var onlineBusy by mutableStateOf(false)
    var lowPct by mutableIntStateOf(20)
    var allowSubs by mutableStateOf(true)
    private val app = app
    private val file = File(app.filesDir, "state2.json")
    private val gson = Gson()
    private val prefs = app.getSharedPreferences("meta", 0)

    init {
        val existed = file.exists()
        val s: Saved = try {
            if (existed) gson.fromJson(file.readText(), object : TypeToken<Saved>() {}.type) else seed()
        } catch (e: Exception) { seed() }
        recipes.addAll(s.recipes.map { fix(it) }); categories.addAll(s.categories); bar.addAll(s.bar)
        history.addAll((s.history as List<Made>?) ?: emptyList())
        lowPct = prefs.getInt("lowPct", 20); allowSubs = prefs.getBoolean("subs", true)
        val sd = seed()
        if (existed) {
            val done = prefs.getInt("seedN", 119)
            val have = recipes.map { it.id }.toSet()
            sd.recipes.drop(done).filter { it.id !in have }.forEach { recipes.add(it) }
            sd.categories.filter { c -> categories.none { it.name == c.name } }.forEach { categories.add(it) }
        }
        prefs.edit().putInt("seedN", sd.recipes.size).apply()
        save()
    }

    fun updateLow(p: Int) { lowPct = p; prefs.edit().putInt("lowPct", p).apply() }
    fun updateSubs(b: Boolean) { allowSubs = b; prefs.edit().putBoolean("subs", b).apply() }
    fun setRating(id: String, v: Int) {
        val i = recipes.indexOfFirst { it.id == id }
        if (i >= 0) { recipes[i] = recipes[i].copy(rating = v); save() }
    }
    fun lowItems(): List<BarItem> = bar.filter { it.size > 0 && it.ml * 100 <= lowPct * it.size }
    fun recentRecipes(): List<Recipe> =
        history.reversed().map { it.id }.distinct().mapNotNull { id -> recipes.firstOrNull { it.id == id } }
    fun timesMade(id: String) = history.count { it.id == id }

    private fun save() {
        try { file.writeText(gson.toJson(Saved(recipes.toList(), categories.toList(), bar.toList(), history.toList()))) } catch (_: Exception) {}
    }
    fun photoFile(name: String) = File(app.filesDir, name)
    fun newId() = UUID.randomUUID().toString()

    fun upsert(r: Recipe) {
        val i = recipes.indexOfFirst { it.id == r.id }
        if (i >= 0) {
            val old = recipes[i].photo
            if (old.isNotBlank() && old != r.photo) photoFile(old).delete()
            recipes[i] = r
        } else recipes.add(r)
        save()
    }
    fun delete(id: String) {
        recipes.firstOrNull { it.id == id }?.photo?.takeIf { it.isNotBlank() }?.let { photoFile(it).delete() }
        recipes.removeAll { it.id == id }; save()
    }
    fun toggleFav(id: String) {
        val i = recipes.indexOfFirst { it.id == id }
        if (i >= 0) { recipes[i] = recipes[i].copy(favourite = !recipes[i].favourite); save() }
    }

    fun addCategory(n: String, icon: String) {
        val t = n.trim()
        if (t.isNotBlank() && categories.none { it.name == t }) { categories.add(Category(t, icon)); save() }
    }
    fun updateCategory(old: String, new: String, icon: String) {
        val n = new.trim(); if (n.isBlank()) return
        val i = categories.indexOfFirst { it.name == old }; if (i < 0) return
        categories[i] = Category(n, icon)
        if (n != old) for (k in recipes.indices) if (recipes[k].category == old) recipes[k] = recipes[k].copy(category = n)
        save()
    }
    fun deleteCategory(c: String) {
        categories.removeAll { it.name == c }
        for (k in recipes.indices) if (recipes[k].category == c) recipes[k] = recipes[k].copy(category = "")
        save()
    }

    fun addBar(name: String, ml: Int) {
        if (name.isBlank()) return
        bar.add(BarItem(newId(), name.trim(), ml, ml)); save()
    }
    fun setBar(id: String, ml: Int, size: Int) {
        val i = bar.indexOfFirst { it.id == id }
        if (i >= 0) { bar[i] = bar[i].copy(ml = ml, size = size); save() }
    }
    fun removeBar(id: String) { bar.removeAll { it.id == id }; save() }

    fun findItem(n: String): BarItem? =
        bar.firstOrNull { norm(it.name) == norm(n) && it.ml > 0 } ?: bar.firstOrNull { it.ml > 0 && matches(it.name, n) }
    fun has(n: String) = isFree(n) || findItem(n) != null
    fun status(ing: Ing): Int {
        val a = ing.amount.lowercase()
        if (a.contains("garnish") || a.contains("rim")) return 0
        if (has(ing.name)) return 0
        return if (alternativeItems(ing.name).isNotEmpty()) 1 else 2
    }
    fun missing(r: Recipe): List<Ing> = r.ingredients.filter { val s = status(it); s == 2 || (s == 1 && !allowSubs) }
    fun swaps(r: Recipe): Int = if (allowSubs) r.ingredients.count { status(it) == 1 } else 0
    fun alternativeItems(n: String): List<BarItem> {
        val key = norm(n)
        val alts = SUBS.entries.filter { key.contains(it.key) }.flatMap { it.value }
        return bar.filter { b -> b.ml > 0 && alts.any { norm(b.name).contains(it) } }
    }
    fun alternatives(n: String) = alternativeItems(n).map { it.name }.distinct()

    fun shopping(): List<Shop> {
        val un = LinkedHashMap<String, MutableList<String>>()
        val tot = HashMap<String, Int>()
        val disp = HashMap<String, String>()
        for (r in recipes) {
            val m = missing(r)
            for (ing in m) {
                val k = norm(ing.name)
                disp.putIfAbsent(k, ing.name.trim())
                tot[k] = (tot[k] ?: 0) + 1
                if (m.size == 1) un.getOrPut(k) { mutableListOf() }.add(r.name)
            }
        }
        return tot.keys.map { k -> Shop(disp[k]!!, un[k] ?: emptyList(), tot[k]!!) }
            .sortedWith(compareByDescending<Shop> { it.unlocks.size }.thenByDescending { it.total })
            .take(40)
    }

    fun plan(r: Recipe, servings: Int = 1): List<Use> = r.ingredients.mapNotNull { ing ->
        if (isFree(ing.name)) return@mapNotNull null
        val ml = usedMl(ing.amount) ?: return@mapNotNull null
        val direct = findItem(ing.name)
        val alt = if (direct == null) alternativeItems(ing.name).firstOrNull() else null
        Use(ing, direct ?: alt, ml * servings, direct == null && alt != null)
    }
    fun make(r: Recipe, p: List<Use>): List<String> {
        p.forEach { u ->
            val item = u.item ?: return@forEach
            val i = bar.indexOfFirst { b -> b.id == item.id }
            if (i >= 0) bar[i] = bar[i].copy(ml = maxOf(0, bar[i].ml - u.ml))
        }
        history.add(Made(r.id, r.name, System.currentTimeMillis()))
        while (history.size > 200) history.removeAt(0)
        save()
        val ids = p.mapNotNull { it.item?.id }.toSet()
        return lowItems().filter { it.id in ids }.map { it.name }
    }


    private fun http(url: String): String? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 10000
        c.setRequestProperty("User-Agent", "CocktailCabinet/1.0")
        c.inputStream.bufferedReader().readText()
    } catch (e: Exception) { null }

    private fun fetchOnline(id: String): Online? {
        val txt = http("https://www.thecocktaildb.com/api/json/v1/1/lookup.php?i=$id") ?: return null
        return try {
            val dr = JSONObject(txt).optJSONArray("drinks")?.getJSONObject(0) ?: return null
            fun g(k: String) = if (dr.isNull(k)) "" else dr.optString(k).trim()
            val ings = ArrayList<Ing>()
            for (i in 1..15) {
                val n = g("strIngredient$i")
                if (n.isBlank()) continue
                ings.add(Ing(alias(n), convertMeasure(g("strMeasure$i"))))
            }
            Online(id, g("strDrink"), ings, g("strInstructions"), g("strDrinkThumb"))
        } catch (e: Exception) { null }
    }

    private fun canMakeOnline(o: Online) = o.ingredients.all {
        isFree(it.name) || isPantry(it.name) || has(it.name) || (allowSubs && alternativeItems(it.name).isNotEmpty())
    }

    fun searchOnline() {
        if (onlineBusy) return
        val items = bar.filter { it.ml > 0 }.map { it.name }
        if (items.isEmpty()) { onlineStatus = "Add some bottles to My Bar first."; return }
        onlineBusy = true; onlineResults.clear(); onlineStatus = "Searching..."
        Thread {
            try {
                val terms = items.flatMap { apiTerms(it) }.distinct().take(16)
                val hits = HashMap<String, Int>()
                val known = recipes.map { norm(it.name) }.toSet()
                terms.forEach { t ->
                    val txt = http("https://www.thecocktaildb.com/api/json/v1/1/filter.php?i=" + URLEncoder.encode(t, "UTF-8"))
                    val arr = try { txt?.let { JSONObject(it).optJSONArray("drinks") } } catch (e: Exception) { null }
                    if (arr != null) for (k in 0 until arr.length()) {
                        val dr = arr.getJSONObject(k)
                        if (norm(dr.optString("strDrink")) !in known) {
                            val id = dr.optString("idDrink"); hits[id] = (hits[id] ?: 0) + 1
                        }
                    }
                }
                val cand = hits.entries.sortedByDescending { it.value }.take(90).map { it.key }
                val pool = Executors.newFixedThreadPool(6)
                val futures = cand.map { id -> pool.submit(Callable { fetchOnline(id) }) }
                var done = 0
                for (f in futures) {
                    val o = try { f.get() } catch (e: Exception) { null }
                    done++
                    if (o != null && canMakeOnline(o) && norm(o.name) !in known) onlineResults.add(o)
                    onlineStatus = "Checked $done of ${cand.size}. Found ${onlineResults.size} so far..."
                }
                pool.shutdown()
                onlineStatus = if (onlineResults.isEmpty()) "No new recipes found that match your bar."
                else "Found ${onlineResults.size} recipes you can make."
            } catch (e: Exception) { onlineStatus = "Search failed: ${e.message}" }
            onlineBusy = false
        }.start()
    }

    private fun downloadPhoto(url: String): String = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 10000
        val bytes = c.inputStream.use { it.readBytes() }
        val name = "photo_${System.nanoTime()}.jpg"
        File(app.filesDir, name).writeBytes(bytes)
        name
    } catch (e: Exception) { "" }

    fun addOnline(o: Online) {
        Thread {
            val ph = if (o.thumb.isNotBlank()) downloadPhoto(o.thumb + "/medium") else ""
            Handler(Looper.getMainLooper()).post {
                if (categories.none { it.name == "Online" }) categories.add(Category("Online", "globe"))
                recipes.add(Recipe(newId(), o.name, "Online", o.ingredients, o.instructions, photo = ph))
                onlineResults.removeAll { it.id == o.id }
                save()
            }
        }.start()
    }

    fun savePhoto(uri: Uri): String? = try {
        val bytes = app.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, b)
        var s = 1
        while (b.outWidth / s > 2560 || b.outHeight / s > 2560) s *= 2
        var bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = s })!!
        val rot = when (ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f
        }
        val sc = 1280f / maxOf(bmp.width, bmp.height)
        val m = Matrix().apply { if (sc < 1f) postScale(sc, sc); if (rot != 0f) postRotate(rot) }
        bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        val name = "photo_${System.currentTimeMillis()}.jpg"
        File(app.filesDir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        name
    } catch (e: Exception) { null }

    fun export(uri: Uri): String = try {
        val photos = HashMap<String, String>()
        recipes.forEach { r ->
            if (r.photo.isNotBlank() && photoFile(r.photo).exists())
                photos[r.photo] = Base64.encodeToString(photoFile(r.photo).readBytes(), Base64.NO_WRAP)
        }
        val json = gson.toJson(Backup(Saved(recipes.toList(), categories.toList(), bar.toList(), history.toList()), photos))
        app.contentResolver.openOutputStream(uri)!!.use { it.write(json.toByteArray()) }
        "Backup saved"
    } catch (e: Exception) { "Export failed: ${e.message}" }

    fun import(uri: Uri): String = try {
        val txt = app.contentResolver.openInputStream(uri)!!.use { String(it.readBytes()) }
        val b: Backup = gson.fromJson(txt, Backup::class.java)
        b.photos.forEach { (n, d) -> photoFile(n).writeBytes(Base64.decode(d, Base64.NO_WRAP)) }
        recipes.clear(); categories.clear(); bar.clear(); history.clear()
        recipes.addAll(b.saved.recipes.map { fix(it) }); categories.addAll(b.saved.categories); bar.addAll(b.saved.bar)
        history.addAll((b.saved.history as List<Made>?) ?: emptyList())
        save()
        "Backup restored"
    } catch (e: Exception) { "Import failed: ${e.message}" }
}
