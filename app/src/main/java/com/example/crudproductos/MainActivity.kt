package com.example.crudproductos

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private var tokenJwtGuardado: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Inicializar Firebase Auth
        auth = FirebaseAuth.getInstance()

        val etCorreo = findViewById<EditText>(R.id.etCorreo)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {

            val correo = etCorreo.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (correo.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                    this,
                    "Por favor llena todos los campos",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            // 1. Autenticar con Firebase
            auth.signInWithEmailAndPassword(correo, password)
                .addOnCompleteListener(this) { task ->

                    if (task.isSuccessful) {

                        Toast.makeText(
                            this,
                            "Bienvenido",
                            Toast.LENGTH_SHORT
                        ).show()

                        // 2. Obtener el usuario autenticado
                        val usuarioFirebase = auth.currentUser

                        if (usuarioFirebase == null) {
                            Toast.makeText(
                                this,
                                "No existe usuario",
                                Toast.LENGTH_LONG
                            ).show()
                            return@addOnCompleteListener
                        }

                        // 3. Obtener el ID Token real de Firebase
                        usuarioFirebase.getIdToken(true)
                            .addOnSuccessListener { resultado ->

                                val firebaseToken = resultado.token

                                if (firebaseToken.isNullOrEmpty()) {
                                    Toast.makeText(
                                        this,
                                        "Intente de nuevo",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@addOnSuccessListener
                                }

                                // 4. Enviar únicamente firebase_token a FastAPI
                                intercambiarTokenConFastAPI(firebaseToken)
                            }
                            .addOnFailureListener {

                                Toast.makeText(
                                    this@LoginActivity,
                                    "No fue posible iniciar sesión. Inténtalo nuevamente.",
                                    Toast.LENGTH_LONG
                                ).show()

                            }

                    } else {

                        // Avisar al servidor solo si fue error de credenciales (no de red)
                        val error = task.exception
                        if (error is FirebaseAuthInvalidCredentialsException || error is FirebaseAuthInvalidUserException) {
                            val motivo = if (error is FirebaseAuthInvalidUserException && error.errorCode == "ERROR_USER_DISABLED")
                                "user-disabled" else "credenciales_incorrectas"
                            reportarIntentoFallido(correo, motivo)
                        }

                        Toast.makeText(
                            this,
                            "No fue posible iniciar sesión. Verifica tus credenciales e inténtalo nuevamente.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }
    }

    private fun reportarIntentoFallido(correo: String, motivo: String) {
        RetrofitClient.instance.reportarIntentoFallido(IntentoFallidoRequest(correo, motivo))
            .enqueue(object : Callback<Void> {
                override fun onResponse(call: Call<Void>, response: Response<Void>) {}
                override fun onFailure(call: Call<Void>, t: Throwable) {}
            })
    }

    private fun intercambiarTokenConFastAPI(firebaseToken: String) {

        val requestData = LoginRequest(
            firebase_token = firebaseToken
        )

        RetrofitClient.instance.loginUsuario(requestData)
            .enqueue(object : Callback<LoginResponse> {

                override fun onResponse(
                    call: Call<LoginResponse>,
                    response: Response<LoginResponse>
                ) {

                    if (response.isSuccessful && response.body() != null) {

                        val loginResponse = response.body()!!

                        // 5. Guardar JWT generado por FastAPI
                        tokenJwtGuardado = loginResponse.token_jwt

                        val rolUsuario = loginResponse.usuario.rol
                            .lowercase()
                            .trim()

                        val prefs = getSharedPreferences(
                            "MisPreferencias",
                            Context.MODE_PRIVATE
                        )

                        prefs.edit()
                            .putString("TOKEN", tokenJwtGuardado)
                            .apply()

                        Toast.makeText(
                            this@LoginActivity,
                            "Rol: $rolUsuario",
                            Toast.LENGTH_LONG
                        ).show()

                        // 6. Navegación según el rol
                        val intent: Intent = when (rolUsuario) {

                            "empleado", "usuario" -> {
                                Intent(
                                    this@LoginActivity,
                                    Usuario::class.java
                                )
                            }

                            "admin", "encargado" -> {
                                Intent(
                                    this@LoginActivity,
                                    ProductosActivity::class.java
                                )
                            }

                            else -> {
                                Intent(
                                    this@LoginActivity,
                                    Usuario::class.java
                                )
                            }
                        }

                        intent.putExtra("TOKEN_JWT", tokenJwtGuardado)

                        startActivity(intent)
                        finish()

                    } else {

                        Toast.makeText(
                            this@LoginActivity,
                            "No fue posible iniciar sesión. Verifica tus credenciales e inténtalo nuevamente.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onFailure(
                    call: Call<LoginResponse>,
                    t: Throwable
                ) {
                    Toast.makeText(
                        this@LoginActivity,
                        "No fue posible conectar con el servicio. Inténtalo más tarde.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }
}
