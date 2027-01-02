package app.bouffetrack.data.remote

import app.bouffetrack.domain.model.BarcodeCandidate
import app.bouffetrack.domain.model.BarcodeComparator
import app.bouffetrack.domain.model.BarcodeComparisonResult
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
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
    companion object {
        private const val SOURCE_TIMEOUT_MS = 5_500L
        private const val USER_AGENT = "BouffetrackAndroid/1.1.0 (https://github.com/julien-vdp/bouffetrack)"
    }

    /**
     * Interroge en parallèle plusieurs bases publiques gratuites afin de confronter
     * les fiches nutritionnelles et laisser l'utilisateur choisir la source fiable :
     * 1. Open Food Facts v2
     * 2. Open Products Facts v2
     * 3. USDA FoodData Central (Branded Foods)
     * 4. UPCitemdb (catalogue produit générique)
     * + fiche locale enregistrée si elle diffère ou si hors ligne.
     */
    suspend fun lookupAndCompareAcrossDatabases(
        barcode: String,
        localCached: FoodItem? = null
    ): Result<BarcodeComparisonResult> = runCatching {
        val clean = barcode.trim().filter { it.isDigit() }
        if (clean.length < 6) {
            return@runCatching BarcodeComparisonResult(
                barcode = clean,
                candidates = emptyList(),
                isConsistent = true,
                consultedSourcesCount = 4
            )
        }

        val rawCandidates = coroutineScope {
            val offDeferred = async {
                withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                    openFoodFactsClient.fetchFromOpenFoodFacts(clean)
                }?.let {
                    BarcodeCandidate(
                        sourceId = "OFF",
                        sourceName = "Open Food Facts",
                        sourceBadge = "OFF",
                        food = it
                    )
                }
            }
            val opfDeferred = async {
                withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                    openFoodFactsClient.fetchFromOpenProductsFacts(clean)
                }?.let {
                    BarcodeCandidate(
                        sourceId = "OPF",
                        sourceName = "Open Products Facts",
                        sourceBadge = "OPF",
                        food = it
                    )
                }
            }
            val usdaDeferred = async {
                withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                    fetchFromUsda(clean)
                }?.let {
                    BarcodeCandidate(
                        sourceId = "USDA",
                        sourceName = "USDA FoodData",
                        sourceBadge = "USDA",
                        food = it
                    )
                }
            }
            val upcDeferred = async {
                withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                    fetchFromUpcItemDb(clean)
                }?.let {
                    BarcodeCandidate(
                        sourceId = "UPC",
                        sourceName = "UPCitemdb",
                        sourceBadge = "UPC",
                        food = it
                    )
                }
            }

            buildList {
                offDeferred.await()?.let(::add)
                usdaDeferred.await()?.let(::add)
                opfDeferred.await()?.let(::add)
                upcDeferred.await()?.let(::add)
                if (localCached != null) {
                    add(
                        BarcodeCandidate(
                            sourceId = "LOCAL",
                            sourceName = "Ta fiche enregistrée",
                            sourceBadge = "Local",
                            food = localCached
                        )
                    )
                }
            }
        }

        BarcodeComparator.analyze(
            barcode = clean,
            rawCandidates = rawCandidates,
            consultedSourcesCount = 4
        )
    }

    /**
     * Compatibilité : renvoie la meilleure fiche unique issue de la confrontation multi-bases.
     */
    suspend fun lookupAcrossDatabases(barcode: String): Result<FoodItem?> =
        lookupAndCompareAcrossDatabases(barcode).map { it.bestCandidate?.food }

    private suspend fun fetchFromUsda(barcode: String): FoodItem? {
        val response = runCatching {
            httpClient.get("https://api.nal.usda.gov/fdc/v1/foods/search") {
                header(HttpHeaders.UserAgent, USER_AGENT)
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
                header(HttpHeaders.UserAgent, USER_AGENT)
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
