package com.example.crudproductos

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PrediccionBottomSheet : BottomSheetDialogFragment() {

    private var token = ""
    var onInventarioActualizado: (() -> Unit)? = null

    private lateinit var progress: ProgressBar
    private lateinit var tvFecha: TextView
    private lateinit var contenedorKpis: LinearLayout
    private lateinit var cardGrafica: LinearLayout
    private lateinit var contenedorGrafica: LinearLayout
    private lateinit var tvTituloLista: TextView
    private lateinit var contenedorTarjetas: LinearLayout

    companion object {
        fun newInstance(tokenFormateado: String) = PrediccionBottomSheet().apply {
            arguments = Bundle().apply { putString("TOKEN", tokenFormateado) }
        }
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View =
        i.inflate(R.layout.dialog_prediccion, c, false)

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        token = arguments?.getString("TOKEN") ?: ""
        progress = view.findViewById(R.id.progressPrediccion)
        tvFecha = view.findViewById(R.id.tvFechaAnalisis)
        contenedorKpis = view.findViewById(R.id.contenedorKpis)
        cardGrafica = view.findViewById(R.id.cardGrafica)
        contenedorGrafica = view.findViewById(R.id.contenedorGraficaBarras)
        tvTituloLista = view.findViewById(R.id.tvTituloLista)
        contenedorTarjetas = view.findViewById(R.id.contenedorTarjetas)

        val d = resources.displayMetrics.density
        cardGrafica.background = crearFondoTarjeta(Color.WHITE, Color.parseColor("#E2E8F0"), 14 * d)

        view.findViewById<TextView>(R.id.btnCerrarPrediccion).setOnClickListener { dismiss() }

        cargarPrediccion()
    }

    private fun obtenerAuthHeader(): String {
        val limpio = token.trim().replace("\n", "").replace("\r", "")
        if (limpio.isEmpty()) return ""
        return if (limpio.startsWith("Bearer ", ignoreCase = true)) {
            limpio
        } else {
            "Bearer $limpio"
        }
    }

    private fun cargarPrediccion() {
        val authHeader = obtenerAuthHeader()
        if (authHeader.isEmpty()) {
            tvFecha.text = "Token de sesión no disponible"
            return
        }

        progress.visibility = View.VISIBLE
        RetrofitClient.instance.prediccionReabastecimiento(authHeader)
            .enqueue(object : Callback<PrediccionResponse> {
                override fun onResponse(
                    call: Call<PrediccionResponse>,
                    response: Response<PrediccionResponse>
                ) {
                    if (!isAdded || context == null) return
                    progress.visibility = View.GONE
                    val b = response.body()
                    if (!response.isSuccessful || b == null) {
                        tvFecha.text = "Error ${response.code()} al cargar análisis"
                        return
                    }

                    tvFecha.text = "Análisis: ${b.fecha_analisis}"
                    val sugerencias = b.sugerencias_orden_compra

                    val urgentes = sugerencias.count { it.prioridad_compra == "ALTA" }
                    val totalPiezas = sugerencias.sumOf { it.piezas_sugeridas_pedido }
                    pintarKpis(b.total_productos_criticos, urgentes, totalPiezas)

                    if (sugerencias.isEmpty()) {
                        mostrarEstadoVacio()
                        return
                    }

                    pintarGraficaMasVendidos(sugerencias)

                    tvTituloLista.visibility = View.VISIBLE
                    contenedorTarjetas.removeAllViews()
                    sugerencias.forEach { s ->
                        contenedorTarjetas.addView(crearTarjetaProducto(s))
                    }
                }

                override fun onFailure(call: Call<PrediccionResponse>, t: Throwable) {
                    if (!isAdded || context == null) return
                    progress.visibility = View.GONE
                    tvFecha.text = "Sin conexión con el servidor"
                }
            })
    }

    private fun pintarKpis(criticos: Int, urgentes: Int, piezas: Int) {
        val ctx = context ?: return
        contenedorKpis.removeAllViews()
        val d = resources.displayMetrics.density

        val items = listOf(
            Triple("$criticos", "En riesgo", "#1E3A8A"),
            Triple("$urgentes", "Urgentes", "#DC2626"),
            Triple("$piezas", "Pzas sugeridas", "#059669")
        )

        items.forEachIndexed { idx, (valor, etiqueta, colorHex) ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding((8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt(), (10 * d).toInt())
                background = crearFondoTarjeta(Color.WHITE, Color.parseColor("#E2E8F0"), 12 * d)
            }

            val tvVal = TextView(ctx).apply {
                text = valor
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(colorHex))
            }
            val tvLbl = TextView(ctx).apply {
                text = etiqueta
                textSize = 11f
                setTextColor(Color.parseColor("#64748B"))
            }

            card.addView(tvVal)
            card.addView(tvLbl)

            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx < items.lastIndex) marginEnd = (8 * d).toInt()
            }
            contenedorKpis.addView(card, lp)
        }
    }

    private fun pintarGraficaMasVendidos(sugerencias: List<SugerenciaCompra>) {
        val ctx = context ?: return
        val top = sugerencias
            .filter { (it.velocidad_venta_diaria ?: 0.0) > 0.0 }
            .sortedByDescending { it.velocidad_venta_diaria ?: 0.0 }
            .take(5)

        if (top.isEmpty()) {
            cardGrafica.visibility = View.GONE
            return
        }

        cardGrafica.visibility = View.VISIBLE
        contenedorGrafica.removeAllViews()

        val d = resources.displayMetrics.density
        val maxVel = top.maxOf { it.velocidad_venta_diaria ?: 1.0 }.coerceAtLeast(0.1)
        val colores = listOf("#2563EB", "#3B82F6", "#0EA5E9", "#14B8A6", "#6366F1")

        top.forEachIndexed { index, item ->
            val vel = item.velocidad_venta_diaria ?: 0.0
            val porcentaje = (vel / maxVel).toFloat().coerceIn(0.08f, 1f)

            val fila = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 0, 0, (10 * d).toInt())
            }

            val header = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            val tvNombre = TextView(ctx).apply {
                text = "${index + 1}. ${item.nombre ?: item.producto_id}"
                textSize = 13f
                setTextColor(Color.parseColor("#1E293B"))
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvValor = TextView(ctx).apply {
                text = "%.1f / día".format(vel)
                textSize = 12f
                setTextColor(Color.parseColor("#475569"))
                setTypeface(null, Typeface.BOLD)
            }
            header.addView(tvNombre)
            header.addView(tvValor)

            val track = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (12 * d).toInt()
                ).apply { topMargin = (4 * d).toInt() }
                background = GradientDrawable().apply {
                    cornerRadius = 6 * d
                    setColor(Color.parseColor("#E2E8F0"))
                }
            }

            val barra = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, porcentaje)
                background = GradientDrawable().apply {
                    cornerRadius = 6 * d
                    setColor(Color.parseColor(colores[index % colores.size]))
                }
            }
            val espacioRestante = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f - porcentaje)
            }

            track.addView(barra)
            track.addView(espacioRestante)

            fila.addView(header)
            fila.addView(track)
            contenedorGrafica.addView(fila)
        }
    }

    private fun crearTarjetaProducto(s: SugerenciaCompra): View {
        val ctx = requireContext()
        val d = resources.displayMetrics.density
        val esAlta = s.prioridad_compra == "ALTA"

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            background = crearFondoTarjeta(Color.WHITE, Color.parseColor("#E2E8F0"), 14 * d)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (10 * d).toInt() }
        }

        val filaTop = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val tvNombre = TextView(ctx).apply {
            text = s.nombre ?: s.producto_id
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val badge = TextView(ctx).apply {
            text = if (esAlta) "ALTA" else "MEDIA"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (esAlta) Color.parseColor("#B91C1C") else Color.parseColor("#B45309"))
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
            background = GradientDrawable().apply {
                cornerRadius = 12 * d
                setColor(if (esAlta) Color.parseColor("#FEE2E2") else Color.parseColor("#FEF3C7"))
            }
        }
        filaTop.addView(tvNombre)
        filaTop.addView(badge)

        val diasTxt = s.dias_inventario_restante?.let { "%.1f días".format(it) } ?: "sin historial"
        val tvDetalles = TextView(ctx).apply {
            text = "Stock actual: ${s.stock_actual} pzas  ·  Alcanza: $diasTxt\n" +
                    "Proveedor: ${s.proveedor_sugerido ?: "Sin proveedor"}"
            textSize = 13f
            setTextColor(Color.parseColor("#475569"))
            setPadding(0, (6 * d).toInt(), 0, (10 * d).toInt())
        }

        val btnRestablecer = Button(ctx).apply {
            text = "🔄 Restablecer (+${s.piezas_sugeridas_pedido} pzas)"
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = 10 * d
                setColor(Color.parseColor("#1E3A8A"))
            }
            setOnClickListener {
                confirmarRestablecimiento(s, this, tvDetalles)
            }
        }

        card.addView(filaTop)
        card.addView(tvDetalles)
        card.addView(btnRestablecer)
        return card
    }

    private fun confirmarRestablecimiento(
        s: SugerenciaCompra,
        boton: Button,
        tvDetalles: TextView
    ) {
        val ctx = context ?: return
        val input = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(s.piezas_sugeridas_pedido.toString())
            setSelection(text.length)
        }

        AlertDialog.Builder(ctx)
            .setTitle("Restablecer ${s.nombre ?: s.producto_id}")
            .setMessage("Stock actual: ${s.stock_actual}\n¿Cuántas piezas deseas agregar al inventario?")
            .setView(input)
            .setPositiveButton("Restablecer") { _, _ ->
                val cantidad = input.text.toString().toIntOrNull() ?: 0
                if (cantidad <= 0) {
                    Toast.makeText(ctx, "Ingresa una cantidad mayor a 0", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                ejecutarRestablecimiento(s, cantidad, boton, tvDetalles)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun ejecutarRestablecimiento(
        s: SugerenciaCompra,
        cantidadAgregar: Int,
        boton: Button,
        tvDetalles: TextView
    ) {
        val ctx = context ?: return
        val codigoProducto = s.producto_id.trim()
        val authHeader = obtenerAuthHeader()

        if (codigoProducto.isEmpty()) {
            Toast.makeText(ctx, "El producto no tiene código válido", Toast.LENGTH_SHORT).show()
            return
        }
        if (authHeader.isEmpty()) {
            Toast.makeText(ctx, "Token de sesión no disponible", Toast.LENGTH_SHORT).show()
            return
        }

        boton.isEnabled = false
        boton.text = "Actualizando..."

        RetrofitClient.instance.obtenerTodosLosProductos(authHeader)
            .enqueue(object : Callback<List<Producto>> {
                override fun onResponse(call: Call<List<Producto>>, resp: Response<List<Producto>>) {
                    if (!isAdded || context == null) return
                    val lista = resp.body()
                    if (!resp.isSuccessful || lista == null) {
                        val err = resp.errorBody()?.string().orEmpty()
                        Log.e("PREDICCION_RESTOCK", "GET lista error ${resp.code()}: $err")
                        restaurarBotonError(boton, s, "Error ${resp.code()} al consultar productos")
                        return
                    }

                    val prod = lista.find {
                        it._id.equals(codigoProducto, ignoreCase = true) ||
                                (!s.nombre.isNullOrBlank() && it.nombre.equals(s.nombre, ignoreCase = true))
                    }

                    if (prod == null) {
                        restaurarBotonError(boton, s, "Producto no encontrado en inventario")
                        return
                    }

                    val nuevoStock = prod.inventario + cantidadAgregar
                    val fechaCreacionSegura: String = (prod.fecha_creacion as? String)
                        ?.takeIf { it.isNotBlank() } ?: "2026-01-01T00:00:00"
                    val creadoPorSeguro: String = (prod.creado_por as? String)
                        ?.takeIf { it.isNotBlank() } ?: "admin"

                    val prodActualizado = Producto(
                        _id = prod._id,
                        nombre = prod.nombre,
                        descripcion = prod.descripcion,
                        precio_compra = prod.precio_compra,
                        precio_venta = prod.precio_venta,
                        inventario = nuevoStock,
                        categoria_nombre = prod.categoria_nombre,
                        marca_nombre = prod.marca_nombre,
                        proveedor = prod.proveedor,
                        fecha_creacion = fechaCreacionSegura,
                        fecha_actualizacion = "2026-12-01T00:00:00",
                        creado_por = creadoPorSeguro,
                        activo = prod.activo,
                        tasa_iva = prod.tasa_iva
                    )

                    RetrofitClient.instance.actualizarProducto(authHeader, prod._id, prodActualizado)
                        .enqueue(object : Callback<CrudResponse> {
                            override fun onResponse(call: Call<CrudResponse>, r2: Response<CrudResponse>) {
                                if (!isAdded || context == null) return
                                if (r2.isSuccessful) {
                                    try {
                                        val d = resources.displayMetrics.density
                                        boton.text = "✅ Reabastecido (Stock: $nuevoStock)"
                                        boton.background = GradientDrawable().apply {
                                            cornerRadius = 10 * d
                                            setColor(Color.parseColor("#16A34A"))
                                        }
                                        tvDetalles.text = "Stock actualizado: $nuevoStock pzas (+$cantidadAgregar agregadas)"
                                        Toast.makeText(
                                            context,
                                            "Stock de ${prod.nombre} actualizado a $nuevoStock",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onInventarioActualizado?.invoke()
                                    } catch (e: Exception) {
                                        Log.e("PREDICCION_RESTOCK", "Error actualizando UI post-PUT", e)
                                    }
                                } else {
                                    val err = r2.errorBody()?.string().orEmpty()
                                    Log.e("PREDICCION_RESTOCK", "PUT error ${r2.code()}: $err")
                                    restaurarBotonError(boton, s, "Error ${r2.code()} al actualizar")
                                }
                            }

                            override fun onFailure(call: Call<CrudResponse>, t: Throwable) {
                                Log.e("PREDICCION_RESTOCK", "PUT failure", t)
                                if (isAdded && context != null) {
                                    restaurarBotonError(
                                        boton,
                                        s,
                                        "PUT: ${t.message ?: t::class.java.simpleName}"
                                    )
                                }
                            }
                        })
                }

                override fun onFailure(call: Call<List<Producto>>, t: Throwable) {
                    Log.e("PREDICCION_RESTOCK", "GET lista failure for id='$codigoProducto'", t)
                    if (isAdded && context != null) {
                        restaurarBotonError(
                            boton,
                            s,
                            "GET: ${t.message ?: t::class.java.simpleName}"
                        )
                    }
                }
            })
    }

    private fun restaurarBotonError(boton: Button, s: SugerenciaCompra, msg: String) {
        val ctx = context ?: return
        boton.isEnabled = true
        boton.text = "🔄 Restablecer (+${s.piezas_sugeridas_pedido} pzas)"
        Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
    }

    private fun mostrarEstadoVacio() {
        val ctx = context ?: return
        val tv = TextView(ctx).apply {
            text = "✅ Todo tu inventario está saludable.\nNo hay productos en riesgo de desabasto."
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#166534"))
            setPadding(24, 48, 24, 48)
        }
        contenedorTarjetas.addView(tv)
    }

    private fun crearFondoTarjeta(colorFondo: Int, colorBorde: Int, radioPx: Float) =
        GradientDrawable().apply {
            cornerRadius = radioPx
            setColor(colorFondo)
            setStroke((1 * resources.displayMetrics.density).toInt(), colorBorde)
        }
}