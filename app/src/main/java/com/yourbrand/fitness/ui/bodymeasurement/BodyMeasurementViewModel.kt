package com.yourbrand.fitness.ui.bodymeasurement

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.BodyMeasurement
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.launch

class BodyMeasurementViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _latestWeight = MutableLiveData<BodyMeasurement?>()
    val latestWeight: LiveData<BodyMeasurement?> = _latestWeight

    private val _latestBodyFat = MutableLiveData<BodyMeasurement?>()
    val latestBodyFat: LiveData<BodyMeasurement?> = _latestBodyFat

    private val _weightHistory = MutableLiveData<List<BodyMeasurement>>()
    val weightHistory: LiveData<List<BodyMeasurement>> = _weightHistory

    private val _bodyFatHistory = MutableLiveData<List<BodyMeasurement>>()
    val bodyFatHistory: LiveData<List<BodyMeasurement>> = _bodyFatHistory

    private val _circumferences = MutableLiveData<List<BodyMeasurement>>()
    val circumferences: LiveData<List<BodyMeasurement>> = _circumferences

    private val _weightChange = MutableLiveData<Float?>()
    val weightChange: LiveData<Float?> = _weightChange

    init {
        loadData()
    }

    fun refresh() {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _latestWeight.value = repository.getLatestBodyMeasurement(BodyMeasurement.MeasurementType.WEIGHT)
            _latestBodyFat.value = repository.getLatestBodyMeasurement(BodyMeasurement.MeasurementType.BODY_FAT)
            _weightHistory.value = repository.getBodyMeasurementHistory(BodyMeasurement.MeasurementType.WEIGHT)
            _bodyFatHistory.value = repository.getBodyMeasurementHistory(BodyMeasurement.MeasurementType.BODY_FAT)
            _circumferences.value = repository.getCircumferenceMeasurements()
            _weightChange.value = repository.getWeightChange()
        }
    }

    suspend fun addMeasurement(type: BodyMeasurement.MeasurementType, value: Float): Long {
        val measurement = BodyMeasurement(
            type = type,
            value = value,
            date = System.currentTimeMillis()
        )
        val id = repository.insertBodyMeasurement(measurement)
        loadData()
        return id
    }

    suspend fun addCircumference(bodyPart: String, value: Float): Long {
        val measurement = BodyMeasurement(
            type = BodyMeasurement.MeasurementType.CIRCUMFERENCE,
            value = value,
            bodyPart = bodyPart,
            date = System.currentTimeMillis()
        )
        val id = repository.insertBodyMeasurement(measurement)
        loadData()
        return id
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            repository.deleteBodyMeasurement(id)
            loadData()
        }
    }

    fun restoreMeasurement(measurement: BodyMeasurement) {
        viewModelScope.launch {
            repository.insertBodyMeasurement(measurement)
            loadData()
        }
    }
}