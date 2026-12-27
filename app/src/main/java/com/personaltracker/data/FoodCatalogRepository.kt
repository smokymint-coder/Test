package com.personaltracker.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Public food catalogue clients. Open Food Facts is the primary packaged-food
 * source; USDA is an optional additional source when the user supplies an API key.
 * All values in FoodProduct are normalized per 100 g.
 */
object FoodCatalogRepository {
    private val builtIn = listOf(
        food("Рис белый, сухой", 365.0, 7.1, 0.7, 80.0),
        food("Гречка, сухая", 343.0, 13.3, 3.4, 71.5),
        food("Овсяные хлопья", 366.0, 12.3, 6.1, 66.3),
        food("Яйцо куриное", 143.0, 12.6, 9.5, 0.7),
        food("Куриная грудка, сырая", 120.0, 22.5, 2.6, 0.0),
        food("Банан", 89.0, 1.1, 0.3, 22.8),
        food("Яблоко", 52.0, 0.3, 0.2, 13.8),
        food("Молоко 2.5%", 52.0, 2.8, 2.5, 4.7),
        food("Творог 5%", 121.0, 17.0, 5.0, 1.8),
        food("Картофель", 77.0, 2.0, 0.1, 17.5),
        food("Помидор", 18.0, 0.9, 0.2, 3.9),
        food("Огурец", 15.0, 0.7, 0.1, 3.6),
        food("Авокадо", 160.0, 2.0, 14.7, 8.5),
        food("Лосось", 208.0, 20.4, 13.4, 0.0),
        food("Оливковое масло", 884.0, 0.0, 100.0, 0.0)
    )

    private fun food(name: String, kcal: Double, protein: Double, fat: Double, carbs: Double) =
        FoodProduct(name = name, caloriesPer100 = kcal, proteinPer100 = protein,
            fatPer100 = fat, carbsPer100 = carbs, source = "Liora · offline")

