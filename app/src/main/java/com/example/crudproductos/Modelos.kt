package com.example.crudproductos

data class LoginRequest(
    val firebase_token: String,
    val correo: String
)

data class UsuarioResponse(
    val firebase_uid: String,
    val nombre: String,
    val correo: String,
    val rol: String,
    val fecha_registro: String,
    val activo: Boolean
)

data class LoginResponse(
    val status: String,
    val token_jwt: String,
    val usuario: UsuarioResponse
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

data class CrudResponse(
    val status: String,
    val message: String
)

data class VentaRequest(
    val codigo_barras: String,
    val cantidad: Int = 1,
    val correo_vendedor: String? = null
)

data class VentaResponse(
    val status: String,
    val inventario_nuevo: Int
)