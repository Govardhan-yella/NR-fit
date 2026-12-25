package com.yourbrand.fitness.ui.calories

import java.util.Locale

import androidx.navigation.fragment.findNavController
import com.yourbrand.fitness.FitnessApplication

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.InputType
import android.util.Log
import android.util.Size
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.common.util.concurrent.ListenableFuture
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.api.OpenFoodFactsApi
import com.yourbrand.fitness.data.api.UsdaFoodDataApi
import com.yourbrand.fitness.data.api.UsdaFood
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.data.model.ScannedFood
import com.yourbrand.fitness.data.model.ScannedFoodResult
import com.yourbrand.fitness.databinding.FragmentScanFoodBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ScanFoodFragment : Fragment() {

    private var _binding: FragmentScanFoodBinding? = null
    private val binding get() = _binding!!

    private val viewModel: FoodEntryViewModel by viewModels {
        ViewModelFactory { FoodEntryViewModel(FitnessApplication.repository(requireContext())) }
    }

    private var cameraProvider: ProcessCameraProvider? = null
    private var boundCamera: Camera? = null
    private var barcodeScanner: BarcodeScanner? = null
    private var isScanning = false
    private var isFlashOn = false
    private var lastScannedBarcode: String? = null
    private var currentResult: ScannedFoodResult? = null
    private var selectedMultiplier: Float = 1f
    private var selectedMealType: String = FoodLog.MEAL_SNACK

    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private lateinit var apiService: OpenFoodFactsApi
    private lateinit var usdaApiService: UsdaFoodDataApi
    private var vibrator: Vibrator? = null

    private val requestCameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCamera()
            } else {
                Toast.makeText(requireContext(), "Camera permission is required to scan barcodes", Toast.LENGTH_LONG).show()
                findNavController().popBackStack()
            }
        }

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { processGalleryImage(it) }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScanFoodBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vibrator = requireContext().getSystemService(Vibrator::class.java)

        setupApi()
        setupClickListeners()
        setupResultControls()
        setupBarcodeScanner()
        startScanningAnimation()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun setupApi() {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(OpenFoodFactsApi.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        apiService = retrofit.create(OpenFoodFactsApi::class.java)

        // Initialize USDA FoodData Central API
        val usdaRetrofit = Retrofit.Builder()
            .baseUrl(UsdaFoodDataApi.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        usdaApiService = usdaRetrofit.create(UsdaFoodDataApi::class.java)
    }

    private fun setupClickListeners() {
        binding.toolbarScan.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
        binding.btnFlashToggle.setOnClickListener { toggleFlash() }
        binding.btnGallery.setOnClickListener { pickImageLauncher.launch("image/*") }
        binding.btnManualBarcode.setOnClickListener { showManualBarcodeDialog() }
        binding.btnSearchFood.setOnClickListener { showSearchFoodDialog() }
        binding.btnRescan.setOnClickListener { resumeScanning() }
        binding.btnAddScanned.setOnClickListener { addScannedFood() }
    }

    private fun setupResultControls() {
        binding.chipGroupServing.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedMultiplier = when (checkedIds.firstOrNull()) {
                R.id.chipServHalf -> 0.5f
                R.id.chipServOneHalf -> 1.5f
                R.id.chipServTwo -> 2f
                else -> 1f
            }
            refreshDisplayedMacros()
        }

        binding.chipGroupMeal.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedMealType = when (checkedIds.firstOrNull()) {
                R.id.chipMealBreakfast -> FoodLog.MEAL_BREAKFAST
                R.id.chipMealLunch -> FoodLog.MEAL_LUNCH
                R.id.chipMealDinner -> FoodLog.MEAL_DINNER
                else -> FoodLog.MEAL_SNACK
            }
        }
    }

    private fun setupBarcodeScanner() {
        barcodeScanner = BarcodeScanning.getClient()
    }

    private fun startScanningAnimation() {
        binding.scanFrame.post {
            if (!isAdded || _binding == null) return@post
            val range = (binding.scanFrame.height - binding.scanningLine.height - 16).coerceAtLeast(40)
            binding.scanningLine.translationY = 0f
            binding.scanningLine.animate()
                .translationY(range.toFloat())
                .setDuration(1700L)
                .setInterpolator(LinearInterpolator())
                .withEndAction {
                    if (isAdded && isScanning) startScanningAnimation()
                }
                .start()
        }
    }

    private fun stopScanningAnimation() {
        _binding?.scanningLine?.animate()?.cancel()
    }

    private fun allPermissionsGranted(): Boolean {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun startCamera() {
        val cameraProviderFuture: ListenableFuture<ProcessCameraProvider> =
            ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            if (!isAdded || _binding == null) return@addListener
            try {
                cameraProvider = cameraProviderFuture.get()
                bindCameraUseCases()
                isScanning = true
                startScanningAnimation()
            } catch (e: Exception) {
                Log.e("ScanFoodFragment", "Camera setup failed", e)
                Toast.makeText(requireContext(), "Failed to start camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun bindCameraUseCases() {
        val provider = this.cameraProvider ?: return

        val preview = Preview.Builder()
            .build()
            .also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }

        val imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(Size(1280, 720))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also {
                it.setAnalyzer(analysisExecutor) { imageProxy ->
                    if (!isScanning) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    analyzeImage(imageProxy)
                }
            }

        try {
            provider.unbindAll()
            boundCamera = provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis)
        } catch (e: Exception) {
            Log.e("ScanFoodFragment", "Camera bind failed", e)
        }
    }

    @OptIn(ExperimentalGetImage::class)
    private fun analyzeImage(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val scanner = barcodeScanner ?: run {
            imageProxy.close()
            return
        }

        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                imageProxy.close()
                if (barcodes.isNotEmpty() && isAdded && isScanning) {
                    val rawValue = barcodes.first().rawValue
                    if (rawValue != null && rawValue != lastScannedBarcode) {
                        lastScannedBarcode = rawValue
                        isScanning = false
                        fetchProductInfo(rawValue)
                    }
                }
            }
            .addOnFailureListener { e ->
                imageProxy.close()
                Log.e("ScanFoodFragment", "Barcode scanning failed", e)
            }
    }

    private fun processGalleryImage(uri: Uri) {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val bitmap = loadBitmapFromUri(uri)
                val image = InputImage.fromBitmap(bitmap, 0)
                val scanner = barcodeScanner ?: return@launch
                val barcodes = scanner.process(image).await()
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    val rawValue = barcodes.firstOrNull()?.rawValue
                    if (rawValue != null && isAdded) {
                        lastScannedBarcode = rawValue
                        isScanning = false
                        fetchProductInfo(rawValue)
                    } else {
                        Toast.makeText(requireContext(), "No barcode found in image", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), "Error processing image: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap {
        val inputStream = requireContext().contentResolver.openInputStream(uri)
        return BitmapFactory.decodeStream(inputStream).also {
            inputStream?.close()
        }
    }

    private fun fetchProductInfo(barcode: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvScanStatusPill.text = getString(R.string.kt_looking_up_barcode, barcode)
        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    apiService.getProductByBarcode(barcode)
                }
                binding.progressBar.visibility = View.GONE
                val product = response.body()?.product
                if (response.isSuccessful && product != null) {
                    showScanResult(convertToScannedFoodResult(product, barcode))
                } else {
                    showNotFoundFallback(barcode)
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Log.e("ScanFoodFragment", "API call failed", e)
                showNotFoundFallback(barcode)
            }
        }
    }

    private fun showNotFoundFallback(barcode: String) {
        binding.tvScanStatusPill.text = getString(R.string.kt_not_found_try)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Product Not Found")
            .setMessage("Barcode $barcode wasn't found in OpenFoodFacts. Search by product name or log it manually?")
            .setPositiveButton("Search Name") { _, _ -> showSearchFoodDialog() }
            .setNeutralButton("Add Manually") { _, _ ->
                findNavController().navigate(R.id.action_open_add_food_manual)
            }
            .setNegativeButton("Scan Again") { _, _ -> resumeScanning() }
            .show()
    }

    private fun convertToScannedFoodResult(product: ScannedFood.Product, barcode: String): ScannedFoodResult {
        val nutriments = product.nutriments
        val calories = (nutriments?.energyKcal100g ?: nutriments?.energy100g?.div(4.184) ?: 0.0).toFloat()
        val protein = (nutriments?.proteins100g ?: 0.0).toFloat()
        val carbs = (nutriments?.carbohydrates100g ?: 0.0).toFloat()
        val fat = (nutriments?.fat100g ?: 0.0).toFloat()
        val fiber = (nutriments?.fiber100g ?: 0.0).toFloat()
        val sugar = (nutriments?.sugars100g ?: 0.0).toFloat()
        val sodium = (nutriments?.sodium100g ?: nutriments?.salt100g?.times(400) ?: 0.0).toFloat()

        val servingSize = product.servingQuantity?.toFloat() ?: 100f
        val servingUnit = product.servingUnit ?: "g"
        val name = product.productName?.takeIf { it.isNotBlank() }
            ?: product.brands?.takeIf { it.isNotBlank() }
            ?: "Unknown Product"

        return ScannedFoodResult(
            name = name,
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat,
            fiber = fiber,
            sugar = sugar,
            sodium = sodium,
            servingSize = servingSize,
            servingUnit = servingUnit,
            barcode = barcode,
            imageUrl = product.imageUrl
        )
    }

    private fun convertUsdaFoodToResult(food: UsdaFood): ScannedFoodResult {
        val nutrients = food.foodNutrients?.associateBy { it.nutrientId } ?: emptyMap()
        val calories = nutrients[1008]?.value?.toFloat() ?: 0f
        val protein = nutrients[1003]?.value?.toFloat() ?: 0f
        val carbs = nutrients[1005]?.value?.toFloat() ?: 0f
        val fat = nutrients[1004]?.value?.toFloat() ?: 0f
        val fiber = nutrients[1079]?.value?.toFloat() ?: 0f
        val sugar = nutrients[1087]?.value?.toFloat() ?: 0f
        val sodium = nutrients[1093]?.value?.toFloat() ?: 0f

        val servingSize = food.servingSize?.toFloat() ?: 100f
        val servingUnit = food.servingSizeUnit ?: "g"

        return ScannedFoodResult(
            name = food.description,
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat,
            fiber = fiber,
            sugar = sugar,
            sodium = sodium,
            servingSize = servingSize,
            servingUnit = servingUnit,
            barcode = "usda_${food.fdcId}",
            imageUrl = null
        )
    }

    private fun showScanResult(result: ScannedFoodResult) {
        currentResult = result
        selectedMultiplier = 1f
        binding.chipGroupServing.check(R.id.chipServOne)

        binding.tvResultName.text = result.name
        binding.tvResultServingInfo.text = getString(R.string.kt_base_serving, result.servingSize.toInt(), result.servingUnit)
        refreshDisplayedMacros()

        if (!result.imageUrl.isNullOrBlank()) {
            Glide.with(this)
                .load(result.imageUrl)
                .placeholder(R.drawable.ic_nutrition_24)
                .into(binding.ivProductThumb)
        } else {
            binding.ivProductThumb.setImageResource(R.drawable.ic_nutrition_24)
        }

        binding.cardScanResult.visibility = View.VISIBLE
        binding.scanFrame.visibility = View.GONE
        binding.scanningLine.visibility = View.GONE
        binding.tvScanInstruction.visibility = View.GONE
        binding.scanControlsPill.visibility = View.GONE
        binding.tvScanStatusPill.text = getString(R.string.kt_product_ready)

        vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun refreshDisplayedMacros() {
        val r = currentResult ?: return
        val m = selectedMultiplier
        binding.tvResultCaloriesBadge.text = resources.getQuantityString(R.plurals.kt_kcal, (r.calories * m).toInt(), (r.calories * m).toInt())
        binding.tvResultMacros.text = String.format(Locale.ROOT, 
            "P: %.0fg  •  C: %.0fg  •  F: %.0fg",
            r.protein * m, r.carbs * m, r.fat * m
        )
    }

    private fun addScannedFood() {
        val result = currentResult ?: return
        lifecycleScope.launch {
            try {
                val nutritionItem = NutritionItem(
                    id = UUID.randomUUID().toString(),
                    name = result.name,
                    servingSize = result.servingSize,
                    servingUnit = result.servingUnit,
                    calories = result.calories,
                    protein = result.protein,
                    carbs = result.carbs,
                    fat = result.fat,
                    fiber = result.fiber,
                    sugar = result.sugar,
                    sodium = result.sodium
                )

                val existingItem = viewModel.searchNutritionItems(result.name).firstOrNull {
                    it.name.equals(result.name, ignoreCase = true)
                }

                val itemToUse = existingItem ?: nutritionItem
                val foodLog = FoodLog(
                    nutritionItemId = itemToUse.id,
                    mealType = selectedMealType,
                    quantity = selectedMultiplier,
                    loggedAt = System.currentTimeMillis()
                )
                val added = viewModel.logFood(
                    item = itemToUse,
                    foodLog = foodLog,
                    quantity = selectedMultiplier,
                    newCatalogItem = if (existingItem == null) nutritionItem else null
                )

                showUndo("${result.name} added to $selectedMealType") { added.undo() }
                findNavController().popBackStack()
            } catch (e: Exception) {
                Log.e("ScanFoodFragment", "Failed to add food", e)
                Toast.makeText(requireContext(), "Error adding food: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun toggleFlash() {
        val camera = boundCamera ?: return
        if (!camera.cameraInfo.hasFlashUnit()) {
            Toast.makeText(requireContext(), "Flash not available on this device", Toast.LENGTH_SHORT).show()
            return
        }
        isFlashOn = !isFlashOn
        binding.btnFlashToggle.text = getString(R.string.ui_flash)
        binding.btnFlashToggle.icon = ContextCompat.getDrawable(
            requireContext(),
            if (isFlashOn) R.drawable.ic_flash_on_24 else R.drawable.ic_flash_off_24
        )
        binding.btnFlashToggle.alpha = if (isFlashOn) 1f else 0.9f
        cameraExecutor.execute {
            camera.cameraControl.enableTorch(isFlashOn)
        }
    }

    private fun resumeScanning() {
        lastScannedBarcode = null
        currentResult = null
        isScanning = true
        binding.cardScanResult.visibility = View.GONE
        binding.scanFrame.visibility = View.VISIBLE
        binding.scanningLine.visibility = View.VISIBLE
        binding.tvScanInstruction.visibility = View.VISIBLE
        binding.scanControlsPill.visibility = View.VISIBLE
        binding.tvScanStatusPill.text = getString(R.string.ui_align_barcode_inside_frame)
        startScanningAnimation()
    }

    private fun showManualBarcodeDialog() {
        isScanning = false
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "e.g., 012345678905"
        }
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
            addView(input)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Enter Barcode Manually")
            .setMessage("Type the 8–14 digit barcode (EAN/UPC)")
            .setView(container)
            .setPositiveButton("Lookup") { _, _ ->
                val barcode = input.text.toString().trim()
                if (barcode.isNotEmpty()) fetchProductInfo(barcode) else resumeScanning()
            }
            .setNegativeButton("Cancel") { _, _ -> resumeScanning() }
            .show()
    }

    private fun showSearchFoodDialog() {
        isScanning = false
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            hint = "e.g., Greek yogurt, Oats, Whey, Chicken breast"
        }
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
            addView(input)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Search Food Database")
            .setMessage("Searches Open Food Facts (packaged) + USDA (raw/whole foods)")
            .setView(container)
            .setPositiveButton("Search") { _, _ ->
                val query = input.text.toString().trim()
                if (query.isNotEmpty()) searchProductsByName(query) else resumeScanning()
            }
            .setNegativeButton("Cancel") { _, _ -> resumeScanning() }
            .show()
    }

    private fun searchProductsByName(query: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvScanStatusPill.text = getString(R.string.kt_searching_query, query)
        lifecycleScope.launch {
            try {
                // Search Open Food Facts (packaged/branded foods)
                val offResponse = withContext(Dispatchers.IO) {
                    apiService.searchProducts(query)
                }

                // Search USDA FoodData Central (raw/whole foods)
                val usdaResponse = withContext(Dispatchers.IO) {
                    usdaApiService.searchFoods(
                        apiKey = UsdaFoodDataApi.DEMO_API_KEY,
                        query = query,
                        pageSize = 12
                    )
                }

                binding.progressBar.visibility = View.GONE

                val offProducts = offResponse.body()?.products
                    ?.filter { !it.productName.isNullOrBlank() }
                    .orEmpty()

                val usdaFoods = usdaResponse.body()?.foods?.orEmpty()

                val combinedResults = mutableListOf<SearchResultItem>()

                // Add Open Food Facts results
                offProducts.forEach { p ->
                    val kcal = p.nutriments?.energyKcal100g?.toInt() ?: 0
                    combinedResults.add(SearchResultItem(
                        name = p.productName ?: "Unknown",
                        detail = "${p.brands?.takeIf { it.isNotBlank() } ?: "No brand"} • ${kcal} kcal/100g",
                        source = "OFF",
                        caloriesPer100g = kcal.toFloat(),
                        proteinPer100g = (p.nutriments?.proteins100g ?: 0.0).toFloat(),
                        carbsPer100g = (p.nutriments?.carbohydrates100g ?: 0.0).toFloat(),
                        fatPer100g = (p.nutriments?.fat100g ?: 0.0).toFloat(),
                        fiberPer100g = (p.nutriments?.fiber100g ?: 0.0).toFloat(),
                        sugarPer100g = (p.nutriments?.sugars100g ?: 0.0).toFloat(),
                        sodiumPer100g = (p.nutriments?.sodium100g ?: p.nutriments?.salt100g?.times(400) ?: 0.0).toFloat(),
                        servingSize = p.servingQuantity?.toFloat() ?: 100f,
                        servingUnit = p.servingUnit ?: "g",
                        imageUrl = p.imageUrl,
                        originalProduct = p
                    ))
                }

                // Add USDA results
                usdaFoods?.forEach { f ->
                    val nutrients = f.foodNutrients?.associateBy { it.nutrientId } ?: emptyMap()
                    val calories = nutrients[1008]?.value?.toFloat() ?: 0f // Energy (kcal)
                    val protein = nutrients[1003]?.value?.toFloat() ?: 0f // Protein
                    val carbs = nutrients[1005]?.value?.toFloat() ?: 0f // Carbohydrates
                    val fat = nutrients[1004]?.value?.toFloat() ?: 0f // Total Fat
                    val fiber = nutrients[1079]?.value?.toFloat() ?: 0f // Fiber
                    val sugar = nutrients[1087]?.value?.toFloat() ?: 0f // Sugars
                    val sodium = nutrients[1093]?.value?.toFloat() ?: 0f // Sodium

                    combinedResults.add(SearchResultItem(
                        name = f.description,
                        detail = "${f.foodCategory?.takeIf { it.isNotBlank() } ?: "USDA"} • ${calories.toInt()} kcal/100g",
                        source = "USDA",
                        caloriesPer100g = calories,
                        proteinPer100g = protein,
                        carbsPer100g = carbs,
                        fatPer100g = fat,
                        fiberPer100g = fiber,
                        sugarPer100g = sugar,
                        sodiumPer100g = sodium,
                        servingSize = f.servingSize?.toFloat() ?: 100f,
                        servingUnit = f.servingSizeUnit ?: "g",
                        imageUrl = null,
                        originalProduct = f
                    ))
                }

                if (combinedResults.isEmpty()) {
                    Toast.makeText(requireContext(), "No matching foods found", Toast.LENGTH_SHORT).show()
                    resumeScanning()
                    return@launch
                }

                val labels = combinedResults.map { "${it.name}  (${it.detail})" }.toTypedArray()

                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Select Product")
                    .setItems(labels) { _, which ->
                        val item = combinedResults[which]
                        when (item.source) {
                            "OFF" -> showScanResult(convertToScannedFoodResult(item.originalProduct as ScannedFood.Product, "search_$which"))
                            "USDA" -> showScanResult(convertUsdaFoodToResult(item.originalProduct as UsdaFood))
                        }
                    }
                    .setNegativeButton("Cancel") { _, _ -> resumeScanning() }
                    .show()
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(requireContext(), "Search failed: ${e.message}", Toast.LENGTH_SHORT).show()
                resumeScanning()
            }
        }
    }

    // Data class to hold combined search results
    private data class SearchResultItem(
        val name: String,
        val detail: String,
        val source: String,
        val caloriesPer100g: Float,
        val proteinPer100g: Float,
        val carbsPer100g: Float,
        val fatPer100g: Float,
        val fiberPer100g: Float,
        val sugarPer100g: Float,
        val sodiumPer100g: Float,
        val servingSize: Float,
        val servingUnit: String,
        val imageUrl: String?,
        val originalProduct: Any
    )

    override fun onPause() {
        super.onPause()
        isScanning = false
        stopScanningAnimation()
    }

    override fun onResume() {
        super.onResume()
        if (cameraProvider != null && binding.cardScanResult.visibility != View.VISIBLE) {
            isScanning = true
            startScanningAnimation()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopScanningAnimation()
        cameraExecutor.shutdown()
        analysisExecutor.shutdown()
        barcodeScanner?.close()
        _binding = null
    }

    companion object {
        const val CAMERA_PERMISSION_REQUEST_CODE = 1001
    }
}
