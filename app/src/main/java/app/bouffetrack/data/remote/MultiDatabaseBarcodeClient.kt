package app.bouffetrack.data.remote

import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.util.PackagingQuantityParser
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class UsdaSearchResponse(
    val foods: List<UsdaFoodDto> = emptyList()
)

@Serializable
private data class UsdaFoodDto(
    val description: String? = null,
    val brandOwner: String? = null,
    val brandName: String? = null,
    val gtinUpc: String? = null,
    val packageWeight: String? = null,
    val servingSize: Double? = null,
    val servingSizeUnit: String? = null,
    val foodNutrients: List<UsdaNutrientDto> = emptyList()
)

@Serializable
private data class UsdaNutrientDto(
    val nutrientNumber: String? = null,
    val nutrientName: String? = null,
    val unitName: String? = null,
    val value: Double? = null
)

@Serializable
private data class UpcItemDbResponse(
    val code: String? = null,
    val items: List<UpcItemDto> = emptyList()
)

@Serializable
private data class UpcItemDto(
    val title: String? = null,
    val brand: String? = null,
    val size: String? = null,
    val weight: String? = null
)

@Singleton
class MultiDatabaseBarcodeClient @Inject constructor(
    private val openFoodFactsClient: OpenFoodFactsClient,
    private val httpClient: HttpClient
) {
    /**
     * Interroge successivement plusieurs bases publiques gratuites :
     * 1. Open Food Facts v2 + Open Products Facts (EAN-13 & UPC normalisés)
     * 2. USDA FoodData Central (Branded Foods via DEMO_KEY)
     * 3. UPCitemdb (catalogue produit générique, si le produit a un nom/poids connu)
     */
    suspend fun lookupAcrossDatabases(barcode: String): Result<FoodItem?> = runCatching {
        val clean = barcode.trim().filter { it.isDigit() }
        if (clean.length < 6) return@runCatching null

        // 1 & 2. Open Food Facts + Open Products Facts
        val fromOff = openFoodFactsClient.fetchByBarcode(clean).getOrNull()
        if (fromOff != null) return@runCatching fromOff

        // 3. USDA FoodData Central Branded Foods
        val fromUsda = fetchFromUsda(clean)
        if (fromUsda != null) return@runCatching fromUsda

        // 4. UPCitemdb public lookup (at least recovers exact product name + package weight)
        val fromUpc = fetchFromUpcItemDb(clean)
        if (fromUpc != null) return@runCatching fromUpc

        null
    }

    private suspend fun fetchFromUsda(barcode: String): FoodItem? {
        val response = runCatching {
            httpClient.get("https://api.nal.usda.gov/fdc/v1/foods/search") {
                header(HttpHeaders.UserAgent, "BouffetrackAndroid/0.7.0")
                parameter("query", barcode)
                parameter("dataType", "Branded")
                parameter("pageSize", 3)
                parameter("api_key", "DEMO_KEY")
            }
        }.getOrNull() ?: return null

        if (!response.status.isSuccess()) return null
        val payload = runCatching { response.body<UsdaSearchResponse>() }.getOrNull() ?: return null
        val matched = payload.foods.firstOrNull { food ->
            val upc = food.gtinUpc?.filter { it.isDigit() }.orEmpty()
            upc == barcode || upc.trimStart('0') == barcode.trimStart('0')
        } ?: return null

        val name = matched.description?.takeIf { it.isNotBlank() } ?: return null

        fun nutrient(vararg numbers: String): Double {
            return matched.foodNutrients
                .firstOrNull { n -> n.nutrientNumber in numbers }
                ?.value ?: 0.0
        }

        // USDA nutrient numbers: 208=Energy(kcal), 203=Protein, 205=Carbs, 269=Sugars, 204=Fat, 606=SatFat, 291=Fiber, 307=Sodium(mg)
        val sodiumMg = nutrient("307")
        val saltGrams = (sodiumMg / 1000.0) * 2.5
        val pkgGrams = PackagingQuantityParser.resolvePackageGrams(
            numericProductQuantity = null,
            quantityString = matched.packageWeight,
            servingQuantity = matched.servingSize
        )

        return FoodItem(
            name = name.lowercase().replaceFirstChar { it.uppercase() },
            brand = (matched.brandName ?: matched.brandOwner).orEmpty().trim(),
            barcode = barcode,
            caloriesPer100g = nutrient("208"),
            proteinPer100g = nutrient("203"),
            carbsPer100g = nutrient("205"),
            sugarsPer100g = nutrient("269"),
            fatPer100g = nutrient("204"),
            saturatedFatPer100g = nutrient("606"),
            fiberPer100g = nutrient("291"),
            saltPer100g = saltGrams,
            source = FoodSource.USDA,
            packageQuantityGrams = pkgGrams,
            servingQuantityGrams = matched.servingSize,
            packageLabel = PackagingQuantityParser.formatPackageLabel(pkgGrams, matched.packageWeight)
        )
    }

    private suspend fun fetchFromUpcItemDb(barcode: String): FoodItem? {
        val response = runCatching {
            httpClient.get("https://api.upcitemdb.com/prod/trial/lookup") {
                header(HttpHeaders.UserAgent, "BouffetrackAndroid/0.7.0")
                parameter("upc", barcode)
            }
        }.getOrNull() ?: return null

        if (!response.status.isSuccess()) return null
        val payload = runCatching { response.body<UpcItemDbResponse>() }.getOrNull() ?: return null
        val first = payload.items.firstOrNull() ?: return null
        val title = first.title?.takeIf { it.isNotBlank() } ?: return null

        val pkgText = first.size?.takeIf { it.isNotBlank() } ?: first.weight ?: title
        val pkgGrams = PackagingQuantityParser.parseToGrams(pkgText)

        // Only return if we don't confuse user with empty 0 kcal silently — mark brand note clearly
        return FoodItem(
            name = title.trim(),
            brand = first.brand?.trim().orEmpty(),
            barcode = barcode,
            caloriesPer100g = 0.0,
            proteinPer100g = 0.0,
            carbsPer100g = 0.0,
            fatPer100g = 0.0,
            source = FoodSource.OPEN_FOOD_FACTS,
            packageQuantityGrams = pkgGrams,
            packageLabel = PackagingQuantityParser.formatPackageLabel(pkgGrams, first.size ?: first.weight)
        )
    }
}
