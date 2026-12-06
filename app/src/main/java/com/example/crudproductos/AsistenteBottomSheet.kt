
package com.example.crudproductos

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AsistenteBottomSheet : BottomSheetDialogFragment() {

    private var token = ""
    private lateinit var contenedorMensajes: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var etPregunta: EditText
    private lateinit var btnEnviar: Button
    private lateinit var progress: ProgressBar

    companion object {
        fun newInstance(tokenFormateado: String) =
            AsistenteBottomSheet().apply {
                arguments = Bundle().apply {
                    putString("TOKEN", tokenFormateado)
                }
            }
    }

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.dialog_asistente, container, false)
    }

    override fun onStart() {
        super.onStart()

        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }

        dialog?.window?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        token = arguments?.getString("TOKEN") ?: ""

        contenedorMensajes = view.findViewById(R.id.contenedorMensajes)
        scroll = view.findViewById(R.id.scrollChat)
        etPregunta = view.findViewById(R.id.etPregunta)
        btnEnviar = view.findViewById(R.id.btnEnviar)
        progress = view.findViewById(R.id.progressChat)

        val tvClima = view.findViewById<TextView>(R.id.tvClimaDivisas)
        val tvAvatar = view.findViewById<TextView>(R.id.tvAvatarHeader)
        val btnCerrar = view.findViewById<TextView>(R.id.btnCerrarChat)
        val contenedorSugerencias =
            view.findViewById<LinearLayout>(R.id.contenedorSugerencias)

        val d = resources.displayMetrics.density

        // Avatar
        tvAvatar.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#DBEAFE"))
        }

        // Fondo de clima
        tvClima.background = GradientDrawable().apply {
            cornerRadius = 12 * d
            setColor(Color.parseColor("#F1F5F9"))
        }

        // Fondo del campo de pregunta
        etPregunta.background = GradientDrawable().apply {
            cornerRadius = 22 * d
            setColor(Color.parseColor("#F1F5F9"))
            setStroke(
                (1 * d).toInt(),
                Color.parseColor("#CBD5E1")
            )
        }

        btnCerrar.setOnClickListener {
            dismiss()
        }

        // Bienvenida
        agregarBurbuja(
            "Hola, soy tu Agente Personal. Pregúntame por existencias, precios o sugerencias de venta.",
            esUsuario = false
        )


        val sugerencias = listOf(
            "¿Qué tiene poco stock?",
            "Excel de lo más vendido",
            "Excel de productos sin stock",
            "Excel de todo el inventario",
            "¿Cuántas Coca-Cola quedan?",
            "¿Qué recomiendas hoy?"
        )

        sugerencias.forEach { texto ->

            val chip = TextView(requireContext()).apply {
                text = texto
                textSize = 12f
                setTextColor(Color.parseColor("#1E3A8A"))

                setPadding(
                    (12 * d).toInt(),
                    (6 * d).toInt(),
                    (12 * d).toInt(),
                    (6 * d).toInt()
                )

                background = GradientDrawable().apply {
                    cornerRadius = 18 * d
                    setColor(Color.parseColor("#EFF6FF"))
                    setStroke(
                        (1 * d).toInt(),
                        Color.parseColor("#BFDBFE")
                    )
                }

                setOnClickListener {
                    etPregunta.setText(texto)
                    enviar()
                }
            }

            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = (8 * d).toInt()
            }

            contenedorSugerencias.addView(chip, lp)
        }

        // Clima y divisas
        RetrofitClient.instance.climaDivisas()
            .enqueue(object : Callback<ClimaDivisasResponse> {

                override fun onResponse(
                    call: Call<ClimaDivisasResponse>,
                    r: Response<ClimaDivisasResponse>
                ) {
                    if (!isAdded) return

                    val b = r.body()

                    if (r.isSuccessful && b != null) {

                        val temp = b.temperatura_celsius?.let {
                            "$it °C"
                        } ?: "--"

                        val usd = b.tipo_cambio_usd_mxn?.let {
                            "$%.2f MXN".format(it)
                        } ?: "--"

                        tvClima.text =
                            "📍 ${b.ubicacion ?: "Pachuca"} · 🌡 $temp · 💵 1 USD = $usd"
                    }
                }

                override fun onFailure(
                    call: Call<ClimaDivisasResponse>,
                    t: Throwable
                ) {
                    if (isAdded) {
                        tvClima.text = "Clima y divisas no disponibles"
                    }
                }
            })

        btnEnviar.setOnClickListener {
            enviar()
        }

        etPregunta.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                enviar()
                true
            } else {
                false
            }
        }
    }

    // ==========================================
    // ENVIAR PREGUNTA AL AGENTE
    // ==========================================

    private fun enviar() {

        val pregunta = etPregunta.text.toString().trim()

        if (pregunta.length < 2) return

        etPregunta.setText("")

        agregarBurbuja(
            pregunta,
            esUsuario = true
        )

        cargando(true)

        RetrofitClient.instance
            .chatAsistente(token, ChatRequest(pregunta))
            .enqueue(object : Callback<ChatResponse> {

                override fun onResponse(
                    call: Call<ChatResponse>,
                    r: Response<ChatResponse>
                ) {

                    if (!isAdded) return

                    cargando(false)

                    val body = r.body()

                    when {

                        // Respuesta correcta del agente
                        r.isSuccessful && body != null -> {

                            agregarBurbuja(
                                body.respuesta_agente,
                                esUsuario = false
                            )

                            // ==================================
                            // GENERAR Y ABRIR ARCHIVO EXCEL
                            // ==================================

                            val excel = body.excel_base64

                            if (!excel.isNullOrBlank()) {

                                val nombreArchivo =
                                    body.nombre_archivo
                                        ?: "inventario_dona_chuy.xlsx"

                                agregarBurbuja(
                                    "Preparando tu archivo Excel...",
                                    esUsuario = false
                                )

                                val resultado =
                                    ExcelReportHelper.guardarYAbrirDesdeBase64(
                                        requireContext(),
                                        excel,
                                        nombreArchivo
                                    )

                                resultado.onSuccess { archivo ->

                                    agregarBurbuja(
                                        "¡Tu Excel se generó correctamente! " +
                                                "Archivo: ${archivo.name}. " +
                                                "Se abrirá el selector de aplicaciones para visualizarlo.",
                                        esUsuario = false
                                    )

                                }

                                resultado.onFailure { error ->

                                    agregarBurbuja(
                                        "El agente generó el Excel, pero no se pudo guardar o abrir. " +
                                                "Error: ${error.message ?: "Error desconocido"}",
                                        esUsuario = false,
                                        esAviso = true
                                    )
                                }
                            }
                        }

                        r.code() == 401 -> {

                            agregarBurbuja(
                                "Tu sesión expiró. Cierra sesión y vuelve a entrar.",
                                esUsuario = false,
                                esAviso = true
                            )
                        }

                        r.code() == 503 -> {

                            agregarBurbuja(
                                "El agente aún no está configurado en el servidor.",
                                esUsuario = false,
                                esAviso = true
                            )
                        }

                        else -> {

                            agregarBurbuja(
                                "El agente no pudo responder (código ${r.code()}). Intenta de nuevo.",
                                esUsuario = false,
                                esAviso = true
                            )
                        }
                    }
                }

                override fun onFailure(
                    call: Call<ChatResponse>,
                    t: Throwable
                ) {

                    if (!isAdded) return

                    cargando(false)

                    agregarBurbuja(
                        "Sin conexión con el servidor. Si estaba dormido, intenta de nuevo en unos segundos.",
                        esUsuario = false,
                        esAviso = true
                    )
                }
            })
    }

    // ==========================================
    // INDICADOR DE CARGA
    // ==========================================

    private fun cargando(si: Boolean) {

        progress.visibility =
            if (si) View.VISIBLE else View.GONE

        btnEnviar.isEnabled = !si
    }

    // ==========================================
    // MOSTRAR MENSAJES DEL CHAT
    // ==========================================

    private fun agregarBurbuja(
        texto: String,
        esUsuario: Boolean,
        esAviso: Boolean = false
    ) {

        val d = resources.displayMetrics.density

        val maxWidthPx =
            (resources.displayMetrics.widthPixels * 0.75f).toInt()

        val tv = TextView(requireContext()).apply {

            text = texto
            textSize = 14.5f
            maxWidth = maxWidthPx
            setTextIsSelectable(true)

            setPadding(
                (14 * d).toInt(),
                (10 * d).toInt(),
                (14 * d).toInt(),
                (10 * d).toInt()
            )

            when {

                // Mensaje del usuario
                esUsuario -> {

                    setTextColor(Color.WHITE)

                    background = GradientDrawable().apply {

                        setColor(Color.parseColor("#1E3A8A"))

                        cornerRadii = floatArrayOf(
                            16 * d, 16 * d,
                            16 * d, 16 * d,
                            4 * d, 4 * d,
                            16 * d, 16 * d
                        )
                    }
                }

                // Mensaje de advertencia
                esAviso -> {

                    setTextColor(Color.parseColor("#92400E"))

                    background = GradientDrawable().apply {

                        setColor(Color.parseColor("#FEF3C7"))

                        setStroke(
                            (1 * d).toInt(),
                            Color.parseColor("#FCD34D")
                        )

                        cornerRadius = 14 * d
                    }
                }

                // Mensaje del agente
                else -> {

                    setTextColor(Color.parseColor("#0F172A"))

                    background = GradientDrawable().apply {

                        setColor(Color.WHITE)

                        setStroke(
                            (1 * d).toInt(),
                            Color.parseColor("#E2E8F0")
                        )

                        cornerRadii = floatArrayOf(
                            16 * d, 16 * d,
                            16 * d, 16 * d,
                            16 * d, 16 * d,
                            4 * d, 4 * d
                        )
                    }
                }
            }
        }

        val fila = LinearLayout(requireContext()).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity =
                if (esUsuario) Gravity.END
                else Gravity.START

            addView(tv)
        }

        val paramsFila = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {

            bottomMargin = (8 * d).toInt()
        }

        contenedorMensajes.addView(fila, paramsFila)

        scroll.post {
            scroll.fullScroll(View.FOCUS_DOWN)
        }
    }
}
