package com.yourbrand.fitness.ui.progressphoto

import java.util.Locale

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.textview.MaterialTextView
import com.bumptech.glide.Glide
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.ProgressPhoto
import com.yourbrand.fitness.databinding.FragmentProgressPhotoBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.formatDate
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class ProgressPhotoFragment : Fragment() {

    private var _binding: FragmentProgressPhotoBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProgressPhotoViewModel by viewModels {
        ViewModelFactory { ProgressPhotoViewModel(FitnessApplication.repository(requireContext())) }
    }

    private val photoAdapter = ProgressPhotoAdapter { photo ->
        viewModel.deletePhoto(photo.id)
        showUndo("Photo deleted") { viewModel.restorePhoto(photo) }
    }
    private var selectedAngle: ProgressPhoto.PhotoAngle = ProgressPhoto.PhotoAngle.FRONT

    private val pickImage = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                lifecycleScope.launch {
                    val saved = viewModel.savePhoto(uri, selectedAngle)
                    showUndo("Progress photo saved") { viewModel.deletePhoto(saved.id) }
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProgressPhotoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupAngleChips()
        setupListeners()
        observeData()
    }

    private fun setupRecyclerView() {
        binding.rvPhotos.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvPhotos.adapter = photoAdapter
    }

    private fun setupAngleChips() {
        val angles = ProgressPhoto.PhotoAngle.values()
        binding.chipGroupAngles.removeAllViews()
        angles.forEach { angle ->
            val chip = Chip(requireContext()).apply {
                minimumHeight = resources.getDimensionPixelSize(R.dimen.chip_height)
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                    resources.getDimensionPixelSize(R.dimen.chip_height)
                )
                text = angle.displayName
                isCheckable = true
                isChecked = angle == selectedAngle
                setOnClickListener {
                    selectedAngle = angle
                    binding.chipGroupAngles.check(id)
                    viewModel.filterByAngle(angle)
                }
            }
            binding.chipGroupAngles.addView(chip)
        }
        // Select first by default
        if (binding.chipGroupAngles.childCount > 0) {
            binding.chipGroupAngles.check(binding.chipGroupAngles.getChildAt(0).id)
        }
    }

    private fun setupListeners() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refresh()
            binding.swipeRefresh.isRefreshing = false
        }

        binding.fabAddPhoto.setOnClickListener { showPhotoSourceDialog() }

        binding.btnSelectBefore.setOnClickListener {
            showComparisonPicker(isBefore = true)
        }

        binding.btnSelectAfter.setOnClickListener {
            showComparisonPicker(isBefore = false)
        }
    }

    private fun showComparisonPicker(isBefore: Boolean) {
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (isBefore) "Select Before Photo" else "Select After Photo")
            .setPositiveButton("Pick New", null)
            .setNegativeButton("Cancel", null)
        val photos = viewModel.photos.value
        if (photos != null && photos.isNotEmpty()) {
            val labels = photos.map { "${it.angle.displayName} - ${it.date.formatDate()}" }.toTypedArray()
            dialog.setItems(labels) { _, which ->
                val photo = photos[which]
                viewModel.setComparisonPhoto(photo, isBefore)
            }
        }
        dialog.show()
    }

    private fun observeData() {
        viewModel.photos.observe(viewLifecycleOwner) { photos ->
            photoAdapter.submitList(photos)
        }

        viewModel.beforePhoto.observe(viewLifecycleOwner) { photo ->
            photo?.let {
                loadImageIntoView(binding.ivBefore, it.filePath)
                binding.tvBeforeDate.text = it.date.formatDate()
                binding.tvBeforeDate.visibility = View.VISIBLE
            } ?: run {
                binding.ivBefore.setImageDrawable(null)
                binding.tvBeforeDate.visibility = View.GONE
            }
        }

        viewModel.afterPhoto.observe(viewLifecycleOwner) { photo ->
            photo?.let {
                loadImageIntoView(binding.ivAfter, it.filePath)
                binding.tvAfterDate.text = it.date.formatDate()
                binding.tvAfterDate.visibility = View.VISIBLE
            } ?: run {
                binding.ivAfter.setImageDrawable(null)
                binding.tvAfterDate.visibility = View.GONE
            }
        }
    }

    private fun showPhotoSourceDialog() {
        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.dialog_photo_source, requireView().findViewById(android.R.id.content), false)
        dialog.setContentView(view)

        view.findViewById<MaterialButton>(R.id.btnCamera).setOnClickListener {
            dispatchTakePictureIntent()
            dialog.dismiss()
        }

        view.findViewById<MaterialButton>(R.id.btnGallery).setOnClickListener {
            dispatchPickImageIntent()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun dispatchTakePictureIntent() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(requireActivity().packageManager) != null) {
            pickImage.launch(intent)
        }
    }

    private fun dispatchPickImageIntent() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
            type = "image/*"
        }
        pickImage.launch(intent)
    }

    private fun loadImageIntoView(imageView: ShapeableImageView, uri: String) {
        if (uri.isBlank()) {
            imageView.setImageResource(R.drawable.ic_image_placeholder_24)
            return
        }
        Glide.with(imageView)
            .load(Uri.parse(uri))
            .placeholder(R.drawable.ic_image_placeholder_24)
            .error(R.drawable.ic_image_placeholder_24)
            .centerCrop()
            .into(imageView)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class ProgressPhotoAdapter(
    private val onDelete: (ProgressPhoto) -> Unit
) : ListAdapter<ProgressPhoto, ProgressPhotoAdapter.ViewHolder>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ProgressPhoto>() {
            override fun areItemsTheSame(oldItem: ProgressPhoto, newItem: ProgressPhoto): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ProgressPhoto, newItem: ProgressPhoto): Boolean =
                oldItem == newItem
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_progress_photo, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onDelete)
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val ivPhoto = view.findViewById<ShapeableImageView>(R.id.ivPhoto)
        private val tvAngle = view.findViewById<MaterialTextView>(R.id.tvAngle)
        private val tvDate = view.findViewById<MaterialTextView>(R.id.tvDate)
        private val tvWeight = view.findViewById<MaterialTextView>(R.id.tvWeight)
        private val tvBodyFat = view.findViewById<MaterialTextView>(R.id.tvBodyFat)
        private val btnDelete = view.findViewById<MaterialButton>(R.id.btnDelete)

        fun bind(photo: ProgressPhoto, onDelete: (ProgressPhoto) -> Unit) {
            if (photo.filePath.isBlank()) {
                ivPhoto.setImageResource(R.drawable.ic_image_placeholder_24)
            } else {
                Glide.with(ivPhoto)
                    .load(Uri.parse(photo.filePath))
                    .placeholder(R.drawable.ic_image_placeholder_24)
                    .error(R.drawable.ic_image_placeholder_24)
                    .centerCrop()
                    .into(ivPhoto)
            }

            tvAngle.text = photo.angle.displayName
            tvDate.text = photo.date.formatDate()

            photo.weightKg?.let {
                tvWeight.text = String.format(Locale.ROOT, "%.1f kg", it)
                tvWeight.visibility = View.VISIBLE
            } ?: run { tvWeight.visibility = View.GONE }

            photo.bodyFatPercent?.let {
                tvBodyFat.text = String.format(Locale.ROOT, "%.1f%%", it)
                tvBodyFat.visibility = View.VISIBLE
            } ?: run { tvBodyFat.visibility = View.GONE }

            btnDelete.setOnClickListener { onDelete(photo) }
        }
    }
}
