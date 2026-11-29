package com.culturamaster.app

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val Night = Color(0xFF090E1B)
private val Panel = Color(0xFF141D30)
private val Panel2 = Color(0xFF1B2940)
private val Gold = Color(0xFFE5B95C)
private val Cream = Color(0xFFF5F0E5)
private val Muted = Color(0xFF9AA8BC)
private val Teal = Color(0xFF57C7B5)
private val CorrectGreen = Color(0xFF17483F)
private val WrongRed = Color(0xFF592D36)

data class QuizQuestion(
    val id: String,
    val question: String,
    val category: String,
    val subcategory: String,
    val difficulty: String,
    val options: List<String>,
    val correctIndex: Int,
    val correctAnswer: String,
    val explanation: String
)

private data class ProfessorPhrase(val id: String, val text: String)
private data class ProfessorQuestionContext(
    val question: String,
    val category: String,
    val subcategory: String,
    val correctAnswer: String,
    val learningFact: String,
    val semanticProfile: String,
    val responseVariants: Map<String, List<ProfessorPhrase>>
)

private data class ProfessorBank(
    val events: Map<String, List<ProfessorPhrase>>,
    val finalResults: Map<String, List<ProfessorPhrase>>,
    val questionTemplates: Map<String, List<ProfessorPhrase>>,
    val semanticProfiles: Map<String, Map<String, List<ProfessorPhrase>>>,
    val questionContexts: Map<String, ProfessorQuestionContext>
)

private fun readPhrases(array: JSONArray?): List<ProfessorPhrase> {
    if (array == null) return emptyList()
    return (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val text = item.optString("text").trim()
        if (text.isBlank()) null else ProfessorPhrase(item.optString("id"), text)
    }
}

private fun readPhraseMap(obj: JSONObject?): Map<String, List<ProfessorPhrase>> {
    if (obj == null) return emptyMap()
    val result = mutableMapOf<String, List<ProfessorPhrase>>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        result[key] = readPhrases(obj.optJSONArray(key))
    }
    return result
}

private fun loadProfessorBank(activity: ComponentActivity): ProfessorBank {
    val text = activity.assets.open("professor/CULTURA_MASTER_PROFESOR_LOTE_01_V2.json")
        .bufferedReader(Charsets.UTF_8).use { it.readText() }
    val root = JSONObject(text)
    val events = readPhraseMap(root.optJSONObject("events"))
    val finalResults = readPhraseMap(root.optJSONObject("final_results"))
    val questionTemplates = readPhraseMap(root.optJSONObject("question_context_templates"))

    val profiles = mutableMapOf<String, Map<String, List<ProfessorPhrase>>>()
    val profileJson = root.optJSONObject("semantic_profiles") ?: JSONObject()
    val profileKeys = profileJson.keys()
    while (profileKeys.hasNext()) {
        val key = profileKeys.next()
        profiles[key] = readPhraseMap(profileJson.optJSONObject(key))
    }

    val contexts = mutableMapOf<String, ProfessorQuestionContext>()
    val contextJson = root.optJSONObject("question_contexts") ?: JSONObject()
    val contextKeys = contextJson.keys()
    while (contextKeys.hasNext()) {
        val id = contextKeys.next()
        val item = contextJson.optJSONObject(id) ?: continue
        contexts[id] = ProfessorQuestionContext(
            question = item.optString("question"),
            category = item.optString("category"),
            subcategory = item.optString("subcategory"),
            correctAnswer = item.optString("correct_answer"),
            learningFact = item.optString("learning_fact"),
            semanticProfile = item.optString("semantic_profile"),
            responseVariants = readPhraseMap(item.optJSONObject("response_variants"))
        )
    }
    require(events.isNotEmpty() && contexts.isNotEmpty()) {
        "El banco del profesor está vacío o tiene una estructura no válida."
    }
    return ProfessorBank(events, finalResults, questionTemplates, profiles, contexts)
}

