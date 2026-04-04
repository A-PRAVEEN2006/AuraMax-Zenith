package com.project1.auramax_zenith.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project1.auramax_zenith.analyzer.FaceAnalysisResult
import com.project1.auramax_zenith.network.NvidiaService
import com.project1.auramax_zenith.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Language { EN, HI, ES, TA }

class AuraViewModel : ViewModel() {

    private val _currentLanguage = MutableStateFlow(Language.EN)
    val currentLanguage: StateFlow<Language> = _currentLanguage.asStateFlow()

    private val _recentScans = MutableStateFlow<List<com.project1.auramax_zenith.db.ScanHistory>>(emptyList())
    val recentScans: StateFlow<List<com.project1.auramax_zenith.db.ScanHistory>> = _recentScans.asStateFlow()

    fun setLanguage(lang: Language) { _currentLanguage.value = lang }

    fun refreshRecentScans(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val db = com.project1.auramax_zenith.db.DatabaseHelper(context)
            // Ensure the flow is refreshed from DB first
            db.getAllScansFlow() 
            val scans = com.project1.auramax_zenith.db.DatabaseHelper._scansFlow.value.take(3)
            _recentScans.value = scans
        }
    }

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _faceResults = MutableStateFlow<FaceAnalysisResult?>(null)
    val faceResults: StateFlow<FaceAnalysisResult?> = _faceResults.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // The captured frames to send to the AI
    var frontBitmap: Bitmap? = null
        private set
    var sideBitmap: Bitmap? = null
        private set

    // MediaPipe landmarks — still used for live canvas overlay
    private var currentLandmarks: List<Any> = emptyList()

    fun updateLandmarks(landmarks: List<Any>) {
        if (!_isScanning.value) {
            currentLandmarks = landmarks
        }
    }

    fun setFrontBitmap(bitmap: Bitmap) {
        frontBitmap = bitmap
    }
    
    fun setSideBitmap(bitmap: Bitmap) {
        sideBitmap = bitmap
    }
    
    fun clearBitmaps() {
        frontBitmap = null
        sideBitmap = null
    }

    fun initiateScan(context: Context) {
        val fBitmap = frontBitmap
        val sBitmap = sideBitmap
        if (fBitmap == null || sBitmap == null) {
            _errorMessage.value = "Both front and side photos are required for full accuracy."
            return
        }
        if (_isScanning.value) return

        _errorMessage.value = null
        _isScanning.value = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val apiKey = BuildConfig.NVIDIA_API_KEY

                if (apiKey.isBlank() || apiKey == "PASTE_YOUR_NEW_KEY_HERE") {
                    withContext(Dispatchers.Main) {
                        _errorMessage.value = "Secure API key not found. Check local.properties."
                        _isScanning.value = false
                    }
                    return@launch
                }

                val result = NvidiaService.analyze(fBitmap, sBitmap, apiKey)

                val scanRecord = com.project1.auramax_zenith.db.ScanHistory(
                    overallScore = result.overallScore,
                    potentialScore = result.potentialScore,
                    jawlineScore = result.jawlineScore,
                    cheekbonesScore = result.cheekbonesScore,
                    masculinityScore = result.masculinityScore,
                    skinQualityScore = result.skinQualityScore,
                    adviceJson = com.google.gson.Gson().toJson(result.adviceMap)
                )
                com.project1.auramax_zenith.db.DatabaseHelper(context).insertScan(scanRecord)

                withContext(Dispatchers.Main) {
                    _faceResults.value = result
                    _isScanning.value = false
                }
            } catch (e: Exception) {
                // FALLBACK: Use offline geometric FaceMath if AI fails
                val fallbackResult = com.project1.auramax_zenith.analyzer.FaceMath.analyze(currentLandmarks)
                if (fallbackResult.overallScore > 0f) {
                    withContext(Dispatchers.Main) {
                        _faceResults.value = fallbackResult
                        _isScanning.value = false
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        _errorMessage.value = "AI Network Error & No Face Detected Locally: ${e.message}"
                        _isScanning.value = false
                    }
                }
            }
        }
    }

    fun clearResults() {
        _faceResults.value = null
        clearBitmaps()
    }

    fun clearError() {
        _errorMessage.value = null
    }

    // ── Hairstyle AI ──────────────────────────────────
    private val _hairstyleResult = MutableStateFlow<HairstyleResult?>(null)
    val hairstyleResult: StateFlow<HairstyleResult?> = _hairstyleResult.asStateFlow()

    private val _isHairstyleScanning = MutableStateFlow(false)
    val isHairstyleScanning: StateFlow<Boolean> = _isHairstyleScanning.asStateFlow()

    fun analyzeHairstyle(context: Context, bitmap: Bitmap, styleName: String) {
        if (_isHairstyleScanning.value) return
        _isHairstyleScanning.value = true
        _hairstyleResult.value = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val apiKey = BuildConfig.NVIDIA_API_KEY
                val result = com.project1.auramax_zenith.network.NvidiaService.analyzeHairstyle(bitmap, apiKey, styleName)
                withContext(Dispatchers.Main) {
                    _hairstyleResult.value = result
                    _isHairstyleScanning.value = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _errorMessage.value = "Hairstyle AI Error: ${e.message}"
                    _isHairstyleScanning.value = false
                }
            }
        }
    }

    fun clearHairstyleResult() { _hairstyleResult.value = null }
}

data class HairstyleResult(
    val suitabilityScore: Float,
    val faceShape: String,
    val verdict: String,
    val stylingTips: List<String>,
    val generatedImageBase64: String? = null
)
