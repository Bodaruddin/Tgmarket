package com.example.data.remote

import com.example.data.local.ProductEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SupabaseRestClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun Request.Builder.supabaseHeaders(apiKey: String): Request.Builder =
        header("apikey", apiKey.trim())
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")

    suspend fun testConnection(baseUrl: String, apiKey: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/rest/v1/products?select=id&limit=100")
                .supabaseHeaders(apiKey)
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Supabase HTTP ${resp.code}: ${raw.take(140)}")
                }
                JSONArray(raw).length()
            }
        }
    }

    suspend fun pushProduct(baseUrl: String, apiKey: String, product: ProductEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val benefitsArray = JSONArray().apply {
                    product.benefitsList.forEach { put(it) }
                }
                val body = JSONObject().apply {
                    put("id", product.id)
                    put("slug", product.slug)
                    put("title", product.title)
                    put("title_hi", product.titleHi.ifBlank { JSONObject.NULL })
                    put("category", product.category)
                    put("price_inr", product.priceInr)
                    put("description", product.description)
                    put("description_hi", product.descriptionHi.ifBlank { JSONObject.NULL })
                    put("benefits", benefitsArray)
                    put("image_url", product.imageUrl.ifBlank { JSONObject.NULL })
                    put("purchase_url", product.purchaseUrl)
                    put("offer_tag", product.offerTag.ifBlank { JSONObject.NULL })
                    put("is_active", product.isActive)
                    put("is_featured", product.isFeatured)
                }
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/rest/v1/products")
                    .supabaseHeaders(apiKey)
                    .header("Prefer", "resolution=merge-duplicates")
                    .post(body.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        throw IllegalStateException("Supabase sync HTTP ${resp.code}: ${raw.take(140)}")
                    }
                }
            }
        }

    suspend fun pullActiveProducts(baseUrl: String, apiKey: String): Result<List<ProductEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/rest/v1/products?select=*&order=updated_at.desc")
                    .supabaseHeaders(apiKey)
                    .get()
                    .build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Supabase pull HTTP ${resp.code}: ${raw.take(140)}")
                    }
                    val arr = JSONArray(raw)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val benefitsArr = obj.optJSONArray("benefits") ?: JSONArray()
                            val benefits = (0 until benefitsArr.length()).map { benefitsArr.optString(it) }
                            add(
                                ProductEntity(
                                    id = obj.getString("id"),
                                    slug = obj.optString("slug", obj.getString("id")),
                                    title = obj.getString("title"),
                                    titleHi = obj.optString("title_hi", "").takeUnless { it == "null" }.orEmpty(),
                                    category = obj.optString("category", "Digital Product"),
                                    priceInr = obj.optDouble("price_inr", 0.0),
                                    description = obj.optString("description", ""),
                                    descriptionHi = obj.optString("description_hi", "").takeUnless { it == "null" }.orEmpty(),
                                    benefitsCsv = benefits.joinToString("|"),
                                    imageUrl = obj.optString("image_url", "").takeUnless { it == "null" }.orEmpty(),
                                    purchaseUrl = obj.optString("purchase_url", "https://t.me"),
                                    offerTag = obj.optString("offer_tag", "").takeUnless { it == "null" }.orEmpty(),
                                    isActive = obj.optBoolean("is_active", true),
                                    isFeatured = obj.optBoolean("is_featured", false),
                                )
                            )
                        }
                    }
                }
            }
        }
}
