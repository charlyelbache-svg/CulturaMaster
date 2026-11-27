package com.culturamaster.app

import android.os.Bundle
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
                id = item.getString("id"),
                question = item.getString("question"),
                category = item.getString("category"),
                subcategory = item.optString("subcategory"),
                difficulty = item.optString("difficulty"),
                options = options,
                correctIndex = correctIndex,
                correctAnswer = item.getString("correct_answer"),
                explanation = item.optString("explanation")
            )
        )
    }
    require(result.size == root.getInt("question_count")) {
        "El banco declara ${root.getInt("question_count")} preguntas, pero contiene ${result.size}."
    }
    return result
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bankResult = runCatching { loadQuestionBank(this) }
        setContent {
            CulturaMasterApp(
                questionBank = bankResult.getOrNull().orEmpty(),
                loadError = bankResult.exceptionOrNull()?.message
            )
        }
    }
}

@Composable
fun CulturaMasterApp(questionBank: List<QuizQuestion>, loadError: String?) {
    var screen by remember { mutableStateOf("home") }
    var selectedCategory by remember { mutableStateOf("Todas las categorías") }
    var sessionQuestions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var questionIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var answered by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Gold,
        onBackground = Cream, onSurface = Cream
    )) {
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
                        onAnswer = { answer ->
                            if (!answered) {
                                selectedAnswer = answer
                                answered = true
                                if (answer == current.correctIndex) score += 10
                            }
                        },
                        onNext = {
                            if (questionIndex >= sessionQuestions.lastIndex) screen = "result"
                            else {
                                questionIndex++
                                selectedAnswer = -1
                                answered = false
                            }
                        },
                        onExit = { screen = "home" }
                    )
                }
                screen == "result" -> ResultScreen(
                    score = score,
                    totalQuestions = sessionQuestions.size,
                    onHome = {
                        score = 0
                        questionIndex = 0
                        selectedAnswer = -1
                        answered = false
                        sessionQuestions = emptyList()
                        screen = "home"
                    }
                )
                else -> HomeScreen(
                    questionCount = questionBank.size,
                    selectedCategory = selectedCategory,
                    onCategory = { selectedCategory = it },
                    onStart = {
                        val filtered = if (selectedCategory == "Todas las categorías") {
                            questionBank
                        } else {
                            questionBank.filter { it.category == selectedCategory }
                        }
                        sessionQuestions = filtered.shuffled().take(5)
                        questionIndex = 0
                        score = 0
                        selectedAnswer = -1
                        answered = false
                        if (sessionQuestions.isNotEmpty()) screen = "quiz"
                    }
                )
            }
        }
    }
}

@Composable
fun LoadErrorScreen(message: String) {
    Column(
        Modifier.fillMaxSize().background(Night).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.ErrorOutline, null, tint = Gold, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text("NO SE PUDO CARGAR EL BANCO", color = Gold, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(10.dp))
        Text(message, color = Cream, textAlign = TextAlign.Center, fontSize = 13.sp)
        Text("Comprueba que el archivo JSON esté en app/src/main/assets/questions/.",
            color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp,
            modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun HomeScreen(
    questionCount: Int,
    selectedCategory: String,
    onCategory: (String) -> Unit,
    onStart: () -> Unit
) {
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
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .background(Brush.verticalGradient(listOf(Color(0xFF111C31), Night, Night)))
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CULTURA", color = Cream, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("MASTER", color = Gold, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
            Surface(color = Panel2, shape = CircleShape, border = BorderStroke(1.dp, Gold.copy(.45f))) {
                Icon(Icons.Default.EmojiEvents, null, tint = Gold, modifier = Modifier.padding(12.dp).size(23.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        ProfessorPortrait()
        Spacer(Modifier.height(12.dp))
        Text("EL PROFESOR", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("¿Vienes a aprender o a hacerme perder el tiempo?",
            color = Cream, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
        Text("Demuestra lo que sabes. Y procura que sea algo.",
            color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(15.dp))
        Surface(color = Panel2, shape = RoundedCornerShape(12.dp)) {
            Text("$questionCount preguntas disponibles",
                color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.PlayArrow, null)
            Spacer(Modifier.width(8.dp))
            Text("COMENZAR DESAFÍO", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(23.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("ELIGE TU TERRENO", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("8 CATEGORÍAS", color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(12.dp))
        categories.forEach { (name, desc, emoji) ->
            CategoryCard(name, desc, emoji, selectedCategory == name) { onCategory(name) }
            Spacer(Modifier.height(9.dp))
        }
        Text("5 PREGUNTAS POR PARTIDA  •  10 PUNTOS POR ACIERTO",
            color = Muted.copy(.7f), fontSize = 9.sp, letterSpacing = 1.sp,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 15.dp, bottom = 8.dp))
    }
}

@Composable
fun ProfessorPortrait() {
    Box(
        Modifier.size(174.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF263B58), Color(0xFF101827))))
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(Panel), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(width = 94.dp, height = 91.dp)
                        .clip(RoundedCornerShape(topStart = 42.dp, topEnd = 42.dp, bottomStart = 34.dp, bottomEnd = 34.dp))
                        .background(Color(0xFFE8C39A)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp, 4.dp).clip(CircleShape).background(Color(0xFF352A28)))
                            Spacer(Modifier.width(24.dp))
                            Box(Modifier.size(9.dp, 4.dp).clip(CircleShape).background(Color(0xFF352A28)))
                        }
                        Spacer(Modifier.height(11.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF171B22)))
                            Spacer(Modifier.width(18.dp))
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF171B22)))
                        }
                        Spacer(Modifier.height(9.dp))
                        Box(Modifier.width(24.dp).height(3.dp).clip(CircleShape).background(Color(0xFF7D3934)))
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
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = if (selected) Color(0xFF26334A) else Panel,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Gold else Color(0xFF26354C))
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 25.sp)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = Cream, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(desc, color = Muted, fontSize = 11.sp)
            }
            Icon(if (selected) Icons.Default.CheckCircle else Icons.Default.ChevronRight,
                null, tint = if (selected) Gold else Muted)
        }
    }
}

