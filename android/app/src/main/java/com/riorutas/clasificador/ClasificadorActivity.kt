package com.riorutas.clasificador

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ClasificadorActivity : Activity() {
    private var foto: Bitmap? = null
    private var imageView: ImageView? = null
    private var resultView: TextView? = null
    private var classifyButton: Button? = null
    private val httpClient = OkHttpClient()
    private var interpreter: Interpreter? = null
    private var labels: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cargarModeloLocal()
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(32,32,32,32)
        }
        val image = ImageView(this)
        imageView = image
        val result = TextView(this)
        resultView = result
        val pick = Button(this).apply { text = "Elegir foto" }
        val classify = Button(this).apply { text = "Clasificar y guardar en API" }
        classifyButton = classify
        pick.setOnClickListener { startActivityForResult(Intent(Intent.ACTION_PICK).apply { type = "image/*" }, 100) }
        classify.setOnClickListener {
            if (foto == null) Toast.makeText(this, "Elige una foto primero", Toast.LENGTH_SHORT).show()
            else {
                val localModel = interpreter
                if (localModel != null) {
                    try {
                        val (nombre, confianza) = clasificarLocal(localModel, foto!!)
                        resultView?.text = "$nombre · ${"%.1f".format(confianza)} % (modelo local)"
                        guardarPrediccion(nombre, confianza)
                    } catch (e: IllegalArgumentException) {
                        resultView?.text = "No se pudo ejecutar el modelo: ${e.message}"
                    }
                } else {
                    try {
                        enviar(imageToFile())
                    } catch (e: java.io.IOException) {
                        resultView?.text = "No se pudo preparar la foto: ${e.message}"
                    }
                }
            }
        }
        layout.addView(pick)
        layout.addView(image, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        layout.addView(classify)
        layout.addView(result)
        setContentView(layout)
        result.text = if (interpreter == null) {
            "Modelo TFLite no instalado. La API clasificará la foto."
        } else {
            "Modelo TFLite local listo."
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            val uri = data?.data
            if (uri == null) {
                resultView?.text = "No se pudo leer la foto seleccionada."
                return
            }
            try {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                    ?: throw java.io.IOException("No se pudo abrir la imagen.")
                options.inSampleSize = calculateInSampleSize(options, 1600, 1600)
                options.inJustDecodeBounds = false
                foto = contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                } ?: throw java.io.IOException("El archivo no contiene una imagen compatible.")
                imageView?.setImageBitmap(foto)
                resultView?.text = "Foto lista para clasificar."
            } catch (e: java.io.IOException) {
                foto = null
                resultView?.text = "No se pudo abrir la foto: ${e.message}"
            }
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, maxWidth: Int, maxHeight: Int): Int {
        var sampleSize = 1
        while (options.outWidth / sampleSize > maxWidth || options.outHeight / sampleSize > maxHeight) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun cargarModeloLocal() {
        try {
            val modelBytes = assets.open("model.tflite").use { it.readBytes() }
            val modelBuffer = ByteBuffer.allocateDirect(modelBytes.size).order(ByteOrder.nativeOrder())
            modelBuffer.put(modelBytes).rewind()
            labels = assets.open("labels.txt").bufferedReader().useLines { lines ->
                lines.map(String::trim).filter(String::isNotEmpty).toList()
            }
            if (labels.isEmpty()) throw java.io.IOException("labels.txt no contiene clases.")
            interpreter = Interpreter(modelBuffer)
            if (interpreter?.getOutputTensor(0)?.shape()?.lastOrNull() != labels.size) {
                interpreter?.close()
                interpreter = null
                throw java.io.IOException("Las etiquetas no coinciden con la salida del modelo.")
            }
        } catch (e: java.io.IOException) {
            resultView?.text = "Modelo local no instalado; se usará la clasificación de la API."
        } catch (e: IllegalArgumentException) {
            resultView?.text = "El modelo TFLite no es compatible: ${e.message}"
        }
    }

    private fun clasificarLocal(model: Interpreter, bitmap: Bitmap): Pair<String, Float> {
        val resized = Bitmap.createScaledBitmap(bitmap, 224, 224, true)
        val input = ByteBuffer.allocateDirect(1 * 224 * 224 * 3 * 4).order(ByteOrder.nativeOrder())
        for (y in 0 until 224) {
            for (x in 0 until 224) {
                val pixel = resized.getPixel(x, y)
                input.putFloat(((pixel shr 16 and 0xFF) - 127.5f) / 127.5f)
                input.putFloat(((pixel shr 8 and 0xFF) - 127.5f) / 127.5f)
                input.putFloat(((pixel and 0xFF) - 127.5f) / 127.5f)
            }
        }
        input.rewind()
        val probabilities = Array(1) { FloatArray(labels.size) }
        model.run(input, probabilities)
        val best = probabilities[0].indices.maxByOrNull { probabilities[0][it] }
            ?: throw IllegalArgumentException("El modelo no devolvió resultados.")
        return labels[best] to probabilities[0][best] * 100f
    }

    private fun imageToFile(): File {
        val file = File(cacheDir, "foto.jpg")
        val bitmap = foto ?: throw IllegalStateException("Elige una foto primero.")
        FileOutputStream(file).use {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) {
                throw java.io.IOException("No se pudo preparar la foto.")
            }
        }
        return file
    }

    private fun enviar(file: File) {
        resultView?.text = "Clasificando..."
        classifyButton?.isEnabled = false
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("foto", "foto.jpg", file.asRequestBody("image/jpeg".toMediaType()))
            .addFormDataPart("origen", "android").build()
        val request = Request.Builder().url("http://10.0.2.2:8000/api/clasificaciones/").post(body).build()
        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: java.io.IOException) {
                runOnUiThread {
                    classifyButton?.isEnabled = true
                    resultView?.text = "Error de conexión: ${e.message ?: "verifica la API y la red"}"
                }
            }
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val content = it.body?.string().orEmpty()
                    runOnUiThread {
                        classifyButton?.isEnabled = true
                        try {
                            if (!it.isSuccessful) {
                                resultView?.text = "Error del servidor (${it.code}): $content"
                            } else {
                                val json = JSONObject(content)
                                resultView?.text = "${json.getString("nombre")} · ${json.getDouble("confianza")} %"
                            }
                        } catch (e: org.json.JSONException) {
                            resultView?.text = "La API respondió con datos inesperados."
                        }
                    }
                }
            }
        })
    }

    private fun guardarPrediccion(nombre: String, confianza: Float) {
        val payload = JSONObject()
            .put("nombre", nombre)
            .put("confianza", confianza.toDouble())
            .put("origen", "android")
            .toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("http://10.0.2.2:8000/api/clasificaciones/")
            .post(payload)
            .build()
        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: java.io.IOException) {
                runOnUiThread { resultView?.text = "Clasificado localmente; no se guardó en la API: ${e.message}" }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val content = it.body?.string().orEmpty()
                    runOnUiThread {
                        if (!it.isSuccessful) resultView?.text = "Clasificado localmente; error al guardar (${it.code}): $content"
                        else resultView?.append(" · guardado en historial")
                    }
                }
            }
        })
    }

    override fun onDestroy() {
        interpreter?.close()
        super.onDestroy()
    }
}