private fun loadQuestionBank(activity: ComponentActivity): List<QuizQuestion> {
    val jsonText = activity.assets.open("questions/CULTURA_MASTER_LOTE_01.json")
        .bufferedReader(Charsets.UTF_8).use { it.readText() }
    val root = JSONObject(jsonText)
    val array = root.getJSONArray("questions")
    val result = ArrayList<QuizQuestion>(array.length())
    for (i in 0 until array.length()) {
        val item = array.getJSONObject(i)
        val optionsJson = item.getJSONArray("options")
        val options = (0 until optionsJson.length()).map { optionsJson.getString(it) }
        val correctIndex = item.getInt("correct_option_index")
        require(options.size == 4) { "La pregunta ${item.optString("id")} no tiene cuatro opciones." }
        require(correctIndex in options.indices) { "Índice correcto inválido en ${item.optString("id")}." }
        require(options[correctIndex] == item.getString("correct_answer")) {
            "La respuesta correcta no coincide en ${item.optString("id")}."
        }
        result.add(
            QuizQuestion(
                id = item.getString("id"), question = item.getString("question"),
                category = item.getString("category"), subcategory = item.optString("subcategory"),
                difficulty = item.optString("difficulty"), options = options,
                correctIndex = correctIndex, correctAnswer = item.getString("correct_answer"),
                explanation = item.optString("explanation")
            )
        )
    }
    require(result.size == root.getInt("question_count")) {
        "El banco declara ${root.getInt("question_count")} preguntas, pero contiene ${result.size}."
    }
    return result
}

/** Motor local: usa primero el contexto exacto de la pregunta y rota frases para evitar repeticiones. */
private class ProfessorEngine(context: Context, private val bank: ProfessorBank) {
    private val prefs = context.getSharedPreferences("professor_memory_v1", Context.MODE_PRIVATE)

    private fun phrase(group: String, list: List<ProfessorPhrase>): String {
        if (list.isEmpty()) return ""
        val previous = prefs.getString("last_$group", "")
        val available = list.filter { it.id != previous }.ifEmpty { list }
        val chosen = available.random()
        prefs.edit().putString("last_$group", chosen.id).apply()
        return chosen.text
    }

    private fun fill(template: String, values: Map<String, String>): String {
        var result = template
        values.forEach { (key, value) -> result = result.replace("{$key}", value) }
        return result.replace(Regex("\\s{2,}"), " ").trim()
    }

    private fun values(q: QuizQuestion, selected: String = "", seconds: Double = 0.0,
                       streak: Int = 0, errors: Int = 0, correctCount: Int = 0, total: Int = 0,
                       weakCategory: String = ""): Map<String, String> {
        val context = bank.questionContexts[q.id]
        return mapOf(
            "selected" to selected, "correct" to q.correctAnswer,
            "category" to q.category, "subcategory" to q.subcategory,
            "difficulty" to q.difficulty, "question" to (context?.question?.takeIf { it.isNotBlank() } ?: q.question),
            "focus" to (context?.semanticProfile ?: ""), "explanation" to (context?.learningFact?.takeIf { it.isNotBlank() } ?: q.explanation),
            "streak" to streak.toString(), "errors" to errors.toString(),
            "correct_count" to correctCount.toString(), "total" to total.toString(),
            "seconds" to String.format(java.util.Locale.US, "%.1f", seconds),
            "weak_category" to weakCategory, "same_mistake_count" to "1", "missed_question" to q.question
        )
    }


