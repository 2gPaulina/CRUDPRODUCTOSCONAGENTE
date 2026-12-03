package com.example.crudproductos

import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.*

interface ApiService {
    @POST("auth/login")
    fun loginUsuario(@Body request: LoginRequest): Call<LoginResponse>

    // --- PRODUCTOS ---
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

    @GET("productos")
    fun obtenerProductos(): Call<List<Producto>>

    @PUT("productos/{producto_id}")
    fun actualizarProducto(
        @Header("Authorization") token: String,
        @Path("producto_id") id: String,
        @Body producto: Producto
    ): Call<CrudResponse>

    @DELETE("productos/{codigo}")
    fun bajaProducto(
        @Header("Authorization") token: String,
        @Path("codigo") codigo: String
    ): Call<CrudResponse>

    // --- VENTAS Y CONSUMO ---
    @POST("ventas")
    fun realizarVenta(
        @Header("Authorization") token: String,
        @Body venta: VentaRequest
    ): Call<VentaResponse>

    @POST("consumo-propio")
    fun registrarConsumoPropio(
        @Header("Authorization") token: String,
        @Body request: Map<String, String>
    ): Call<ConsumoResponse>

    // --- CATEGORÍAS ---
    @GET("categorias")
    fun obtenerCategorias(): Call<List<Categoria>>

    @POST("categorias")
    fun crearCategoria(
        @Header("Authorization") token: String,
        @Body categoria: Categoria
    ): Call<Void>

    @PUT("categorias/{nombre}")
    fun actualizarCategoria(
        @Header("Authorization") token: String,
        @Path("nombre") nombre: String,
        @Body categoria: Categoria
    ): Call<Void>

    @DELETE("categorias/{nombre}")
    fun eliminarCategoria(
        @Header("Authorization") token: String,
        @Path("nombre") nombre: String
    ): Call<Void>

    // --- MARCAS ---
    @GET("marcas")
    fun obtenerMarcas(): Call<List<Marca>>

    @POST("marcas")
    fun crearMarca(
        @Header("Authorization") token: String,
        @Body marca: Marca
    ): Call<Void>

    @PUT("marcas/{nombre}")
    fun actualizarMarca(
        @Header("Authorization") token: String,
        @Path("nombre") nombre: String,
        @Body marca: Marca
    ): Call<Void>

    @DELETE("marcas/{nombre}")
    fun eliminarMarca(
        @Header("Authorization") token: String,
        @Path("nombre") nombre: String
    ): Call<Void>

    // --- PROVEEDORES, DISTRIBUIDORES Y CAJA ---
    @GET("proveedores")
    fun obtenerProveedores(): Call<List<Proveedor>>

    @GET("distribuidores")
    fun obtenerDistribuidores(): Call<List<Distribuidor>>

    @GET("caja/corte-automatico")
    fun realizarCorteAutomatico(
        @Query("correo") correo: String
    ): Call<CorteResponse>

    // --- AGENTES DE IA ---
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