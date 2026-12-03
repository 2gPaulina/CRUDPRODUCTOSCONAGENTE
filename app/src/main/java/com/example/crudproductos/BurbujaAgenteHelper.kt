package com.example.crudproductos

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.abs

object BurbujaAgenteHelper {

    @SuppressLint("ClickableViewAccessibility")
    fun adjuntar(activity: AppCompatActivity, tokenFormateado: String) {
        val rootView = activity.findViewById<ViewGroup>(android.R.id.content)

        // Evita duplicar la burbuja si ya existe
        if (rootView.findViewWithTag<View>("BURBUJA_AGENTE_IA") != null) return

        val density = activity.resources.displayMetrics.density
        val sizePx = (62 * density).toInt()
        val marginPx = (16 * density).toInt()

        // Contenedor circular de la burbuja
        val burbuja = FrameLayout(activity).apply {
            tag = "BURBUJA_AGENTE_IA"
            elevation = 14 * density
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1E3A8A")) // Azul moderno
                setStroke((2 * density).toInt(), Color.parseColor("#93C5FD"))
            }
        }

        // Ícono del bot
        val icono = TextView(activity).apply {
            text = "🤖"
            textSize = 26f
            gravity = Gravity.CENTER
        }
        burbuja.addView(
            icono,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Punto verde de "En línea"
        val indicadorSize = (14 * density).toInt()
        val indicadorOnline = View(activity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#22C55E"))
                setStroke((2 * density).toInt(), Color.WHITE)
            }
        }
        val paramsIndicador = FrameLayout.LayoutParams(indicadorSize, indicadorSize).apply {
            gravity = Gravity.TOP or Gravity.END
            topMargin = (2 * density).toInt()
            marginEnd = (2 * density).toInt()
        }
        burbuja.addView(indicadorOnline, paramsIndicador)

        // Posición inicial (abajo a la derecha)
        val paramsBurbuja = FrameLayout.LayoutParams(sizePx, sizePx).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            bottomMargin = (96 * density).toInt()
            marginEnd = marginPx
        }
        rootView.addView(burbuja, paramsBurbuja)

        // Lógica de arrastre + toque (click)
        var dX = 0f
        var dY = 0f
        var inicioX = 0f
        var inicioY = 0f
        var esArrastre = false

        burbuja.setOnTouchListener { v, event ->
            val parentWidth = rootView.width.toFloat()
            val parentHeight = rootView.height.toFloat()

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dX = v.x - event.rawX
                    dY = v.y - event.rawY
                    inicioX = event.rawX
                    inicioY = event.rawY
                    esArrastre = false
                    v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(100).start()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val deltaX = abs(event.rawX - inicioX)
                    val deltaY = abs(event.rawY - inicioY)
                    if (deltaX > 12 || deltaY > 12) {
                        esArrastre = true
                    }

                    // Mantiene la burbuja dentro de los límites de la pantalla
                    val nuevoX = (event.rawX + dX).coerceIn(
                        marginPx.toFloat(),
                        (parentWidth - v.width - marginPx).coerceAtLeast(marginPx.toFloat())
                    )
                    val nuevoY = (event.rawY + dY).coerceIn(
                        (marginPx * 2).toFloat(),
                        (parentHeight - v.height - marginPx).coerceAtLeast(marginPx.toFloat())
                    )

                    v.x = nuevoX
                    v.y = nuevoY
                    true
                }

                MotionEvent.ACTION_UP -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(100).start()

                    if (!esArrastre) {
                        // Fue un toque: abre el chat del Copilot
                        AsistenteBottomSheet.newInstance(tokenFormateado)
                            .show(activity.supportFragmentManager, "asistente")
                    } else {
                        // Fue arrastre: se pega suavemente al borde izquierdo o derecho
                        val centroBurbuja = v.x + v.width / 2f
                        val destinoX = if (centroBurbuja < parentWidth / 2f) {
                            marginPx.toFloat()
                        } else {
                            parentWidth - v.width - marginPx
                        }
                        v.animate().x(destinoX).setDuration(180).start()
                    }
                    true
                }

                else -> false
            }
        }
    }
}