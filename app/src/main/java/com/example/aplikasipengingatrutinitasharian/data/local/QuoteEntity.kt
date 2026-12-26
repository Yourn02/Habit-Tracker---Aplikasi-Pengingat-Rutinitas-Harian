package com.example.aplikasipengingatrutinitasharian.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey
    val id: Int = 1, // Selalu menimpa 1 baris cache terbaru
    val content: String,
    val author: String,
    val fetchedDate: String
)