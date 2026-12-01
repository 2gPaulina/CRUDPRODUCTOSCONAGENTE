package com.example.crudproductos

import com.google.gson.annotations.SerializedName

data class CorteResponse(
    val status: String,
    val usuario: String? = null,
    val total_calculado: Double? = null,
    val monto_declarado: Double? = null,
    val diferencia: Double? = null,
    val message: String? = null
)