    fun answer(q: QuizQuestion, selectedIndex: Int, seconds: Double, wrongStreak: Int,
               correctStreak: Int, previousWrong: Boolean): String {
        val isCorrect = selectedIndex == q.correctIndex
        val selected = q.options.getOrElse(selectedIndex) { "" }
        val context = bank.questionContexts[q.id]
        val profile = context?.semanticProfile?.let { bank.semanticProfiles[it] }.orEmpty()
        val vars = values(q, selected, seconds, correctStreak, wrongStreak)

        val responseType = when {
            !isCorrect && previousWrong -> "revisit"
            isCorrect -> "correct"
            else -> "wrong"
        }
        val personalVariants = context?.responseVariants?.get(responseType).orEmpty()
        val contextualFallback = when {
            isCorrect -> profile["correct"].orEmpty().ifEmpty { bank.questionTemplates["correct"].orEmpty() }
            else -> profile["wrong"].orEmpty().ifEmpty { bank.questionTemplates["wrong"].orEmpty() }
        }
        val selectedTemplate = if (personalVariants.isNotEmpty()) {
            phrase("question_${q.id}_$responseType", personalVariants)
        } else {
            phrase("context_${q.id}_$responseType", contextualFallback)
        }
        val personalMessage = fill(selectedTemplate, vars)

        // Las reacciones especiales se añaden a la respuesta específica de esta pregunta.
        val eventKey = when {
            !isCorrect && previousWrong -> "repeat_mistake"
            !isCorrect && wrongStreak >= 4 -> "error_4plus"
            !isCorrect && wrongStreak == 3 -> "error_3"
            !isCorrect && wrongStreak == 2 -> "error_2"
            isCorrect && wrongStreak > 0 -> "recovery"
            isCorrect && correctStreak >= 10 -> "streak_10"
            isCorrect && correctStreak >= 5 -> "perfect_streak"
            isCorrect && correctStreak >= 3 -> "streak"
            !isCorrect && seconds <= 4.0 -> "fast_wrong"
            !isCorrect && seconds >= 18.0 -> "slow_wrong"
            isCorrect && seconds <= 4.0 -> "fast_correct"
            isCorrect && seconds >= 18.0 -> "slow_correct"
            else -> ""
        }
        val eventList = bank.events[eventKey].orEmpty()
        val eventMessage = if (eventKey.isNotBlank() && eventList.isNotEmpty()) {
            fill(phrase("event_$eventKey", eventList), vars)
        } else ""
        val combined = if (eventMessage.isNotBlank()) "$personalMessage\n\n$eventMessage" else personalMessage
        val fact = context?.learningFact?.takeIf { it.isNotBlank() } ?: q.explanation
        return if (!isCorrect && fact.isNotBlank() && !combined.contains(fact)) {
            "$combined\n\nDato: $fact"
        } else combined
    }

    fun finalResult(correctCount: Int, total: Int): String {
        val key = when {
            correctCount == 0 -> "zero"
            correctCount == total -> "perfect"
            correctCount * 100 / total >= 70 -> "high"
            correctCount * 100 / total >= 40 -> "medium"
            else -> "low"
        }
        val template = phrase("final_$key", bank.finalResults[key].orEmpty())
        return fill(template, mapOf("correct_count" to correctCount.toString(), "total" to total.toString(),
            "streak" to correctCount.toString(), "errors" to (total - correctCount).toString()))
    }

    fun rememberWrong(questionId: String) {
        val previous = prefs.getStringSet("wrong_question_ids", emptySet()).orEmpty().toMutableSet()
        previous.add(questionId)
        prefs.edit().putStringSet("wrong_question_ids", previous).apply()
    }

    fun wasWrongBefore(questionId: String): Boolean =
        prefs.getStringSet("wrong_question_ids", emptySet()).orEmpty().contains(questionId)
}

/** Reproduce voz española con el motor TTS instalado en Android. */
private class ProfessorSpeechController(context: Context) {
    private data class PendingSpeech(val text: String, val onFinished: () -> Unit)

