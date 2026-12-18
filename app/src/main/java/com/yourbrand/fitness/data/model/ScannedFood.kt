package com.yourbrand.fitness.data.model

import com.google.gson.annotations.SerializedName

data class ScannedFood(
    @SerializedName("code")
    val barcode: String,

    @SerializedName("product")
    val product: Product?
) {
    data class Product(
        @SerializedName("product_name")
        val productName: String?,

        @SerializedName("brands")
        val brands: String?,

        @SerializedName("quantity")
        val quantity: String?,

        @SerializedName("serving_size")
        val servingSize: String?,

        @SerializedName("serving_quantity")
        val servingQuantity: Double?,

        @SerializedName("serving_unit")
        val servingUnit: String?,

        @SerializedName("nutriments")
        val nutriments: Nutriments?,

        @SerializedName("image_url")
        val imageUrl: String?,

        @SerializedName("ingredients_text")
        val ingredientsText: String?
    )

    data class Nutriments(
        @SerializedName("energy_100g")
        val energy100g: Double?,

        @SerializedName("energy-kcal_100g")
        val energyKcal100g: Double?,

        @SerializedName("proteins_100g")
        val proteins100g: Double?,

        @SerializedName("carbohydrates_100g")
        val carbohydrates100g: Double?,

        @SerializedName("fat_100g")
        val fat100g: Double?,

        @SerializedName("fiber_100g")
        val fiber100g: Double?,

        @SerializedName("sugars_100g")
        val sugars100g: Double?,

        @SerializedName("sodium_100g")
        val sodium100g: Double?,

        @SerializedName("salt_100g")
        val salt100g: Double?
    )
}

data class ScannedFoodResult(
    val name: String,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float = 0f,
    val sugar: Float = 0f,
    val sodium: Float = 0f,
    val servingSize: Float = 100f,
    val servingUnit: String = "g",
    val barcode: String,
    val imageUrl: String? = null
)