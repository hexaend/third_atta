package ru.hexaend

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import io.appmetrica.analytics.AppMetrica
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as WeatherApp
        val auth = app.auth
        setContent {
            var user by remember { mutableStateOf(auth?.currentUser) }
            DisposableEffect(auth) {
                val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
                auth?.addAuthStateListener(listener)
                onDispose { auth?.removeAuthStateListener(listener) }
            }
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF006B62),
                primaryContainer = Color(0xFFB9F4E6), background = Color(0xFFF4F9F8))) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
                        .padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("ГОРОД  /  ПОГОДА", color = MaterialTheme.colorScheme.primary, letterSpacing = 2.sp)
                        if (auth != null && user == null) Login(auth)
                        else {
                            Weather(app)
                            if (auth == null) Text("Гостевой режим · Firebase не настроен")
                            else TextButton(onClick = { auth.signOut() }) { Text("Выйти · ${user?.email}") }
                            if (!app.analytics) Text("AppMetrica отключена", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Login(auth: FirebaseAuth) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var register by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    Text(if (register) "Регистрация" else "Вход", style = MaterialTheme.typography.headlineLarge)
    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), enabled = !busy,
        label = { Text("Электронная почта") }, singleLine = true)
    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), enabled = !busy,
        label = { Text("Пароль от 6 символов") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
    Button(onClick = {
        busy = true
        error = ""
        val task = if (register) auth.createUserWithEmailAndPassword(email.trim(), password)
                   else auth.signInWithEmailAndPassword(email.trim(), password)
        task.addOnCompleteListener {
            busy = false
            if (!it.isSuccessful) error = if (register) "Проверьте почту, пароль и соединение. Возможно, аккаунт уже есть."
                else "Вход не выполнен. Проверьте почту, пароль и соединение."
        }
    }, Modifier.fillMaxWidth(), enabled = !busy && email.isNotBlank() && password.length >= 6) {
        Text(if (busy) "Подождите…" else if (register) "Создать аккаунт" else "Войти")
    }
    TextButton(onClick = { register = !register; error = "" }, enabled = !busy) {
        Text(if (register) "Уже есть аккаунт" else "Зарегистрироваться")
    }
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
}

@Composable
fun Weather(app: WeatherApp) {
    var query by remember { mutableStateOf("Воронеж") }
    var result by remember { mutableStateOf<Pair<City, Reading>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load(manual: Boolean) {
        busy = true
        result = null
        error = ""
        try {
            val city = weatherApi.search(query.trim()).results?.firstOrNull()
            if (city == null) {
                error = "Город не найден. Проверьте название."
                return
            }
            result = city to weatherApi.forecast(city.latitude, city.longitude).current
            if (manual && app.analytics) {
                AppMetrica.reportEvent("city_search", mapOf<String, Any>("city" to city.name, "country" to city.country.orEmpty()))
                AppMetrica.sendEventsBuffer()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Не удалось загрузить погоду. Проверьте соединение и повторите запрос."
        } finally {
            busy = false
        }
    }
    LaunchedEffect(Unit) { load(false) }
    Text("Погода сейчас", style = MaterialTheme.typography.headlineLarge)
    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), enabled = !busy,
        label = { Text("Город") }, singleLine = true)
    Button(onClick = { scope.launch { load(true) } }, Modifier.fillMaxWidth(),
        enabled = !busy && query.trim().length >= 2) { Text("Показать погоду") }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
    result?.let { (city, now) ->
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(listOfNotNull(city.name, city.country).joinToString(", "), fontSize = 21.sp)
                Text("${now.temperature_2m} °C", style = MaterialTheme.typography.displayLarge)
                Text("Ощущается как ${now.apparent_temperature} °C")
                HorizontalDivider()
                Text("Влажность    ${now.relative_humidity_2m} %")
                Text("Ветер    ${now.wind_speed_10m} м/с")
            }
        }
    }
    Text("Данные Open-Meteo", style = MaterialTheme.typography.bodySmall)
}