    private val mainHandler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var initialized = false
    private var spanishAvailable = false
    var initializationFinished by mutableStateOf(false)
        private set
    var spanishVoiceReady by mutableStateOf(false)
        private set
    private var pending: PendingSpeech? = null
    private var activeUtteranceId: String? = null
    private var activeCallback: (() -> Unit)? = null

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            val tts = engine
            if (status == TextToSpeech.SUCCESS && tts != null) {
                val spanishLocales = listOf(Locale("es", "ES"), Locale("es", "MX"), Locale("es", "US"), Locale("es"))
                val selectedLocale = spanishLocales.firstOrNull {
                    tts.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE
                }
                spanishAvailable = selectedLocale != null
                spanishVoiceReady = spanishAvailable
                initializationFinished = true
                if (selectedLocale != null) {
                    tts.language = selectedLocale
                    tts.setSpeechRate(0.94f)
                    tts.setPitch(0.96f)
                }
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) = finishUtterance(utteranceId)
                    override fun onError(utteranceId: String?) = finishUtterance(utteranceId)
                })
                initialized = true
                val waiting = pending
                pending = null
                if (waiting != null) speak(waiting.text, waiting.onFinished)
            } else {
                initialized = true
                initializationFinished = true
                spanishVoiceReady = false
                val waiting = pending
                pending = null
                waiting?.let { item -> mainHandler.post { item.onFinished() } }
            }
        }
    }

    fun speak(text: String, onFinished: () -> Unit = {}) {
        stopCurrent()
        if (text.isBlank()) {
            mainHandler.post { onFinished() }
            return
        }
        if (!initialized) {
            pending = PendingSpeech(text, onFinished)
            return
        }
        if (!spanishAvailable) {
            mainHandler.post { onFinished() }
            return
        }
        val id = "cultura_master_${System.nanoTime()}"
        activeUtteranceId = id
        activeCallback = onFinished
        val result = engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        if (result == TextToSpeech.ERROR) finishUtterance(id)
    }

    private fun finishUtterance(id: String?) {
        mainHandler.post {
            if (id != null && id == activeUtteranceId) {
                activeUtteranceId = null
                val callback = activeCallback
                activeCallback = null
                callback?.invoke()
            }
        }
    }

    fun stop() = stopCurrent()

    private fun stopCurrent() {
        pending = null
        activeUtteranceId = null
        activeCallback = null
        engine?.stop()
    }

    fun shutdown() {
        stopCurrent()
        engine?.shutdown()
        engine = null
        initialized = false
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var speechController: ProfessorSpeechController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speechController = ProfessorSpeechController(this)
        val questionResult = runCatching { loadQuestionBank(this) }
        val professorResult = runCatching { loadProfessorBank(this) }
        val engine = professorResult.getOrNull()?.let { ProfessorEngine(this, it) }
        setContent {
            CulturaMasterApp(
                questionBank = questionResult.getOrNull().orEmpty(),
                professorEngine = engine,
                speechController = speechController,
                loadError = questionResult.exceptionOrNull()?.message
                    ?: professorResult.exceptionOrNull()?.message
            )
        }
    }

    override fun onDestroy() {
        if (::speechController.isInitialized) speechController.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun CulturaMasterApp(
    questionBank: List<QuizQuestion>,
    professorEngine: ProfessorEngine?,
    speechController: ProfessorSpeechController,
    loadError: String?
) {
    var screen by remember { mutableStateOf("home") }
    var selectedCategory by remember { mutableStateOf("Todas las categorías") }
    var sessionQuestions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var questionIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var answered by remember { mutableStateOf(false) }
    var professorMessage by remember { mutableStateOf("") }
    var questionAudioFinished by remember { mutableStateOf(false) }
    var answerAudioFinished by remember { mutableStateOf(false) }
    var wrongStreak by remember { mutableIntStateOf(0) }
    var correctStreak by remember { mutableIntStateOf(0) }
    var questionStartedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var finalProfessorMessage by remember { mutableStateOf("") }

    LaunchedEffect(screen, finalProfessorMessage) {
        if (screen == "result" && finalProfessorMessage.isNotBlank()) {
            speechController.speak(finalProfessorMessage)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Gold,
        onBackground = Cream, onSurface = Cream)) {
        Surface(Modifier.fillMaxSize(), color = Night) {
            when {
                loadError != null -> LoadErrorScreen(loadError)
                screen == "quiz" && sessionQuestions.isNotEmpty() -> {
                    val current = sessionQuestions[questionIndex.coerceIn(sessionQuestions.indices)]
                    QuizScreen(
                        question = current,
                        questionIndex = questionIndex,
                        totalQuestions = sessionQuestions.size,
                        score = score,
                        selectedAnswer = selectedAnswer,
                        answered = answered,
                        professorMessage = professorMessage,
                        questionAudioFinished = questionAudioFinished,
                        answerAudioFinished = answerAudioFinished,
                        speechController = speechController,
                        onQuestionAudioFinished = {
                            questionAudioFinished = true
                            questionStartedAt = System.currentTimeMillis()
                        },
                        onAnswerAudioFinished = { answerAudioFinished = true },
                        onAnswer = { answer ->
                            if (!answered && questionAudioFinished) {
                                selectedAnswer = answer
                                answered = true
                                answerAudioFinished = false
                                val correct = answer == current.correctIndex
                                val elapsed = (System.currentTimeMillis() - questionStartedAt) / 1000.0
                                val repeated = professorEngine?.wasWrongBefore(current.id) == true
                                val wrongStreakForReaction = if (correct) wrongStreak else wrongStreak + 1
                                if (correct) {
                                    score += 10
                                    correctStreak++
                                    wrongStreak = 0
                                } else {
                                    wrongStreak = wrongStreakForReaction
                                    correctStreak = 0
                                    professorEngine?.rememberWrong(current.id)
                                }
                                professorMessage = professorEngine?.answer(current, answer, elapsed,
                                    wrongStreakForReaction, correctStreak, repeated)
                                    ?: if (correct) "¡Correcto! ${current.correctAnswer}." else
                                        "Incorrecto. La respuesta era ${current.correctAnswer}. ${current.explanation}"
                            }
                        },
                        onNext = {
                            if (answered && answerAudioFinished) {
                                if (questionIndex >= sessionQuestions.lastIndex) {
                                    finalProfessorMessage = professorEngine?.finalResult(score / 10, sessionQuestions.size)
                                        ?: "Partida terminada. Revisa tus respuestas y sigue aprendiendo."
                                    screen = "result"
                                } else {
                                    questionIndex++
                                    selectedAnswer = -1
                                    answered = false
                                    professorMessage = ""
                                    questionAudioFinished = false
                                    answerAudioFinished = false
                                }
                            }
                        },
                        onExit = {
                            speechController.stop()
                            screen = "home"
                        }
                    )
                }
                screen == "result" -> ResultScreen(
                    score = score,
                    totalQuestions = sessionQuestions.size,
                    professorMessage = finalProfessorMessage,
                    onHome = {
                        speechController.stop()
                        score = 0
                        questionIndex = 0
                        selectedAnswer = -1
                        answered = false
                        professorMessage = ""
                        questionAudioFinished = false
                        answerAudioFinished = false
                        wrongStreak = 0
                        correctStreak = 0
                        sessionQuestions = emptyList()
                        finalProfessorMessage = ""
                        screen = "home"
                    }
                )
                else -> HomeScreen(
                    questionCount = questionBank.size,
                    selectedCategory = selectedCategory,
                    onCategory = { selectedCategory = it },
                    onStart = {
                        speechController.stop()
                        val filtered = if (selectedCategory == "Todas las categorías") questionBank
                            else questionBank.filter { it.category == selectedCategory }
                        sessionQuestions = filtered.shuffled().take(5)
                        questionIndex = 0
                        score = 0
                        selectedAnswer = -1
                        answered = false
                        professorMessage = ""
                        questionAudioFinished = false
                        answerAudioFinished = false
                        wrongStreak = 0
                        correctStreak = 0
                        finalProfessorMessage = ""
                        if (sessionQuestions.isNotEmpty()) screen = "quiz"
                    }
                )
            }
        }
    }
}

@Composable
fun LoadErrorScreen(message: String) {
    Column(Modifier.fillMaxSize().background(Night).padding(24.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.ErrorOutline, null, tint = Gold, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text("NO SE PUDO CARGAR EL BANCO", color = Gold, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(10.dp))
        Text(message, color = Cream, textAlign = TextAlign.Center, fontSize = 13.sp)
        Text("Comprueba que los archivos JSON estén en sus carpetas assets correspondientes.",
            color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun HomeScreen(questionCount: Int, selectedCategory: String, onCategory: (String) -> Unit, onStart: () -> Unit) {
    val categories = listOf(
        Triple("Todas las categorías", "Mezcla de las ocho categorías", "🎓"),
        Triple("Historia", "Civilizaciones, personajes y acontecimientos", "🏛️"),
        Triple("Ciencia", "Descubrimientos y curiosidades", "⚗️"),
        Triple("Geografía", "Países, capitales y lugares", "🌍"),
        Triple("Arte y cultura", "Música, literatura y grandes obras", "🎭"),
        Triple("Deportes", "Disciplinas, reglas y grandes atletas", "🏅"),
        Triple("Tecnología", "Informática, inventos e innovación", "💻"),
        Triple("Naturaleza", "Animales, plantas y medioambiente", "🌿"),
        Triple("Conocimientos generales", "Curiosidades y cultura cotidiana", "💡")
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        .background(Brush.verticalGradient(listOf(Color(0xFF111C31), Night, Night)))
        .padding(horizontal = 22.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CULTURA", color = Cream, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("MASTER", color = Gold, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
            Surface(color = Panel2, shape = CircleShape, border = BorderStroke(1.dp, Gold.copy(.45f))) {
                Icon(Icons.Default.EmojiEvents, null, tint = Gold, modifier = Modifier.padding(12.dp).size(23.dp))
            }
        }
        Spacer(Modifier.height(24.dp)); ProfessorPortrait(); Spacer(Modifier.height(12.dp))
        Text("EL PROFESOR", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("¿Vienes a aprender o a hacerme perder el tiempo?", color = Cream, fontSize = 18.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
        Text("Demuestra lo que sabes. Y procura que sea algo.", color = Muted, fontSize = 13.sp,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(15.dp))
        Surface(color = Panel2, shape = RoundedCornerShape(12.dp)) {
            Text("$questionCount preguntas disponibles", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp))
            Text("COMENZAR DESAFÍO", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(23.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("ELIGE TU TERRENO", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f)); Text("8 CATEGORÍAS", color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(12.dp))
        categories.forEach { (name, desc, emoji) ->
            CategoryCard(name, desc, emoji, selectedCategory == name) { onCategory(name) }
            Spacer(Modifier.height(9.dp))
        }
        Text("5 PREGUNTAS POR PARTIDA  •  10 PUNTOS POR ACIERTO", color = Muted.copy(.7f),
            fontSize = 9.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 15.dp, bottom = 8.dp))
    }
}

@Composable
fun ProfessorPortrait() {
    Box(Modifier.size(174.dp).clip(CircleShape)
        .background(Brush.linearGradient(listOf(Color(0xFF263B58), Color(0xFF101827)))).padding(5.dp),
        contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(Panel), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(width = 94.dp, height = 91.dp)
                    .clip(RoundedCornerShape(topStart = 42.dp, topEnd = 42.dp, bottomStart = 34.dp, bottomEnd = 34.dp))
                    .background(Color(0xFFE8C39A)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp, 4.dp).clip(CircleShape).background(Color(0xFF352A28)))
                            Spacer(Modifier.width(24.dp)); Box(Modifier.size(9.dp, 4.dp).clip(CircleShape).background(Color(0xFF352A28)))
                        }
                        Spacer(Modifier.height(11.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF171B22)))
                            Spacer(Modifier.width(18.dp)); Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF171B22)))
                        }
                        Spacer(Modifier.height(9.dp)); Box(Modifier.width(24.dp).height(3.dp).clip(CircleShape).background(Color(0xFF7D3934)))
                    }
                }
                Box(Modifier.width(116.dp).height(34.dp).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(Color(0xFF263A55)))
            }
            Text("!", color = Gold, fontSize = 25.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.align(Alignment.TopEnd).padding(17.dp))
        }
    }
}