    suspend fun search(query: String, usdaKey: String, dao: TrackerDao): List<FoodProduct> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val local = dao.searchFoodProducts("%$q%")
        val offline = builtIn.filter { it.name.contains(q, ignoreCase = true) }
        val remote = withContext(Dispatchers.IO) {
            val off = runCatching { searchOpenFoodFacts(q) }.getOrDefault(emptyList())
            val usda = if (usdaKey.isNotBlank()) runCatching { searchUsda(q, usdaKey) }.getOrDefault(emptyList()) else emptyList()
            off + usda
        }
        val combined = (offline + local + remote).distinctBy {
            if (it.barcode.isNotBlank()) "barcode:${it.barcode}" else "${it.name.lowercase(Locale.ROOT)}:${it.source}"
        }.sortedWith(
            compareBy<FoodProduct> { if (isRawOrGeneric(it)) 0 else 1 }
                .thenBy { if (isEnergyMismatch(it)) 1 else 0 }
                .thenBy { if (it.brand.isBlank()) 0 else 1 }
                .thenBy { if (it.source.contains("Liora", true)) 0 else 1 }
        ).take(30)
        combined.forEach { runCatching { dao.upsertFoodProduct(it) } }
        return combined
    }

    suspend fun byBarcode(barcode: String, dao: TrackerDao): FoodProduct? {
        val cached = dao.getFoodByBarcode(barcode)
        if (cached != null) return cached
        return withContext(Dispatchers.IO) { runCatching { fetchOpenFoodFactsBarcode(barcode) }.getOrNull() }
            ?.also { runCatching { dao.upsertFoodProduct(it) } }
    }

    private fun request(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "Liora-Android/1.0 (personal nutrition tracker)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) error("HTTP $code")
            JSONObject(body)
        } finally { connection.disconnect() }
    }

    private fun searchOpenFoodFacts(query: String): List<FoodProduct> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = request("https://world.openfoodfacts.org/cgi/search.json?search_terms=$encoded&json=1&page_size=20&fields=code,product_name,brands,nutriments")
        val products = json.optJSONArray("products") ?: return emptyList()
        return (0 until products.length()).mapNotNull { i ->
            val p = products.optJSONObject(i) ?: return@mapNotNull null
            parseOffProduct(p)
        }
    }

    private fun fetchOpenFoodFactsBarcode(barcode: String): FoodProduct? {
        val json = request("https://world.openfoodfacts.org/api/v2/product/$barcode.json?fields=code,product_name,brands,nutriments")
        if (json.optInt("status") != 1) return null
        return json.optJSONObject("product")?.let(::parseOffProduct)
    }

    private fun parseOffProduct(p: JSONObject): FoodProduct? {
        val name = p.optString("product_name").trim()
        if (name.isBlank()) return null
        val n = p.optJSONObject("nutriments") ?: return null
        val kcal = n.optDouble("energy-kcal_100g", Double.NaN).let {
            if (it.isFinite()) it else n.optDouble("energy_100g", Double.NaN).let { kj -> if (kj.isFinite()) kj / 4.184 else Double.NaN }
        }
        val protein = n.optDouble("proteins_100g", Double.NaN)
        val fat = n.optDouble("fat_100g", Double.NaN)
        val carbs = n.optDouble("carbohydrates_100g", Double.NaN)
        if (!kcal.isFinite() || !protein.isFinite() || !fat.isFinite() || !carbs.isFinite()) return null
        return FoodProduct(barcode = p.optString("code"), name = name,
            brand = p.optString("brands"), caloriesPer100 = kcal, proteinPer100 = protein,
            fatPer100 = fat, carbsPer100 = carbs, source = "Open Food Facts")
    }
    
    private fun isRawOrGeneric(food: FoodProduct): Boolean {
        val name = food.name.lowercase(Locale.ROOT)
        val source = food.source.lowercase(Locale.ROOT)
        return name.contains("raw") || name.contains("fresh") || name.contains("свеж") ||
            (source.contains("liora") && food.brand.isBlank())
    }

    private fun isEnergyMismatch(food: FoodProduct): Boolean {
        val macroKcal = food.proteinPer100 * 4.0 + food.carbsPer100 * 4.0 + food.fatPer100 * 9.0
        if (!macroKcal.isFinite() || !food.caloriesPer100.isFinite() || food.caloriesPer100 <= 0.0) return true
        // Fiber and sugar alcohols can explain some differences; flag only large gaps.
        return kotlin.math.abs(food.caloriesPer100 - macroKcal) > maxOf(45.0, food.caloriesPer100 * 0.25)
    }

    private fun searchUsda(query: String, apiKey: String): List<FoodProduct> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = request("https://api.nal.usda.gov/fdc/v1/foods/search?query=$encoded&pageSize=15&api_key=${URLEncoder.encode(apiKey, "UTF-8")}")
        val foods = json.optJSONArray("foods") ?: return emptyList()
        return (0 until foods.length()).mapNotNull { i ->
            val item = foods.optJSONObject(i) ?: return@mapNotNull null
            val nutrients = item.optJSONArray("foodNutrients") ?: return@mapNotNull null
            var kcal = Double.NaN; var protein = Double.NaN; var fat = Double.NaN; var carbs = Double.NaN
            var fallbackEnergyKj = Double.NaN
            for (j in 0 until nutrients.length()) {
                val n = nutrients.optJSONObject(j) ?: continue
                val name = n.optString("nutrientName").lowercase(Locale.ROOT)
                val number = n.optString("nutrientNumber")
                val unit = n.optString("unitName")
                val value = n.optDouble("value", Double.NaN)
                if (!value.isFinite()) continue
                when {
                    number == "208" || (name.contains("energy") && unit.equals("kcal", true)) -> kcal = value
                    number == "268" || (name.contains("energy") && unit.equals("kj", true)) -> fallbackEnergyKj = value
                    number == "203" || name == "protein" -> protein = value
                    number == "204" || name.contains("total lipid") -> fat = value
                    number == "205" || name.contains("carbohydrate, by difference") -> carbs = value
                }
            }
            if (!kcal.isFinite() && fallbackEnergyKj.isFinite()) kcal = fallbackEnergyKj / 4.184
            if (!kcal.isFinite() || !protein.isFinite() || !fat.isFinite() || !carbs.isFinite()) return@mapNotNull null
            FoodProduct(name = item.optString("description"), brand = item.optString("brandOwner"),
                caloriesPer100 = kcal, proteinPer100 = protein, fatPer100 = fat,
                carbsPer100 = carbs, source = "USDA FoodData Central")
        }
    }
}
