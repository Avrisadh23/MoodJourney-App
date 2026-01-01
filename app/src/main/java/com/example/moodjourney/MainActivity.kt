package com.example.moodjourney

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

val PrimaryWarm = Color(0xFFFF8A80)
val BgGradient = Brush.verticalGradient(listOf(Color(0xFFFDFCFB), Color(0xFFE2D1C3)))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = MoodDatabase.getDatabase(this)
        val dao = database.moodDao()

        setContent {
            val navController = rememberNavController()
            val moodList by dao.getAllMoods().collectAsState(initial = emptyList())
            val userProfile by dao.getUser().collectAsState(initial = null)

            MaterialTheme(colorScheme = lightColorScheme(primary = PrimaryWarm)) {
                val startDest = if (userProfile == null) "login" else "home"

                Scaffold(
                    bottomBar = {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route
                        if (currentRoute != "login") {
                            NavigationBar(modifier = Modifier.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))) {
                                NavigationBarItem(
                                    icon = { Icon(Icons.Rounded.Home, null) },
                                    label = { Text("Home") },
                                    selected = currentRoute == "home",
                                    onClick = { navController.navigate("home") }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Rounded.BarChart, null) },
                                    label = { Text("Grafik") },
                                    selected = currentRoute == "stats",
                                    onClick = { navController.navigate("stats") }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Rounded.History, null) },
                                    label = { Text("Riwayat") },
                                    selected = currentRoute == "history",
                                    onClick = { navController.navigate("history") }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().background(BgGradient).padding(innerPadding)) {
                        NavHost(navController, startDest) {
                            composable("login") {
                                var nameInput by remember { mutableStateOf("") }
                                Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.Face, null, modifier = Modifier.size(80.dp), tint = PrimaryWarm)
                                    Spacer(Modifier.height(16.dp))
                                    Text("Mood Journey", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                                    Spacer(Modifier.height(24.dp))
                                    Button(onClick = {
                                        if (nameInput.isNotBlank()) {
                                            lifecycleScope.launch { dao.saveUser(UserProfile(fullName = nameInput)); navController.navigate("home") { popUpTo("login") { inclusive = true } } }
                                        }
                                    }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp)) { Text("Masuk") }
                                }
                            }

                            composable("home") {
                                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(Modifier.height(20.dp))
                                    Text("Halo, ${userProfile?.fullName ?: "User"}", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = PrimaryWarm)
                                    Spacer(Modifier.height(60.dp))
                                    Surface(Modifier.size(120.dp), CircleShape, PrimaryWarm.copy(alpha = 0.1f)) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.padding(24.dp), PrimaryWarm) }
                                    Spacer(Modifier.height(32.dp))
                                    Text("Bagaimana harimu?", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(48.dp))
                                    Button(onClick = { navController.navigate("input") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.width(220.dp)) { Text("Mulai Check-in") }
                                }
                            }

                            composable("stats") {
                                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Grafik Mood Anda", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(32.dp))
                                    if (moodList.isEmpty()) {
                                        Text("Belum ada data.")
                                    } else {
                                        Card(modifier = Modifier.fillMaxWidth().height(350.dp), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                            Column(Modifier.padding(16.dp)) {
                                                val lastDate = moodList.firstOrNull()?.date?.split(",")?.get(0) ?: ""
                                                Box(Modifier.weight(1f)) { SimpleMoodGraph(moodEntries = moodList.reversed()) }
                                                Spacer(Modifier.height(8.dp))
                                                Text("Periode: $lastDate", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                            }
                                        }
                                    }
                                }
                            }

                            composable("input") {
                                var step by remember { mutableIntStateOf(1) }
                                var selectedMood by remember { mutableStateOf("Senang") }
                                var selectedEmoji by remember { mutableStateOf("😊") }
                                val scores = remember { mutableStateListOf(3f, 3f, 3f, 3f, 3f, 3f, 3f) }
                                val questions = when (selectedMood) {
                                    "Senang" -> listOf("kualitas tidur", "semangat berbagi", "kepuasan pencapaian", "optimisme", "perasaan dihargai", "kenyamanan lingkungan", "semangat esok")
                                    "Sedih" -> listOf("kondisi bangun", "keinginan menyendiri", "fokus konsentrasi", "minat aktivitas", "suasana hati", "tingkat energi", "pandangan depan")
                                    "Marah" -> listOf("detak jantung", "kontrol emosi", "kemampuan maaf", "rasa keadilan", "toleransi kecil", "kontrol kata", "ketenangan diri")
                                    else -> listOf("pikiran", "stabilitas", "fokus", "emosi", "istirahat", "produktif", "damai")
                                }
                                if (step == 1) {
                                    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                                        Text("Pilih Energimu", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        listOf("Senang" to "😊", "Biasa" to "😐", "Sedih" to "😢", "Marah" to "😡").forEach { (name, emoji) ->
                                            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable { selectedMood = name; selectedEmoji = emoji; step = 2 }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(emoji, fontSize = 32.sp); Spacer(Modifier.width(16.dp)); Text(name, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    LazyColumn(Modifier.fillMaxSize().padding(24.dp)) {
                                        item { Text("Ukur $selectedMood", fontSize = 24.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp)) }
                                        items(questions.size) { index ->
                                            Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                                Column(Modifier.padding(16.dp)) {
                                                    Text("Bagaimana ${questions[index]}?")
                                                    Slider(value = scores[index], onValueChange = { scores[index] = it }, valueRange = 1f..5f, steps = 3)
                                                }
                                            }
                                        }
                                        item {
                                            Button(onClick = {
                                                val total = scores.sum()
                                                val percentage = ((total / 35f) * 100).toInt()
                                                val dateString = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
                                                val label = when(selectedMood) { "Senang" -> "Kebahagiaan" "Sedih" -> "Kesedihan" "Marah" -> "Kemarahan" else -> "Ketenangan" }
                                                val minIdx = scores.indexOf(scores.minOrNull() ?: 3f)
                                                val maxIdx = scores.indexOf(scores.maxOrNull() ?: 5f)
                                                val factorBad = questions[minIdx]
                                                val factorGood = questions[maxIdx]
                                                val analysis = if (percentage >= 60) "Wih! Hari ini tingkat ${label.lowercase()}mu cukup tinggi ($percentage%). Ini karena semangat ${factorGood}mu sangat baik!"
                                                else "Sepertinya tingkat ${label.lowercase()}mu sedang rendah ($percentage%). Hal ini sangat dipengaruhi karena kondisi $factorBad yang kurang optimal hari ini."
                                                lifecycleScope.launch { dao.insertMood(MoodEntry(moodName = selectedMood, moodEmoji = selectedEmoji, percentage = percentage, label = label, date = dateString, analysisNote = analysis)) }
                                                navController.navigate("history")
                                            }, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)) { Text("Simpan Hasil") }
                                        }
                                    }
                                }
                            }

                            composable("history") {
                                LazyColumn(Modifier.fillMaxSize().padding(24.dp)) {
                                    item { Text("Riwayat Emosi", fontSize = 24.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp)) }
                                    items(moodList) { item ->
                                        Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clickable { navController.navigate("detail/${item.id}") }, colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.8f))) {
                                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(item.moodEmoji, fontSize = 28.sp); Spacer(Modifier.width(16.dp))
                                                Column {
                                                    Text(item.date, fontSize = 11.sp, color = Color.Gray)
                                                    Text(item.moodName, fontWeight = FontWeight.Bold)
                                                    Text("${item.percentage}% ${item.label}", color = PrimaryWarm, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { backStack ->
                                val id = backStack.arguments?.getInt("id"); val item = moodList.find { it.id == id }
                                var showTips by remember { mutableStateOf(false) }
                                item?.let {
                                    val shouldShowTips = if(it.moodName == "Senang") it.percentage < 60 else true
                                    val tipsTxt = when {
                                        it.analysisNote.contains("tidur") -> "Cobalah mandi air hangat atau matikan gadget 30 menit sebelum tidur."
                                        it.moodName == "Marah" -> "Lakukan teknik pernapasan Box Breathing: tarik 4 detik, tahan 4 detik, buang 4 detik."
                                        it.moodName == "Sedih" -> "Coba tuliskan perasaanmu dalam jurnal atau dengarkan musik yang menenangkan."
                                        else -> "Lakukan peregangan tubuh ringan selama 5 menit untuk memicu hormon endorfin."
                                    }
                                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Top, horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Detail Analisis", fontSize = 28.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(24.dp))
                                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = PrimaryWarm), shape = RoundedCornerShape(32.dp)) {
                                            Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(it.moodEmoji, fontSize = 64.sp); Text("${it.percentage}%", fontSize = 56.sp, fontWeight = FontWeight.Black, color = Color.White)
                                            }
                                        }
                                        Spacer(Modifier.height(24.dp)); Text(it.analysisNote, textAlign = TextAlign.Center, fontSize = 18.sp, lineHeight = 24.sp)
                                        Spacer(Modifier.height(32.dp))
                                        if (shouldShowTips) {
                                            Button(onClick = { showTips = true }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5C6BC0)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                                Icon(Icons.Rounded.Lightbulb, null); Spacer(Modifier.width(8.dp)); Text("Saran Penanganan")
                                            }
                                        }
                                        Spacer(Modifier.weight(1f)); OutlinedButton(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) { Text("Kembali") }
                                    }
                                    if (showTips) {
                                        AlertDialog(onDismissRequest = { showTips = false }, title = { Text("Tips Untukmu 💡") }, text = { Text(tipsTxt) }, confirmButton = { TextButton(onClick = { showTips = false }) { Text("Paham") } }, shape = RoundedCornerShape(24.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SimpleMoodGraph(moodEntries: List<MoodEntry>) {
    Canvas(modifier = Modifier.fillMaxSize().padding(start = 40.dp, end = 25.dp, top = 25.dp, bottom = 40.dp)) {
        val width = size.width
        val height = size.height
        val spacing = if (moodEntries.size > 1) width / (moodEntries.size - 1) else width
        for (i in 0..4) {
            val yPos = height * (i / 4f)
            drawLine(Color.LightGray, Offset(0f, yPos), Offset(width, yPos), strokeWidth = 1f)
        }
        drawLine(Color.Gray, Offset(0f, 0f), Offset(0f, height), strokeWidth = 2f)
        drawLine(Color.Gray, Offset(0f, height), Offset(width, height), strokeWidth = 2f)
        val points = moodEntries.mapIndexed { index, mood ->
            Offset(index * spacing, height - (mood.percentage.toFloat() / 100f * height))
        }
        if (points.isNotEmpty()) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) { lineTo(points[i].x, points[i].y) }
            }
            drawPath(path, PrimaryWarm, style = Stroke(width = 6f, cap = StrokeCap.Round))
            points.forEach { point ->
                drawCircle(PrimaryWarm, radius = 8f, center = point)
                drawCircle(Color.White, radius = 4f, center = point)
            }
        }
    }
}