@Composable
fun CategoryCard(name: String, desc: String, emoji: String, selected: Boolean, onClick: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = if (selected) Color(0xFF26334A) else Panel, shape = RoundedCornerShape(15.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Gold else Color(0xFF26354C))) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 25.sp); Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = Cream, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(desc, color = Muted, fontSize = 11.sp)
            }
            Icon(if (selected) Icons.Default.CheckCircle else Icons.Default.ChevronRight, null,
                tint = if (selected) Gold else Muted)
        }
    }
}

@Composable
private fun QuizScreen(
    question: QuizQuestion,
    questionIndex: Int,
    totalQuestions: Int,
    score: Int,
    selectedAnswer: Int,
    answered: Boolean,
    professorMessage: String,
    questionAudioFinished: Boolean,
    answerAudioFinished: Boolean,
    speechController: ProfessorSpeechController,
    onQuestionAudioFinished: () -> Unit,
    onAnswerAudioFinished: () -> Unit,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit
) {
    LaunchedEffect(question.id) {
        val spokenPrompt = buildString {
            append("Pregunta. ")
            append(question.question)
            question.options.forEachIndexed { index, option ->
                append(". Opción ")
                append(('A'.code + index).toChar())
                append(": ")
                append(option)
            }
            append(". Elige tu respuesta.")
        }
        speechController.speak(spokenPrompt, onQuestionAudioFinished)
    }

    LaunchedEffect(question.id, answered, professorMessage) {
        if (answered && professorMessage.isNotBlank()) {
            speechController.speak(professorMessage, onAnswerAudioFinished)
        }
    }

    DisposableEffect(Unit) {
        onDispose { speechController.stop() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) { Icon(Icons.Default.Close, null, tint = Muted) }
            Column(Modifier.weight(1f)) {
                Text(question.category.uppercase(), color = Gold, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("DESAFÍO DE CULTURA", color = Cream, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text("$score pts", color = Gold, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(15.dp))
        LinearProgressIndicator(progress = { (questionIndex + 1) / totalQuestions.toFloat() },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = Gold, trackColor = Panel2)
        Text("PREGUNTA ${questionIndex + 1} DE $totalQuestions", color = Muted, fontSize = 11.sp,
            modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(25.dp))
        Text(question.question, color = Cream, fontSize = 23.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
        Text("${question.subcategory}  •  ${question.difficulty}", color = Muted, fontSize = 11.sp,
            modifier = Modifier.padding(top = 9.dp))
        Spacer(Modifier.height(14.dp))
        if (!answered) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VolumeUp, null,
                    tint = if (questionAudioFinished) Teal else Gold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                val audioStatus = when {
                    speechController.initializationFinished && !speechController.spanishVoiceReady ->
                        "NO HAY VOZ ESPAÑOLA INSTALADA EN ANDROID"
                    !questionAudioFinished -> "EL PROFESOR ESTÁ LEYENDO LA PREGUNTA Y LAS OPCIONES…"
                    else -> "ELIGE UNA RESPUESTA"
                }
                Text(audioStatus,
                    color = if (questionAudioFinished || (speechController.initializationFinished && !speechController.spanishVoiceReady)) Teal else Gold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = .6.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        question.options.forEachIndexed { index, answer ->
            val bg = when {
                answered && index == question.correctIndex -> CorrectGreen
                answered && selectedAnswer == index -> WrongRed
                else -> Panel
            }
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    .clickable(enabled = !answered && questionAudioFinished) { onAnswer(index) },
                color = bg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (answered && (index == question.correctIndex || selectedAnswer == index))
                    Gold.copy(.65f) else Color(0xFF29364A))
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${'A' + index}", color = Gold, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(14.dp))
                    Text(answer, color = Cream, fontSize = 14.sp)
                    Spacer(Modifier.weight(1f))
                    if (answered && index == question.correctIndex) Icon(Icons.Default.Check, null, tint = Teal)
                    else if (answered && selectedAnswer == index) Icon(Icons.Default.Close, null, tint = Color(0xFFFF9A9A))
                }
            }
        }
        if (answered) {
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.Top) {
                ProfessorPortraitSmall()
                Spacer(Modifier.width(10.dp))
                Surface(color = Panel2, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                    Text(professorMessage, color = Cream, fontSize = 13.sp, lineHeight = 19.sp,
                        modifier = Modifier.padding(13.dp))
                }
            }
            Surface(color = Panel2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("EXPLICACIÓN", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Text(question.explanation, color = Cream, fontSize = 13.sp, lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 6.dp))
                }
            }
            if (!answerAudioFinished) {
                Text("EL PROFESOR ESTÁ TERMINANDO SU COMENTARIO…", color = Gold, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            }
        }
        Spacer(Modifier.height(17.dp))
        Button(
            onClick = onNext,
            enabled = answered && answerAudioFinished,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(if (questionIndex == totalQuestions - 1) "VER RESULTADO" else "SIGUIENTE PREGUNTA", fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Default.ArrowForward, null)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun ProfessorPortraitSmall() {
    Surface(color = Color(0xFF263B58), shape = CircleShape, border = BorderStroke(1.dp, Gold)) {
        Text("🧐", fontSize = 28.sp, modifier = Modifier.padding(9.dp))
    }
}

@Composable
fun ResultScreen(score: Int, totalQuestions: Int, professorMessage: String, onHome: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        ProfessorPortrait(); Spacer(Modifier.height(20.dp))
        Text("RESULTADO FINAL", color = Gold, fontSize = 13.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
        Text("$score / ${totalQuestions * 10}", color = Cream, fontSize = 42.sp, fontWeight = FontWeight.Black)
        Text("${score / 10} respuestas correctas de $totalQuestions", color = Teal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Surface(color = Panel2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(top = 15.dp)) {
            Text(professorMessage, color = Cream, textAlign = TextAlign.Center, fontSize = 14.sp,
                lineHeight = 21.sp, modifier = Modifier.padding(18.dp))
        }
        Spacer(Modifier.height(28.dp))
        Button(onClick = onHome, modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night), shape = RoundedCornerShape(14.dp)) {
            Text("VOLVER AL INICIO", fontWeight = FontWeight.Bold)
        }
    }
}
