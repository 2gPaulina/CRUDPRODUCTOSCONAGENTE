package com.example.crudproductos

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/** Copilot POS: chat con el agente de IA (Gemini + RAG) + clima y tipo de cambio (APIs externas). */
class AsistenteBottomSheet : BottomSheetDialogFragment() {

    private var token = ""
    private lateinit var tvChat: TextView
    private lateinit var scroll: ScrollView
    private lateinit var etPregunta: EditText
    private lateinit var btnEnviar: Button
    private lateinit var progress: ProgressBar

    companion object {
        fun newInstance(tokenFormateado: String) = AsistenteBottomSheet().apply {
            arguments = Bundle().apply { putString("TOKEN", tokenFormateado) }
        }
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View =
        i.inflate(R.layout.dialog_asistente, c, false)

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
        dialog?.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        token = arguments?.getString("TOKEN") ?: ""
        tvChat = view.findViewById(R.id.tvChat)
        scroll = view.findViewById(R.id.scrollChat)
        etPregunta = view.findViewById(R.id.etPregunta)
        btnEnviar = view.findViewById(R.id.btnEnviar)
        progress = view.findViewById(R.id.progressChat)
        val tvClima = view.findViewById<TextView>(R.id.tvClimaDivisas)

        agregar("🤖 Hola, soy el Copilot de Doña Chuy. Pregúntame por existencias, precios o qué sugerir al cliente.")

        // Servicios REST externos: Open-Meteo + ExchangeRate-API (vía nuestro backend)
        RetrofitClient.instance.climaDivisas().enqueue(object : Callback<ClimaDivisasResponse> {
            override fun onResponse(call: Call<ClimaDivisasResponse>, r: Response<ClimaDivisasResponse>) {
                if (!isAdded) return
                val b = r.body()
                if (r.isSuccessful && b != null) {
                    val temp = b.temperatura_celsius?.let { "$it °C" } ?: "--"
                    val usd = b.tipo_cambio_usd_mxn?.let { "$%.2f MXN".format(it) } ?: "--"
                    tvClima.text = "📍 ${b.ubicacion ?: "Pachuca"}  ·  🌡 $temp  ·  💵 1 USD = $usd"
                }
            }
            override fun onFailure(call: Call<ClimaDivisasResponse>, t: Throwable) {
                if (isAdded) tvClima.text = "Clima/divisas no disponibles"
            }
        })

        btnEnviar.setOnClickListener { enviar() }
        etPregunta.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { enviar(); true } else false
        }
    }

    private fun enviar() {
        val pregunta = etPregunta.text.toString().trim()
        if (pregunta.length < 2) return
        etPregunta.setText("")
        agregar("🧑 Tú: $pregunta")
        cargando(true)

        RetrofitClient.instance.chatAsistente(token, ChatRequest(pregunta))
            .enqueue(object : Callback<ChatResponse> {
                override fun onResponse(call: Call<ChatResponse>, r: Response<ChatResponse>) {
                    if (!isAdded) return
                    cargando(false)
                    val body = r.body()
                    when {
                        r.isSuccessful && body != null -> agregar("🤖 ${body.respuesta_agente}")
                        r.code() == 401 -> agregar("⚠️ Tu sesión expiró. Cierra sesión y vuelve a entrar.")
                        r.code() == 503 -> agregar("⚠️ El agente aún no está configurado en el servidor.")
                        else -> agregar("⚠️ El agente no pudo responder (código ${r.code()}). Intenta de nuevo.")
                    }
                }
                override fun onFailure(call: Call<ChatResponse>, t: Throwable) {
                    if (!isAdded) return
                    cargando(false)
                    agregar("⚠️ Sin conexión con el servidor. Si estaba dormido, intenta de nuevo en unos segundos.")
                }
            })
    }

    private fun cargando(si: Boolean) {
        progress.visibility = if (si) View.VISIBLE else View.GONE
        btnEnviar.isEnabled = !si
    }

    private fun agregar(texto: String) {
        tvChat.append(if (tvChat.text.isEmpty()) texto else "\n\n$texto")
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }
}
