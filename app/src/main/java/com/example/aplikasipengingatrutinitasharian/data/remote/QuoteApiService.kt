package com.example.aplikasipengingatrutinitasharian.data.remote

import retrofit2.http.GET

interface QuoteApiService {
    @GET("api/today")
    suspend fun getTodayQuote(): List<QuoteResponse>
}