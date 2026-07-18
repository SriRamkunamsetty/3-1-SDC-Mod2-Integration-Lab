package com.example.data.database

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

class VectorConverter {
    private val moshi = Moshi.Builder().build()
    private val type = Types.newParameterizedType(List::class.java, java.lang.Float::class.java)
    private val adapter = moshi.adapter<List<Float>>(type)

    @TypeConverter
    fun fromString(value: String?): List<Float>? {
        if (value.isNullOrEmpty()) return emptyList()
        return try {
            adapter.fromJson(value)
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromList(list: List<Float>?): String {
        if (list == null) return "[]"
        return adapter.toJson(list)
    }
}
