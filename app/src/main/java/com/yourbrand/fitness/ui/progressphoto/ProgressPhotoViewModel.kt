package com.yourbrand.fitness.ui.progressphoto

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.ProgressPhoto
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.launch

class ProgressPhotoViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _photos = MutableLiveData<List<ProgressPhoto>>()
    val photos: LiveData<List<ProgressPhoto>> = _photos

    private val _beforePhoto = MutableLiveData<ProgressPhoto?>()
    val beforePhoto: LiveData<ProgressPhoto?> = _beforePhoto

    private val _afterPhoto = MutableLiveData<ProgressPhoto?>()
    val afterPhoto: LiveData<ProgressPhoto?> = _afterPhoto

    init {
        loadData()
    }

    fun refresh() {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val all = repository.getAllPhotos()
            _photos.value = all
            // Comparison: earliest FRONT photo as "before", latest as "after"
            val front = all.filter { it.angle == ProgressPhoto.PhotoAngle.FRONT }.sortedBy { it.date }
            _beforePhoto.value = front.firstOrNull()
            _afterPhoto.value = front.lastOrNull()
        }
    }

    fun filterByAngle(angle: ProgressPhoto.PhotoAngle) {
        viewModelScope.launch {
            _photos.value = repository.getPhotosByAngle(angle)
        }
    }

    suspend fun savePhoto(
        uri: android.net.Uri,
        angle: ProgressPhoto.PhotoAngle
    ): ProgressPhoto {
        // Store the picked URI string as the file path (MediaStore content URI)
        val photo = ProgressPhoto(
            date = System.currentTimeMillis(),
            filePath = uri.toString(),
            angle = angle
        )
        val saved = repository.insertPhotoReturningId(photo)
        loadData()
        return saved
    }

    fun restorePhoto(photo: ProgressPhoto) {
        viewModelScope.launch {
            repository.insertPhoto(photo)
            loadData()
        }
    }

    fun setComparisonPhoto(photo: ProgressPhoto, isBefore: Boolean) {
        if (isBefore) {
            _beforePhoto.value = photo
        } else {
            _afterPhoto.value = photo
        }
    }

    fun deletePhoto(id: Long) {
        viewModelScope.launch {
            val photo = repository.getAllPhotos().firstOrNull { it.id == id }
            if (photo != null) {
                repository.deletePhoto(photo)
            }
            loadData()
        }
    }
}
