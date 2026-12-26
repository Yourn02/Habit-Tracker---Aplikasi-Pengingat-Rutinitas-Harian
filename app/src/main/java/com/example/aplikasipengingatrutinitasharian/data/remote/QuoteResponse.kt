package com.example.aplikasipengingatrutinitasharian.data.remote

import com.google.gson.annotations.SerializedName

data class QuoteResponse(
    @SerializedName("q")
    val quoteText: String,

    @SerializedName("a")
    val author: String
)