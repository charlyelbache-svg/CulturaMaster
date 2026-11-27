package com.culturamaster.app

import android.os.Bundle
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CulturaMasterApp() }
    }
}

@Composable
fun CulturaMasterApp() {
    var screen by remember { mutableStateOf("home") }
    var selectedCategory by remember { mutableStateOf("Cultura general") }
    var questionIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var answered by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Gold,
        onBackground = Cream, onSurface = Cream
    )) {
        Surface(Modifier.fillMaxSize(), color = Night) {
            when (screen) {
                "quiz" -> QuizScreen(
                    category = selectedCategory, questionIndex = questionIndex,
                    score = score, selectedAnswer = selectedAnswer, answered = answered,
                    onAnswer = { answer ->
                        if (!answered) {
                            selectedAnswer = answer
                            answered = true
                            if (answer == sampleQuestions[questionIndex].third) score += 10
                        }
                    },
                    onNext = {
                        if (questionIndex >= 4) screen = "result"
                        else {
                            questionIndex++
                            selectedAnswer = -1
                            answered = false
                        }
                    },
                    onExit = { screen = "home" }
                )
                "result" -> ResultScreen(score) {
                    score = 0; questionIndex = 0; selectedAnswer = -1
                    answered = false; screen = "home"
                }
                else -> HomeScreen(
                    onStart = { screen = "quiz" },
                    onCategory = { selectedCategory = it }
                )
            }
        }
    }
}

@Composable
fun HomeScreen(onStart: () -> Unit, onCategory: (String) -> Unit) {
    val categories = listOf(
        Triple("Historia", "Civilizaciones, personajes y acontecimientos", "🏛️"),
        Triple("Ciencia", "Descubrimientos y curiosidades", "⚗️"),
        Triple("Geografía", "Países, capitales y lugares", "🌍"),
        Triple("Arte y cultura", "Música, literatura y grandes obras", "🎭")
    )
    var chosen by remember { mutableStateOf("Cultura general") }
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
        Spacer(Modifier.height(22.dp))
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
            Text("4 CATEGORÍAS", color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(12.dp))
        categories.forEach { (name, desc, emoji) ->
            CategoryCard(name, desc, emoji, chosen == name) {
                chosen = name
                onCategory(name)
            }
            Spacer(Modifier.height(9.dp))
        }
        Text("VERSIÓN 1.0  •  EL CONOCIMIENTO NO MUERDE. ÉL SÍ.",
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
            // Placeholder mascot illustration built from Compose shapes; replaceable with final character art.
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

private val sampleQuestions = listOf(
    Triple("¿Cuál es el planeta más grande del sistema solar?", listOf("Marte", "Júpiter", "Venus", "Mercurio"), 1),
    Triple("¿En qué continente se encuentra Egipto?", listOf("Europa", "Asia", "África", "Oceanía"), 2),
    Triple("¿Quién pintó la Mona Lisa?", listOf("Van Gogh", "Picasso", "Leonardo da Vinci", "Dalí"), 2),
    Triple("¿Cuál es el símbolo químico del oro?", listOf("Ag", "Au", "Fe", "O"), 1),
    Triple("¿Cuántos lados tiene un hexágono?", listOf("Cinco", "Seis", "Siete", "Ocho"), 1)
)

@Composable
fun QuizScreen(
    category: String, questionIndex: Int, score: Int, selectedAnswer: Int, answered: Boolean,
    onAnswer: (Int) -> Unit, onNext: () -> Unit, onExit: () -> Unit
) {
    val q = sampleQuestions[questionIndex.coerceIn(0, sampleQuestions.lastIndex)]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) { Icon(Icons.Default.Close, null, tint = Muted) }
            Column(Modifier.weight(1f)) {
                Text(category.uppercase(), color = Gold, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("DESAFÍO DE CULTURA", color = Cream, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text("$score pts", color = Gold, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(15.dp))
        LinearProgressIndicator(
            progress = { (questionIndex + 1) / 5f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = Gold, trackColor = Panel2
        )
        Text("PREGUNTA ${questionIndex + 1} DE 5", color = Muted, fontSize = 11.sp,
            modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProfessorPortraitSmall()
            Spacer(Modifier.width(12.dp))
            Surface(color = Panel2, shape = RoundedCornerShape(14.dp)) {
                Text(if (!answered) "A ver si esta vez piensas antes de responder..." else if (selectedAnswer == q.third) "Vaya. ¡Una respuesta correcta! No te acostumbres." else "Impresionante... y no en el buen sentido.",
                    color = Cream, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }
        Spacer(Modifier.height(30.dp))
        Text(q.first, color = Cream, fontSize = 23.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
        Spacer(Modifier.height(22.dp))
        q.second.forEachIndexed { index, answer ->
            val bg = when {
                answered && index == q.third -> Color(0xFF17483F)
                answered && selectedAnswer == index -> Color(0xFF592D36)
                else -> Panel
            }
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable { onAnswer(index) },
                color = bg, shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (answered && (index == q.third || selectedAnswer == index)) Gold.copy(.65f) else Color(0xFF29364A))
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${'A' + index}", color = Gold, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(14.dp))
                    Text(answer, color = Cream, fontSize = 14.sp)
                    Spacer(Modifier.weight(1f))
                    if (answered && index == q.third) Icon(Icons.Default.Check, null, tint = Teal)
                }
            }
        }
        Spacer(Modifier.height(15.dp))
        Button(onClick = onNext, enabled = answered, modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
            shape = RoundedCornerShape(14.dp)) {
            Text(if (questionIndex == 4) "VER RESULTADO" else "SIGUIENTE PREGUNTA", fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp)); Icon(Icons.Default.ArrowForward, null)
        }
    }
}

@Composable
fun ProfessorPortraitSmall() {
    Surface(color = Color(0xFF263B58), shape = CircleShape, border = BorderStroke(1.dp, Gold)) {
        Text("🧐", fontSize = 28.sp, modifier = Modifier.padding(9.dp))
    }
}

@Composable
fun ResultScreen(score: Int, onHome: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        ProfessorPortrait()
        Spacer(Modifier.height(20.dp))
        Text("RESULTADO FINAL", color = Gold, fontSize = 13.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
        Text("$score / 50", color = Cream, fontSize = 42.sp, fontWeight = FontWeight.Black)
        Text(when {
            score == 50 -> "No está mal. Casi pareces inteligente."
            score >= 30 -> "Aceptable. He visto cosas peores."
            else -> "Necesitamos hablar de tus decisiones."
        }, color = Muted, textAlign = TextAlign.Center, fontSize = 15.sp)
        Spacer(Modifier.height(28.dp))
        Button(onClick = onHome, modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
            shape = RoundedCornerShape(14.dp)) { Text("VOLVER AL INICIO", fontWeight = FontWeight.Bold) }
    }
}
