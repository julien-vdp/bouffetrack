package app.bouffetrack.data.remote

import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.util.PackagingQuantityParser
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class OffProductResponse(
    val status: Int = 0,
    val product: OffProductDto? = null
)

@Serializable
private data class OffSearchResponse(
    val products: List<OffProductDto> = emptyList()
)

@Serializable
private data class OffProductDto(
    val code: String? = null,
    @SerialName("product_name_fr") val productNameFr: String? = null,
    @SerialName("product_name") val productName: String? = null,
    val brands: String? = null,
    val quantity: String? = null,
    @SerialName("product_quantity") val productQuantity: JsonPrimitive? = null,
    @SerialName("serving_size") val servingSize: String? = null,
    @SerialName("serving_quantity") val servingQuantity: JsonPrimitive? = null,
    @SerialName("nutriscore_grade") val nutriScoreGrade: String? = null,
    @SerialName("nova_group") val novaGroup: Int? = null,
    @SerialName("image_front_small_url") val imageFrontSmallUrl: String? = null,
    val nutriments: OffNutrimentsDto? = null
)

@Serializable
private data class OffNutrimentsDto(
    @SerialName("energy-kcal_100g") val energyKcal100g: Double? = null,
    @SerialName("proteins_100g") val proteins100g: Double? = null,
    @SerialName("carbohydrates_100g") val carbohydrates100g: Double? = null,
    @SerialName("sugars_100g") val sugars100g: Double? = null,
    @SerialName("fat_100g") val fat100g: Double? = null,
    @SerialName("saturated-fat_100g") val saturatedFat100g: Double? = null,
    @SerialName("fiber_100g") val fiber100g: Double? = null,
    @SerialName("salt_100g") val salt100g: Double? = null
)

@Singleton
class OpenFoodFactsClient @Inject constructor(
    private val httpClient: HttpClient
) {
    companion object {
        private const val USER_AGENT = "BouffetrackAndroid/1.1.0 (https://github.com/julien-vdp/bouffetrack)"
        private const val FIELDS =
            "code,product_name,product_name_fr,brands,quantity,product_quantity,serving_size,serving_quantity,nutriscore_grade,nova_group,image_front_small_url,nutriments"
        private const val HOST_OPEN_FOOD_FACTS = "https://world.openfoodfacts.org"
        private const val HOST_OPEN_PRODUCTS_FACTS = "https://world.openproductsfacts.org"
    }

    suspend fun fetchFromOpenFoodFacts(barcode: String): FoodItem? {
        for (code in buildBarcodeCandidates(barcode)) {
            val item = fetchFromHost(HOST_OPEN_FOOD_FACTS, code)
            if (item != null) return item
        }
        return null
    }

    suspend fun fetchFromOpenProductsFacts(barcode: String): FoodItem? {
        for (code in buildBarcodeCandidates(barcode)) {
            val item = fetchFromHost(HOST_OPEN_PRODUCTS_FACTS, code)
            if (item != null) return item
        }
        return null
    }

    suspend fun fetchByBarcode(barcode: String): Result<FoodItem?> = runCatching {
        fetchFromOpenFoodFacts(barcode) ?: fetchFromOpenProductsFacts(barcode)
    }

    private suspend fun fetchFromHost(host: String, cleanCode: String): FoodItem? {
        val response = runCatching {
            httpClient.get("$host/api/v2/product/$cleanCode.json") {
                header(HttpHeaders.UserAgent, USER_AGENT)
                parameter("fields", FIELDS)
            }
        }.getOrNull() ?: return null
        if (!response.status.isSuccess()) return null
        val payload = runCatching { response.body<OffProductResponse>() }.getOrNull() ?: return null
        if (payload.status != 1 || payload.product == null) return null
        return payload.product.toDomain(cleanCode)
    }

    suspend fun searchProducts(query: String, limit: Int = 20): Result<List<FoodItem>> = runCatching {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return@runCatching emptyList()
        val response = httpClient.get("https://fr.openfoodfacts.org/cgi/search.pl") {
            header(HttpHeaders.UserAgent, USER_AGENT)
            parameter("search_terms", cleanQuery)
            parameter("search_simple", 1)
            parameter("action", "process")
            parameter("json", 1)
            parameter("page_size", limit)
            parameter("fields", FIELDS)
        }
        if (!response.status.isSuccess()) return@runCatching emptyList()
        val payload = response.body<OffSearchResponse>()
        payload.products.mapNotNull { it.toDomain(it.code) }
    }

    private fun buildBarcodeCandidates(raw: String): List<String> {
        val clean = raw.trim().filter { it.isDigit() }
        if (clean.isEmpty()) return emptyList()
        return buildList {
            add(clean)
            if (clean.length == 12) add("0$clean")
            if (clean.length == 13 && clean.startsWith("0")) add(clean.removePrefix("0"))
        }.distinct()
    }

    private fun OffProductDto.toDomain(fallbackCode: String?): FoodItem? {
        val resolvedName = (productNameFr?.takeIf { it.isNotBlank() }
            ?: productName?.takeIf { it.isNotBlank() }) ?: return null
        val n = nutriments
        val numericPkg = productQuantity?.content?.replace(",", ".")?.toDoubleOrNull()
        val numericServing = servingQuantity?.content?.replace(",", ".")?.toDoubleOrNull()
            ?: PackagingQuantityParser.parseToGrams(servingSize)
        val packageGrams = PackagingQuantityParser.resolvePackageGrams(
            numericProductQuantity = numericPkg,
            quantityString = quantity,
            servingQuantity = numericServing
        )

        return FoodItem(
            name = resolvedName.trim(),
            brand = brands?.trim().orEmpty(),
            barcode = code ?: fallbackCode,
            caloriesPer100g = n?.energyKcal100g ?: 0.0,
            proteinPer100g = n?.proteins100g ?: 0.0,
            carbsPer100g = n?.carbohydrates100g ?: 0.0,
            sugarsPer100g = n?.sugars100g ?: 0.0,
            fatPer100g = n?.fat100g ?: 0.0,
            saturatedFatPer100g = n?.saturatedFat100g ?: 0.0,
            fiberPer100g = n?.fiber100g ?: 0.0,
            saltPer100g = n?.salt100g ?: 0.0,
            nutriScore = NutriScore.fromRaw(nutriScoreGrade),
            novaGroup = NovaGroup.fromNumber(novaGroup),
            source = FoodSource.OPEN_FOOD_FACTS,
            imageUrl = imageFrontSmallUrl,
            packageQuantityGrams = packageGrams,
            servingQuantityGrams = numericServing,
            packageLabel = PackagingQuantityParser.formatPackageLabel(packageGrams, quantity)
        )
    }
}
