package com.example.aplikasipengingatrutinitasharian.data.remote

import java.io.IOException

class FakeQuoteApiService(
    private val shouldFail: Boolean = false,
    private val response: QuoteResponse = QuoteResponse(
        quoteText = "Konsisten kecil lebih baik daripada sempurna.",
        author = "Offline Test"
    )
) : QuoteApiService {

    override suspend fun getTodayQuote(): List<QuoteResponse> {
        if (shouldFail) throw IOException("No internet connection")
        return listOf(response)
    }
}