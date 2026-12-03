package com.example.crudproductos

import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.core.content.FileProvider
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream

object ExcelReportHelper {

    fun guardarYAbrirDesdeBase64(
        context: Context,
        base64Data: String,
        nombreArchivo: String = "reporte_dona_chuy.xlsx"
    ): Result<File> {
        return runCatching {
            val limpio = if (base64Data.contains(",")) {
                base64Data.substringAfter(",")
            } else {
                base64Data
            }
            val bytes = Base64.decode(limpio.trim(), Base64.DEFAULT)
            guardarBytesYAbrir(context, bytes, nombreArchivo)
        }
    }

    fun guardarYAbrirDesdeBody(
        context: Context,
        body: ResponseBody,
        nombreArchivo: String = "reporte_dona_chuy.xlsx"
    ): Result<File> {
        return runCatching {
            val bytes = body.bytes()
            guardarBytesYAbrir(context, bytes, nombreArchivo)
        }
    }

    private fun guardarBytesYAbrir(
        context: Context,
        bytes: ByteArray,
        nombreArchivo: String
    ): File {
        val nombreLimpio = nombreArchivo
            .trim()
            .ifBlank { "reporte_dona_chuy.xlsx" }
            .let { if (it.endsWith(".xlsx", ignoreCase = true)) it else "$it.xlsx" }

        val carpeta = File(context.cacheDir, "reportes").apply { mkdirs() }
        val archivo = File(carpeta, nombreLimpio)
        FileOutputStream(archivo).use { it.write(bytes) }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            archivo
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(Intent.createChooser(intent, "Abrir archivo de Excel"))
        return archivo
    }
}