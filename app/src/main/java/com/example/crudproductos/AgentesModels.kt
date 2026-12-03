package com.example.crudproductos

// Modelos de los agentes de IA y servicios externos (espejo de los JSON de FastAPI)

data class ChatRequest(val pregunta: String)

data class ChatResponse(
    val status: String,
    val pregunta: String,
    val respuesta_agente: String,
    val excel_base64: String? = null,
    val archivo_url: String? = null,
    val nombre_archivo: String? = null,
    val alertas_seguridad: List<String>? = null
)

data class SugerenciaCompra(
    val producto_id: String,
    val nombre: String?,
    val stock_actual: Int,
    val velocidad_venta_diaria: Double?,
    val dias_inventario_restante: Double?,
    val prioridad_compra: String,
    val piezas_sugeridas_pedido: Int,
    val proveedor_sugerido: String?
)

data class PrediccionResponse(
    val status: String,
    val agente: String,
    val fecha_analisis: String,
    val total_productos_criticos: Int,
    val sugerencias_orden_compra: List<SugerenciaCompra>
)

data class ClimaDivisasResponse(
    val status: String,
    val ubicacion: String?,
    val temperatura_celsius: Double?,
    val tipo_cambio_usd_mxn: Double?,
    val timestamp: String?
)