@Composable
fun QuizScreen(
    question: QuizQuestion,
    questionIndex: Int,
    totalQuestions: Int,
    score: Int,
    selectedAnswer: Int,
    answered: Boolean,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit
) {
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
        LinearProgressIndicator(
            progress = { (questionIndex + 1) / totalQuestions.toFloat() },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = Gold, trackColor = Panel2
        )
        Text("PREGUNTA ${questionIndex + 1} DE $totalQuestions",
            color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(25.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProfessorPortraitSmall()
            Spacer(Modifier.width(12.dp))
            Surface(color = Panel2, shape = RoundedCornerShape(14.dp)) {
                Text(
                    if (!answered) "Lee con atención y elige una respuesta."
                    else if (selectedAnswer == question.correctIndex) "¡Respuesta correcta!"
                    else "Respuesta incorrecta. Revisa la explicación.",
                    color = Cream, fontSize = 12.sp, modifier = Modifier.padding(12.dp)
                )
            }
        }
        Spacer(Modifier.height(25.dp))
        Text(question.question, color = Cream, fontSize = 23.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
        Text("${question.subcategory}  •  ${question.difficulty}",
            color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 9.dp))
        Spacer(Modifier.height(22.dp))
        question.options.forEachIndexed { index, answer ->
            val bg = when {
                answered && index == question.correctIndex -> CorrectGreen
                answered && selectedAnswer == index -> WrongRed
                else -> Panel
            }
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    .clickable(enabled = !answered) { onAnswer(index) },
                color = bg, shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (answered && (index == question.correctIndex || selectedAnswer == index))
                        Gold.copy(.65f) else Color(0xFF29364A)
                )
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
            Surface(
                color = Panel2, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("EXPLICACIÓN", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Text(question.explanation, color = Cream, fontSize = 13.sp, lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        Spacer(Modifier.height(17.dp))
        Button(
            onClick = onNext,
            enabled = answered,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(if (questionIndex == totalQuestions - 1) "VER RESULTADO" else "SIGUIENTE PREGUNTA",
                fontWeight = FontWeight.Bold)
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
fun ResultScreen(score: Int, totalQuestions: Int, onHome: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ProfessorPortrait()
        Spacer(Modifier.height(20.dp))
        Text("RESULTADO FINAL", color = Gold, fontSize = 13.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
        Text("$score / ${totalQuestions * 10}", color = Cream, fontSize = 42.sp, fontWeight = FontWeight.Black)
        Text("${score / 10} respuestas correctas de $totalQuestions",
            color = Teal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(
            when {
                score == totalQuestions * 10 -> "¡Partida perfecta!"
                score >= totalQuestions * 7 -> "¡Buen trabajo! Sigue aprendiendo."
                score >= totalQuestions * 4 -> "Vas progresando. Hay más por descubrir."
                else -> "La práctica hace al maestro. Inténtalo otra vez."
            },
            color = Muted, textAlign = TextAlign.Center, fontSize = 15.sp,
            modifier = Modifier.padding(top = 10.dp)
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onHome,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
            shape = RoundedCornerShape(14.dp)
        ) { Text("VOLVER AL INICIO", fontWeight = FontWeight.Bold) }
    }
}
