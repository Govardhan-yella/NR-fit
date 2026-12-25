package com.yourbrand.fitness.ui.calories

import com.yourbrand.fitness.FitnessApplication

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.databinding.FragmentAiMealSnapBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AiMealSnapFragment : Fragment() {

    private var _binding: FragmentAiMealSnapBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FoodEntryViewModel by viewModels {
        ViewModelFactory { FoodEntryViewModel(FitnessApplication.repository(requireContext())) }
    }
    private var capturedImageUri: Uri? = null
    private var selectedMealType = FoodLog.MEAL_SNACK

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            capturedImageUri?.let { uri ->
                binding.ivMealPhoto.setImageURI(uri)
                showPhotoPreview(uri)
            }
        } else {
            Toast.makeText(requireContext(), "Failed to capture photo", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            capturedImageUri = it
            binding.ivMealPhoto.setImageURI(it)
            showPhotoPreview(it)
        }
    }

    private val requestCameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            dispatchTakePictureIntent()
        } else {
            Toast.makeText(requireContext(), "Camera permission required", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAiMealSnapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupClickListeners()
        setupMealTypeChips()
        resetToCameraView()
    }

    private fun setupClickListeners() {
        binding.btnCamera.setOnClickListener {
            checkCameraPermission()
        }

        binding.btnGallery.setOnClickListener {
            pickImageLauncher.launch(PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                .build())
        }

        binding.btnAnalyze.setOnClickListener {
            analyzeMealPhoto()
        }

        binding.btnRetake.setOnClickListener {
            resetToCameraView()
        }

        binding.btnLogMeal.setOnClickListener {
            logAnalyzedMeal()
        }

        binding.toolbarMealSnap.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupMealTypeChips() {
        binding.chipGroupMealType.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedMealType = when (checkedIds.firstOrNull()) {
                R.id.chipMealBreakfast -> FoodLog.MEAL_BREAKFAST
                R.id.chipMealLunch -> FoodLog.MEAL_LUNCH
                R.id.chipMealDinner -> FoodLog.MEAL_DINNER
                else -> FoodLog.MEAL_SNACK
            }
        }
    }

    private fun checkCameraPermission() {
        if (requireContext().checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            dispatchTakePictureIntent()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun dispatchTakePictureIntent() {
        val photoFile = createImageFile()
        photoFile?.let {
            val photoUri = androidx.core.content.FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                it
            )
            capturedImageUri = photoUri
            takePictureLauncher.launch(photoUri)
        }
    }

    private fun createImageFile(): java.io.File? {
        val timeStamp = System.currentTimeMillis()
        val storageDir = requireContext().getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)
        return try {
            java.io.File.createTempFile(
                "MEAL_${timeStamp}_",
                ".jpg",
                storageDir
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun showPhotoPreview(uri: Uri) {
        binding.layoutCameraView.visibility = View.GONE
        binding.layoutPhotoPreview.visibility = View.VISIBLE
        binding.layoutAnalysisResult.visibility = View.GONE
        binding.btnAnalyze.isEnabled = true
        binding.btnAnalyze.text = getString(R.string.kt_analyze_meal)
    }

    private fun resetToCameraView() {
        binding.layoutCameraView.visibility = View.VISIBLE
        binding.layoutPhotoPreview.visibility = View.GONE
        binding.layoutAnalysisResult.visibility = View.GONE
        capturedImageUri = null
        binding.ivMealPhoto.setImageResource(0)
    }

    private fun analyzeMealPhoto() {
        capturedImageUri?.let { uri ->
            binding.btnAnalyze.isEnabled = false
            binding.btnAnalyze.text = getString(R.string.kt_analyzing)

            // Show loading state
            binding.layoutAnalysisResult.visibility = View.VISIBLE
            binding.layoutPhotoPreview.visibility = View.GONE
            binding.progressAnalysis.visibility = View.VISIBLE
            binding.tvAnalysisStatus.text = getString(R.string.kt_ai_analyzing)

            // Simulate AI analysis with realistic delay
            lifecycleScope.launch {
                try {
                    // In production, this would call a multimodal AI API (Gemini Vision, GPT-4V, etc.)
                    // For now, simulate realistic results based on common foods
                    TimeUnit.MILLISECONDS.sleep(2500)

                    val result = simulateAiAnalysis()
                    displayAnalysisResult(result)
                } catch (e: Exception) {
                    showAnalysisError()
                }
            }
        }
    }

    private fun simulateAiAnalysis(): AiMealAnalysisResult {
        // Simulate realistic meal analysis results
        // In production, replace with actual AI API call
        val mealTypes = listOf(
            AiMealAnalysisResult(
                "Grilled Chicken Bowl",
                520f, 42f, 45f, 18f, 6f, 4f, 380f,
                "Grilled chicken breast, brown rice, broccoli, avocado, olive oil",
                0.89f
            ),
            AiMealAnalysisResult(
                "Salmon & Quinoa Salad",
                480f, 38f, 35f, 22f, 8f, 3f, 290f,
                "Atlantic salmon, quinoa, mixed greens, cherry tomatoes, cucumber, lemon vinaigrette",
                0.92f
            ),
            AiMealAnalysisResult(
                "Protein Oatmeal Bowl",
                420f, 35f, 52f, 12f, 9f, 12f, 180f,
                "Rolled oats, whey protein, banana, almond butter, chia seeds, almond milk",
                0.87f
            ),
            AiMealAnalysisResult(
                "Turkey & Veggie Wrap",
                380f, 32f, 38f, 14f, 5f, 4f, 520f,
                "Whole wheat wrap, turkey breast, spinach, bell peppers, hummus, mustard",
                0.91f
            ),
            AiMealAnalysisResult(
                "Greek Yogurt Parfait",
                320f, 28f, 35f, 8f, 3f, 22f, 150f,
                "Greek yogurt, granola, mixed berries, honey, walnuts",
                0.85f
            )
        )

        return mealTypes.random()
    }

    private fun displayAnalysisResult(result: AiMealAnalysisResult) {
        binding.progressAnalysis.visibility = View.GONE
        binding.cardAnalysisResult.visibility = View.VISIBLE

        binding.tvDetectedMealName.text = result.mealName
        binding.tvConfidence.text = getString(R.string.kt_confidence, (result.confidence * 100).toInt())

        binding.tvCaloriesResult.text = resources.getQuantityString(R.plurals.kt_kcal, result.calories.toInt(), result.calories.toInt())
        binding.tvProteinResult.text = getString(R.string.kt_grams, result.protein.toInt())
        binding.tvCarbsResult.text = getString(R.string.kt_grams, result.carbs.toInt())
        binding.tvFatResult.text = getString(R.string.kt_grams, result.fat.toInt())

        binding.tvFiberResult.text = getString(R.string.kt_grams, result.fiber.toInt())
        binding.tvSugarResult.text = getString(R.string.kt_grams, result.sugar.toInt())
        binding.tvSodiumResult.text = getString(R.string.kt_milligrams, result.sodium.toInt())

        binding.tvIngredientsDetected.text = result.ingredients

        // Setup serving multiplier chips
        setupServingMultiplierChips(result)
    }

    private fun setupServingMultiplierChips(baseResult: AiMealAnalysisResult) {
        val multipliers = listOf(0.5f, 1.0f, 1.5f, 2.0f)
        val chipGroup = binding.chipGroupServingMultiplier
        chipGroup.removeAllViews()

        multipliers.forEachIndexed { index, multiplier ->
            val chip = com.google.android.material.chip.Chip(requireContext()).apply {
                text = getString(R.string.kt_multiplier, multiplier.toString())
                isCheckable = true
                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        updateMacrosForMultiplier(baseResult, multiplier)
                        chipGroup.check(id)
                    }
                }
                minimumHeight = resources.getDimensionPixelSize(R.dimen.chip_height)
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                    resources.getDimensionPixelSize(R.dimen.chip_height)
                )
            }
            if (index == 1) chip.isChecked = true // Default to 1x
            chipGroup.addView(chip)
        }
    }

    private fun updateMacrosForMultiplier(baseResult: AiMealAnalysisResult, multiplier: Float) {
        binding.tvCaloriesResult.text = resources.getQuantityString(R.plurals.kt_kcal, (baseResult.calories * multiplier).toInt(), (baseResult.calories * multiplier).toInt())
        binding.tvProteinResult.text = getString(R.string.kt_grams, (baseResult.protein * multiplier).toInt())
        binding.tvCarbsResult.text = getString(R.string.kt_grams, (baseResult.carbs * multiplier).toInt())
        binding.tvFatResult.text = getString(R.string.kt_grams, (baseResult.fat * multiplier).toInt())
        binding.tvFiberResult.text = getString(R.string.kt_grams, (baseResult.fiber * multiplier).toInt())
        binding.tvSugarResult.text = getString(R.string.kt_grams, (baseResult.sugar * multiplier).toInt())
        binding.tvSodiumResult.text = getString(R.string.kt_milligrams, (baseResult.sodium * multiplier).toInt())
    }

    private fun showAnalysisError() {
        binding.progressAnalysis.visibility = View.GONE
        binding.tvAnalysisStatus.text = getString(R.string.kt_analysis_failed)
        binding.btnAnalyze.isEnabled = true
        binding.btnAnalyze.text = getString(R.string.kt_retry_analysis)
    }

    private fun logAnalyzedMeal() {
        // Parse the displayed macros
        val calories = binding.tvCaloriesResult.text.toString().replace(" kcal", "").toFloat()
        val protein = binding.tvProteinResult.text.toString().replace("g", "").toFloat()
        val carbs = binding.tvCarbsResult.text.toString().replace("g", "").toFloat()
        val fat = binding.tvFatResult.text.toString().replace("g", "").toFloat()
        val fiber = binding.tvFiberResult.text.toString().replace("g", "").toFloat()
        val sugar = binding.tvSugarResult.text.toString().replace("g", "").toFloat()
        val sodium = binding.tvSodiumResult.text.toString().replace("mg", "").toFloat()

        val mealName = binding.tvDetectedMealName.text.toString()

        lifecycleScope.launch {
            try {
                val nutritionItem = NutritionItem(
                    id = "AI_${System.currentTimeMillis()}",
                    name = mealName,
                    servingSize = 100f,
                    servingUnit = "g",
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    fiber = fiber,
                    sugar = sugar,
                    sodium = sodium
                )

                val foodLog = FoodLog(
                    nutritionItemId = nutritionItem.id,
                    mealType = selectedMealType,
                    quantity = 1.0f
                )

                val added = viewModel.logFood(
                    item = nutritionItem,
                    foodLog = foodLog,
                    quantity = 1.0f,
                    newCatalogItem = nutritionItem
                )

                showUndo("Logged: $mealName") { added.undo() }
                findNavController().navigateUp()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error logging meal: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

data class AiMealAnalysisResult(
    val mealName: String,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float,
    val sugar: Float,
    val sodium: Float,
    val ingredients: String,
    val confidence: Float
)