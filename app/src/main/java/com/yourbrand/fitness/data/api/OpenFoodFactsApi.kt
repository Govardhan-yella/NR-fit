package com.yourbrand.fitness.data.api

import com.google.gson.annotations.SerializedName
import com.yourbrand.fitness.data.model.ScannedFood
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class OpenFoodFactsSearchResponse(
    @SerializedName("products")
    val products: List<ScannedFood.Product>?
)

interface OpenFoodFactsApi {
    @GET("api/v0/product/{barcode}.json")
    suspend fun getProductByBarcode(@Path("barcode") barcode: String): Response<ScannedFood>

    @GET("cgi/search.pl?search_simple=1&action=process&json=1&page_size=12")
    suspend fun searchProducts(@Query("search_terms") query: String): Response<OpenFoodFactsSearchResponse>

    companion object {
        const val BASE_URL = "https://world.openfoodfacts.org/"
    }
}
