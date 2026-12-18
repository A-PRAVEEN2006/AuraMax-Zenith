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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

enum class Language { EN, HI, BN, MR, TE, TA }
enum class Gender { MALE, FEMALE }

class AuraViewModel : ViewModel() {

    private val _currentLanguage = MutableStateFlow(Language.EN)
    val currentLanguage: StateFlow<Language> = _currentLanguage.asStateFlow()

    private val _currentGender = MutableStateFlow<Gender?>(null)
    val currentGender: StateFlow<Gender?> = _currentGender.asStateFlow()

    fun setGender(gender: Gender) { 
        _currentGender.value = gender 
        clearBitmaps()
    }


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

    private val _loadingStatus = MutableStateFlow<String?>(null)
    val loadingStatus: StateFlow<String?> = _loadingStatus.asStateFlow()

    private fun updateStatus(status: String?) {
        _loadingStatus.value = status
    }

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

    private fun saveScanToHistory(context: Context, gender: Gender, result: FaceAnalysisResult) {
        val scanRecord = com.project1.auramax_zenith.db.ScanHistory(
            gender = gender.name,
            overallScore = result.overallScore,
            potentialScore = result.potentialScore,
            jawlineScore = result.jawlineScore,
            cheekbonesScore = result.cheekbonesScore,
            masculinityScore = result.masculinityScore,
            beautyScore = result.beautyScore,
            skinQualityScore = result.skinQualityScore,
            hairQualityScore = result.hairQualityScore,
            adviceJson = com.google.gson.Gson().toJson(result.adviceMap)
        )
        com.project1.auramax_zenith.db.DatabaseHelper(context).insertScan(scanRecord)
    }

    fun loadHistoryScan(scan: com.project1.auramax_zenith.db.ScanHistory) {
        val adviceType = object : com.google.gson.reflect.TypeToken<Map<String, List<String>>>() {}.type
        val adviceMap: Map<String, List<String>> = try {
            com.google.gson.Gson().fromJson(scan.adviceJson, adviceType) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
        _currentGender.value = try { Gender.valueOf(scan.gender) } catch (_: Exception) { Gender.MALE }
        clearBitmaps()
        _faceResults.value = FaceAnalysisResult(
            overallScore = scan.overallScore,
            potentialScore = scan.potentialScore,
            jawlineScore = scan.jawlineScore,
            cheekbonesScore = scan.cheekbonesScore,
            masculinityScore = scan.masculinityScore,
            beautyScore = scan.beautyScore,
            skinQualityScore = scan.skinQualityScore,
            hairQualityScore = scan.hairQualityScore,
            adviceMap = adviceMap
        )
    }

    fun initiateScan(context: Context) {
        val fBitmap = frontBitmap
        val sBitmap = sideBitmap
        val gender = _currentGender.value ?: Gender.MALE

        if (gender == Gender.FEMALE) {
            if (fBitmap == null) {
                _errorMessage.value = "Front photo is required for analysis."
                return
            }
        } else {
            if (fBitmap == null || sBitmap == null) {
                _errorMessage.value = "Both front and side photos are required for full accuracy."
                return
            }
        }
        
        if (_isScanning.value) return

        _errorMessage.value = null
        _isScanning.value = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val apiKey = BuildConfig.NVIDIA_API_KEY

                if (apiKey.isBlank() || apiKey == "PASTE_YOUR_NEW_KEY_HERE") {
                    throw Exception("NVIDIA API key not configured")
                }

                updateStatus("Uploading facial biometrics...")
                val result = NvidiaService.analyze(fBitmap, sBitmap, apiKey, gender)
                updateStatus("Finalizing neural diagnostics...")
                saveScanToHistory(context, gender, result)

                withContext(Dispatchers.Main) {
                    _faceResults.value = result
                    _isScanning.value = false
                    updateStatus(null)
                }
            } catch (e: Exception) {
                // FALLBACK: Use offline geometric FaceMath if online AI is unavailable or fails
                updateStatus("Running offline geometric diagnostics...")
                val landmarks = currentLandmarks.ifEmpty {
                    com.project1.auramax_zenith.analyzer.FaceLandmarkerHelper.detectSingleImage(context, fBitmap)
                }
                val fallbackResult = com.project1.auramax_zenith.analyzer.FaceMath.analyze(landmarks, gender)
                if (fallbackResult.overallScore > 0f) {
                    saveScanToHistory(context, gender, fallbackResult)
                    withContext(Dispatchers.Main) {
                        _faceResults.value = fallbackResult
                        _isScanning.value = false
                        updateStatus(null)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        _errorMessage.value = "Analysis Error: ${e.message}"
                        _isScanning.value = false
                        updateStatus(null)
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
        _errorMessage.value = null
        _isHairstyleScanning.value = true
        _hairstyleResult.value = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val apiKey = BuildConfig.NVIDIA_API_KEY
                if (apiKey.isBlank() || apiKey == "PASTE_YOUR_NEW_KEY_HERE") {
                    throw Exception("Secure API key not found. Check local.properties.")
                }
                updateStatus("Analyzing face structure for $styleName...")
                
                kotlinx.coroutines.coroutineScope {
                    val textAnalysis = async { 
                        NvidiaService.analyzeHairstyleText(bitmap, apiKey, styleName) 
                    }
                    val imageGen = async { 
                        updateStatus("Synthesizing $styleName preview...")
                        NvidiaService.generateHairstyleImage(bitmap, apiKey, styleName)
                    }
                    
                    val textResult = textAnalysis.await()
                    val imageResult = imageGen.await()
                    
                    withContext(Dispatchers.Main) {
                        _hairstyleResult.value = textResult.copy(generatedImageBase64 = imageResult)
                        _isHairstyleScanning.value = false
                        updateStatus(null)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _errorMessage.value = "Hairstyle AI Error: ${e.message}"
                    _isHairstyleScanning.value = false
                    updateStatus(null)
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
