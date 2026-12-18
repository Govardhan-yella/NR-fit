package com.yourbrand.fitness.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class UsdaFoodSearchResponse(
    @SerializedName("foods")
    val foods: List<UsdaFood>?,

    @SerializedName("totalHits")
    val totalHits: Int,

    @SerializedName("currentPage")
    val currentPage: Int,

    @SerializedName("totalPages")
    val totalPages: Int
)

data class UsdaFood(
    @SerializedName("fdcId")
    val fdcId: Int,

    @SerializedName("description")
    val description: String,

    @SerializedName("dataType")
    val dataType: String,

    @SerializedName("foodCategory")
    val foodCategory: String?,

    @SerializedName("publishedDate")
    val publishedDate: String?,

    @SerializedName("foodNutrients")
    val foodNutrients: List<UsdaFoodNutrient>?,

    @SerializedName("servingSize")
    val servingSize: Double?,

    @SerializedName("servingSizeUnit")
    val servingSizeUnit: String?
)

data class UsdaFoodNutrient(
    @SerializedName("nutrientId")
    val nutrientId: Int,

    @SerializedName("nutrientName")
    val nutrientName: String,

    @SerializedName("nutrientNumber")
    val nutrientNumber: String?,

    @SerializedName("unitName")
    val unitName: String,

    @SerializedName("value")
    val value: Double,

    @SerializedName("rank")
    val rank: Int?,

    @SerializedName("foodNutrientDerivation")
    val foodNutrientDerivation: UsdaFoodNutrientDerivation?
)

data class UsdaFoodNutrientDerivation(
    @SerializedName("code")
    val code: String,

    @SerializedName("description")
    val description: String,

    @SerializedName("foodNutrientSourceId")
    val foodNutrientSourceId: Int
)

interface UsdaFoodDataApi {
    @GET("foods/search")
    suspend fun searchFoods(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("pageSize") pageSize: Int = 12,
        @Query("pageNumber") pageNumber: Int = 1,
        @Query("dataType") dataType: String = "Foundation,SR Legacy,Survey (FNDDS)",
        @Query("sortBy") sortBy: String = "dataType.keyword",
        @Query("sortOrder") sortOrder: String = "asc"
    ): Response<UsdaFoodSearchResponse>

    @GET("food/{fdcId}")
    suspend fun getFoodDetails(
        @Query("api_key") apiKey: String,
        @Query("nutrients") nutrients: List<Int> = listOf(1008, 1003, 1005, 1004, 1079, 1087, 1093),
        @Path("fdcId") fdcId: Int
    ): Response<UsdaFood>

    companion object {
        const val BASE_URL = "https://api.nal.usda.gov/fdc/v1/"
        // Use DEMO_KEY for testing - users should provide their own API key
        const val DEMO_API_KEY = "DEMO_KEY"
    }
}