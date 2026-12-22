package com.example.data

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class GeminiPart(val text: String)

@JsonClass(generateAdapter = true)
data class GeminiContent(val parts: List<GeminiPart>)

@JsonClass(generateAdapter = true)
data class GeminiRequest(val contents: List<GeminiContent>)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(val content: GeminiContent)

@JsonClass(generateAdapter = true)
data class GeminiResponse(val candidates: List<GeminiCandidate>?)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GeminiApiService::class.java)
    }
}

class GeminiRepository {
    private val apiKey = BuildConfig.GEMINI_API_KEY

    suspend fun getAIResponse(prompt: String): String = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "AI features are ready. Please add your real GEMINI_API_KEY in the Secrets panel."
        }
        try {
            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(GeminiPart(text = prompt))
                    )
                )
            )
            val response = GeminiClient.apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "No advice generated. Please try again."
        } catch (e: Exception) {
            e.printStackTrace()
            "Failed to reach AI Diagnostics. Details: ${e.localizedMessage ?: e.message}"
        }
    }

    suspend fun getVehicleHealthAnalysis(
        vehicle: Vehicle,
        services: List<ServiceRecord>,
        expenses: List<Expense>
    ): String {
        val serviceHistory = services.joinToString("\n") {
            "- ${it.serviceType} on ${formatDate(it.serviceDate)} for $${it.cost} at ${it.odometer} km"
        }
        val expenseSummary = expenses.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .map { "- ${it.key}: $${it.value}" }
            .joinToString("\n")

        val prompt = """
            You are an expert master mechanic AI. Analyze the health of the following vehicle:
            Vehicle: ${vehicle.brand} ${vehicle.model} (${vehicle.year}), Type: ${vehicle.type}, Fuel: ${vehicle.fuelType}
            Current Odometer: ${vehicle.odometer} km
            Purchase Date: ${formatDate(vehicle.purchaseDate)}
            
            Service History:
            $serviceHistory
            
            Expense History Breakdown:
            $expenseSummary
            
            Provide a detailed report in simple clean markdown:
            1. **Health Score**: Give a score from 0 to 100 based on its mileage, service frequency, and age.
            2. **Maintenance Status**: Are there overdue maintenance items (like oil, tyres, brakes)?
            3. **Predicted Issues**: What components are at risk of failing soon based on age and mileage?
            4. **Actionable Recommendations**: Clear bulleted next steps to preserve its value.
            Keep the tone professional, concise, and helpful.
        """.trimIndent()

        return getAIResponse(prompt)
    }

    suspend fun getCostPrediction(
        vehicle: Vehicle,
        services: List<ServiceRecord>,
        expenses: List<Expense>
    ): String {
        val totalSpent = expenses.sumOf { it.amount } + services.sumOf { it.cost }
        val prompt = """
            You are an AI Automotive Financial Analyst. Analyze this vehicle and forecast maintenance/fuel costs for the next 12 months:
            Vehicle: ${vehicle.brand} ${vehicle.model} (${vehicle.year}), Fuel: ${vehicle.fuelType}
            Current Odometer: ${vehicle.odometer} km
            Historical Total Spent: ${totalSpent}
            
            Please provide:
            1. **Cost Prediction (Next 12 Months)**: An estimate of fuel, regular service, and potential wear-and-tear repairs.
            2. **Cost Optimization Tips**: 3 practical ways the owner can reduce fuel consumption or service costs.
            Make it structured and clean, presenting a premium visual feeling with neat subheadings.
        """.trimIndent()

        return getAIResponse(prompt)
    }

    private fun formatDate(timestamp: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(timestamp))
    }
}
