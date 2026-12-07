package com.example.crudproductos

import retrofit2.Call
import retrofit2.http.*
import okhttp3.ResponseBody

// =================================================================
// 📦 MODELOS DE DATOS COMPLETOS (ESPEJO FIEL DE TU EXAMEN)
// =================================================================

data class LoginRequest(
    val firebase_token: String
)

// Estructura completa de Usuario conforme a tu tabla
data class LoginResponse(
    val status: String,
    val token_jwt: String,
    val usuario: UsuarioResponse
)

data class UsuarioResponse(
    val nombre: String,
    val correo: String,
    val rol: String
)

data class Producto(
    val _id: String,
    val nombre: String,
    val descripcion: String,
    val precio_compra: Double,
    val precio_venta: Double,
    val inventario: Int,
    val categoria_nombre: String,
    val marca_nombre: String,
    val proveedor: Proveedor,
    val fecha_creacion: String,
    val fecha_actualizacion: String,
    val creado_por: String,
    val activo: Boolean,
    val tasa_iva: Double = 0.16
)

data class ConsumoResponse(
    val status: String,
    val message: String,
    val inventario_nuevo: Int
)
data class CrudResponse(val status: String, val message: String)
data class VentaRequest(val codigo_barras: String, val cantidad: Int = 1, val correo_vendedor: String? = null)
data class VentaResponse(val status: String, val inventario_nuevo: Int)
data class IntentoFallidoRequest(
    val correo: String,
    val motivo: String = "credenciales_incorrectas"
)

data class CorteCajaRequest(
    val correo: String,
    val monto_efectivo_declarado: Double
)
// =================================================================
// 🌐 INTERFAZ DE CONEXIÓN CON FASTAPI
// =================================================================
interface ApiService {
    @POST("auth/login")
    fun loginUsuario(@Body request: LoginRequest): Call<LoginResponse>

    @POST("auth/intento-fallido")
    fun reportarIntentoFallido(@Body request: IntentoFallidoRequest): Call<Void>

    @GET("productos/{codigo}")
    fun consultarProducto(
        @Header("Authorization") token: String,
        @Path("codigo") codigo: String
    ): Call<Producto>

    @POST("productos")
    fun altaProducto(
        @Header("Authorization") token: String,
        @Body producto: Producto
    ): Call<CrudResponse>

    @GET("productos")
    fun obtenerTodosLosProductos(
        @Header("Authorization") token: String
    ): Call<List<Producto>>

    @DELETE("productos/{codigo}")
    fun bajaProducto(
        @Header("Authorization") token: String,
        @Path("codigo") codigo: String
    ): Call<CrudResponse>

    @POST("ventas")
    fun realizarVenta(
        @Header("Authorization") token: String,
        @Body venta: VentaRequest
    ): Call<VentaResponse>

    @PUT("productos/{producto_id}")
    fun actualizarProducto(
        @Header("Authorization") token: String,
        @Path("producto_id") id: String,
        @Body producto: Producto
    ): Call<CrudResponse>

    @GET("productos")
    fun obtenerProductos(
        @Header("Authorization") token: String
    ): Call<List<Producto>>

    @GET("categorias")
    fun obtenerCategorias(
        @Header("Authorization") token: String
    ): Call<List<Categoria>>

    @POST("categorias")
    fun crearCategoria(
        @Header("Authorization") token: String,
        @Body categoria: Categoria
    ): Call<Void> // 🌟 Cambiado a Void para solucionar el error de tipo

    @DELETE("categorias/{nombre}")
    fun eliminarCategoria(
        @Header("Authorization") token: String,
        @Path("nombre") nombre: String
    ): Call<Void> // 🌟 Agregado el método de eliminación

    // --- MARCAS ---
    @GET("marcas")
    fun obtenerMarcas(
        @Header("Authorization") token: String
    ): Call<List<Marca>>

    @POST("marcas")
    fun crearMarca(
        @Header("Authorization") token: String,
        @Body marca: Marca
    ): Call<Void> // 🌟 Cambiado a Void para solucionar el error de tipo

    @DELETE("marcas/{nombre}")
    fun eliminarMarca(
        @Header("Authorization") token: String,
        @Path("nombre") nombre: String
    ): Call<Void>

    @PUT("categorias/{nombre}")
    fun actualizarCategoria(
        @Header("Authorization") token: String,
        @Path("nombre") nombre: String,
        @Body categoria: Categoria
    ): Call<Void>

    @PUT("marcas/{nombre}")
    fun actualizarMarca(
        @Header("Authorization") token: String,
        @Path("nombre") nombre: String,
        @Body marca: Marca
    ): Call<Void>

    @GET("proveedores")
    fun obtenerProveedores(): Call<List<Proveedor>>

    @GET("distribuidores")
    fun obtenerDistribuidores(): Call<List<Distribuidor>>

    // Agrega esto en tu archivo ApiService.kt
    @POST("caja/corte-automatico")
    fun realizarCorteAutomatico(
        @Body request: CorteCajaRequest
    ): Call<CorteResponse>

    @POST("consumo-propio")
    fun registrarConsumoPropio(
        @Header("Authorization") token: String,
        @Body request: Map<String, String>
    ): Call<ConsumoResponse>

    @GET("api/v1/agente/prediccion-reabastecimiento")
    fun prediccionReabastecimiento(
        @Header("Authorization") token: String
    ): Call<PrediccionResponse>

    @POST("api/v1/agente/chat-asistente")
    fun chatAsistente(
        @Header("Authorization") token: String,
        @Body request: ChatRequest
    ): Call<ChatResponse>

    @POST("api/v1/agente/chat-asistente")
    fun chatAsistenteSinToken(
        @Body request: ChatRequest
    ): Call<ChatResponse>

    @Streaming
    @GET
    fun descargarExcel(
        @Header("Authorization") token: String,
        @Url urlCompleta: String
    ): Call<ResponseBody>

    @Streaming
    @GET("api/v1/reportes/inventario.xlsx")
    fun descargarInventarioExcelSinToken(): Call<ResponseBody>

    // --- SERVICIOS EXTERNOS (clima + divisas) ---
    @GET("api/v1/externos/clima-divisas")
    fun climaDivisas(): Call<ClimaDivisasResponse>
}