package com.ferry.zia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- Karakter ----------

data class Character(val name: String, val emoji: String, val voice: Voice)

/** Kucing: pitch tinggi. Anjing: pitch rendah. */
val characters: Map<String, Character> = listOf(
    Character("Narrator", "📖", Voice(1.0f, 0.88f)),
    Character("Zia", "🐱", Voice(1.35f, 0.92f)),
    Character("Mimi", "🐱", Voice(1.5f, 0.95f)),
    Character("Luna", "😺", Voice(1.25f, 0.85f)),
    Character("Bruno", "🐶", Voice(0.7f, 0.9f)),
    Character("Max", "🐕", Voice(0.85f, 1.0f)),
    Character("Mr. Pug", "🐶", Voice(0.6f, 0.8f)),
    Character("Ben", "🧑", Voice(0.9f, 0.9f)),
    Character("Doctor", "🧑‍⚕️", Voice(0.9f, 0.85f)),
    Character("Waiter", "🧑‍🍳", Voice(0.9f, 0.9f)),
).associateBy { it.name }

fun charOf(name: String): Character = characters[name] ?: characters.getValue("Narrator")

// ---------- Data cerita & radio ----------

data class Choice(val text: String, val to: String)
data class Scene(
    val id: String,
    val who: String,
    val text: String,
    val next: String? = null,
    val choices: List<Choice> = emptyList(),
)

data class Story(
    val id: String,
    val emoji: String,
    val title: String,
    val level: String,
    val start: String,
    val scenes: List<Scene>,
    val quiz: List<Question>,
)

data class RadioShow(
    val id: String,
    val emoji: String,
    val title: String,
    val blurb: String,
    val lines: List<Line>,
    val quiz: List<Question>,
)

val stories = listOf(
    Story(
        "ball", "⚽", "Mimi Loses Her Ball", "A1 · pilih jalan cerita", "s1",
        scenes = listOf(
            Scene("s1", "Narrator", "It is a sunny morning. Mimi the cat cannot find her red ball.", "s2"),
            Scene("s2", "Mimi", "Oh no! Where is my red ball?", "s3"),
            Scene("s3", "Narrator", "Bruno the dog is in the garden. Mimi walks to the garden.", "s4"),
            Scene(
                "s4", "Mimi", "Hello, Bruno. Do you have my ball?",
                choices = listOf(
                    Choice("Ask Bruno to help", "s5a"),
                    Choice("Look under the sofa alone", "s5b"),
                ),
            ),
            Scene("s5a", "Bruno", "No, I don't have it. But I can help you. Let's look together!", "s6a"),
            Scene("s6a", "Narrator", "They look in the garden, near the tree. Bruno smells the ball under a big green bush.", "s7"),
            Scene("s5b", "Narrator", "Mimi goes home and looks under the sofa. She finds a sock, a spoon and a pen, but not her ball.", "s6b"),
            Scene("s6b", "Mimi", "Hmm, no ball here. I need help.", "s6c"),
            Scene("s6c", "Narrator", "She goes back to the garden and asks Bruno for help. They find the ball under a big green bush.", "s7"),
            Scene("s7", "Bruno", "Here it is! Under the bush!", "s8"),
            Scene("s8", "Mimi", "Thank you, Bruno! You are a good friend.", "s9"),
            Scene("s9", "Narrator", "Now Mimi and Bruno play with the red ball all afternoon. The end."),
        ),
        quiz = listOf(
            Question("What colour is Mimi's ball?", listOf("Blue", "Red", "Green"), 1),
            Question("Where is Bruno?", listOf("In the garden", "At school", "In the kitchen"), 0),
            Question("Where is the ball at last?", listOf("Under the sofa", "In the tree", "Under a bush"), 2),
            Question("What does Mimi say to Bruno at the end?", listOf("Goodbye!", "Thank you!", "I'm sorry."), 1),
            Question("Bruno is a ___.", listOf("cat", "bird", "dog"), 2),
        ),
    ),
    Story(
        "market", "🛍️", "Max Goes to the Market", "A1–A2 · tawar-menawar", "m1",
        scenes = listOf(
            Scene("m1", "Narrator", "On Saturday, Max the dog goes to the market with his friend Luna the cat.", "m2"),
            Scene("m2", "Max", "I want to buy some apples and bread.", "m3"),
            Scene("m3", "Luna", "I need milk and fish. Let's go!", "m4"),
            Scene("m4", "Narrator", "At the first shop, Mr. Pug sells fresh apples.", "m5"),
            Scene("m5", "Max", "Good morning! How much are the apples?", "m6"),
            Scene("m6", "Mr. Pug", "Apples are ten thousand rupiah for one kilo.", "m7"),
            Scene(
                "m7", "Max", "Hmm...",
                choices = listOf(
                    Choice("\"It's too expensive. Can you make it cheaper?\"", "m8a"),
                    Choice("\"OK, one kilo, please.\"", "m8b"),
                ),
            ),
            Scene("m8a", "Mr. Pug", "Okay, eight thousand rupiah for you today.", "m9"),
            Scene("m8b", "Mr. Pug", "Thank you! Here you are.", "m9"),
            Scene("m9", "Narrator", "Max pays and puts the apples in his bag. Then he and Luna buy bread, milk and fish. They go home happy. The end."),
        ),
        quiz = listOf(
            Question("Who goes to the market with Max?", listOf("Mimi", "Luna", "Bruno"), 1),
            Question("What does Max want to buy?", listOf("Apples and bread", "Milk and fish", "Rice and eggs"), 0),
            Question("What does Luna need?", listOf("Bread and apples", "Milk and fish", "Sugar and salt"), 1),
            Question("How much are the apples at first?", listOf("Ten thousand rupiah for one kilo", "Eight thousand rupiah for one kilo", "They are free"), 0),
            Question("At the end, Max and Luna go home ___.", listOf("angry", "sad", "happy"), 2),
        ),
    ),
    Story(
        "rainy", "🌧️", "Luna's Rainy Day", "A2 · cuaca & kue", "r1",
        scenes = listOf(
            Scene("r1", "Narrator", "It is raining today. Luna the cat stays at home.", "r2"),
            Scene(
                "r2", "Luna", "I feel bored. I have nothing to do.",
                choices = listOf(
                    Choice("Read a book", "r3a"),
                    Choice("Call Max", "r3b"),
                ),
            ),
            Scene("r3a", "Narrator", "Luna reads for one hour, but she still feels bored. Then her phone rings.", "r4"),
            Scene("r3b", "Narrator", "Luna picks up the phone and calls her friend Max.", "r4"),
            Scene("r4", "Max", "Hi, Luna! It is rainy. Do you want to bake a cake?", "r5"),
            Scene("r5", "Luna", "Great idea! I have flour and eggs.", "r6"),
            Scene("r6", "Max", "I have sugar and chocolate. I will bring them now.", "r7"),
            Scene("r7", "Narrator", "Max puts on his raincoat and walks to Luna's house. They bake a chocolate cake together.", "r8"),
            Scene("r8", "Luna", "This cake is delicious! Thank you, Max."),
        ),
        quiz = listOf(
            Question("What is the weather like?", listOf("Sunny", "Rainy", "Cold and snowy"), 1),
            Question("How does Luna feel at first?", listOf("Bored", "Hungry", "Angry"), 0),
            Question("What does Luna have?", listOf("Sugar and chocolate", "Flour and eggs", "Milk and bread"), 1),
            Question("What does Max bring?", listOf("Flour and eggs", "A book", "Sugar and chocolate"), 2),
            Question("What kind of cake do they bake?", listOf("Chocolate cake", "Cheese cake", "Banana cake"), 0),
        ),
    ),
)

val radioShows = listOf(
    RadioShow(
        "news", "🌤️", "Zia FM Morning News", "Cuaca, lalu lintas, dan lagu pagi",
        lines = listOf(
            Line("Mimi", "Good morning, everyone! Welcome to Zia FM. I am Mimi."),
            Line("Bruno", "And I am Bruno. It is seven o'clock on Monday morning."),
            Line("Mimi", "Here is the weather. Today is sunny and hot. The temperature is thirty-two degrees."),
            Line("Bruno", "Don't forget your water bottle and your hat!"),
            Line("Mimi", "Now the traffic. The road near the station is busy. Please leave home early."),
            Line("Bruno", "And our song of the day is Happy Paws. Enjoy!"),
        ),
        quiz = listOf(
            Question("What day is it?", listOf("Sunday", "Monday", "Friday"), 1),
            Question("What is the weather today?", listOf("Rainy and cold", "Cloudy", "Sunny and hot"), 2),
            Question("What should you not forget?", listOf("Water bottle and hat", "Umbrella and coat", "Book and pen"), 0),
            Question("Which road is busy?", listOf("The road near the market", "The road near the station", "The road near the school"), 1),
            Question("What is the song of the day?", listOf("Happy Paws", "Sunny Day", "Good Morning"), 0),
        ),
    ),
    RadioShow(
        "cooking", "🍳", "Cooking Corner", "Resep nasi goreng sederhana",
        lines = listOf(
            Line("Luna", "Welcome to Cooking Corner. Today we make fried rice."),
            Line("Max", "I love fried rice! What do we need?"),
            Line("Luna", "You need two cups of rice, two eggs, one onion and a little salt."),
            Line("Max", "First, I cut the onion, right?"),
            Line("Luna", "Yes. Then fry the onion for two minutes. Add the eggs and the rice."),
            Line("Max", "And finally, add the salt. It smells so good!"),
            Line("Luna", "Enjoy your meal, listeners!"),
        ),
        quiz = listOf(
            Question("What dish do they make?", listOf("Fried rice", "Noodle soup", "Chocolate cake"), 0),
            Question("How many eggs do they need?", listOf("One", "Two", "Three"), 1),
            Question("What is the first step?", listOf("Add the salt", "Add the rice", "Cut the onion"), 2),
            Question("How long do you fry the onion?", listOf("Two minutes", "Ten minutes", "One hour"), 0),
            Question("What do you add at the end?", listOf("Salt", "Sugar", "Milk"), 0),
        ),
    ),
    RadioShow(
        "pettalk", "🎙️", "Pet Talk: A Day with Max", "Wawancara kebiasaan harian",
        lines = listOf(
            Line("Mimi", "Today we talk to Max. Hi, Max!"),
            Line("Max", "Hello, Mimi. Thanks for having me."),
            Line("Mimi", "What time do you wake up?"),
            Line("Max", "I wake up at five. I love the morning."),
            Line("Mimi", "What do you do after that?"),
            Line("Max", "I run in the park for thirty minutes, then I have breakfast."),
            Line("Mimi", "And in the evening?"),
            Line("Max", "I read a book and go to sleep at nine."),
        ),
        quiz = listOf(
            Question("What time does Max wake up?", listOf("At five", "At seven", "At nine"), 0),
            Question("Where does Max run?", listOf("At the beach", "In the park", "At school"), 1),
            Question("How long does he run?", listOf("Ten minutes", "Thirty minutes", "One hour"), 1),
            Question("What does Max do in the evening?", listOf("Plays football", "Watches TV", "Reads a book"), 2),
            Question("What time does Max go to sleep?", listOf("At nine", "At ten", "At midnight"), 0),
        ),
    ),
)

// ---------- Layar ----------

@Composable
fun StoriesHome(progress: Progress, go: (String) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Stories & Radio", onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionTitle("📖 Interactive Stories", "Baca & dengar cerita, pilih jalan ceritanya, lalu latihan membaca") }
            items(stories) { s ->
                ItemCard(s.emoji, s.title, s.level, badge = progress.get("story_${s.id}"), total = s.quiz.size) { go("story:${s.id}") }
            }
            item { SectionTitle("📻 Zia FM Radio", "Dengarkan siaran radio, teks tersembunyi, lalu jawab soal mendengarkan") }
            items(radioShows) { r ->
                ItemCard(r.emoji, r.title, r.blurb, badge = progress.get("radio_${r.id}"), total = r.quiz.size) { go("radio:${r.id}") }
            }
        }
    }
}

@Composable
fun StoryScreen(story: Story, speaker: Speaker, progress: Progress, onBack: () -> Unit) {
    var quiz by remember { mutableStateOf(false) }
    val trail = remember { mutableStateListOf(story.start) }
    val byId = remember { story.scenes.associateBy { it.id } }
    val listState = rememberLazyListState()
    DisposableEffect(Unit) { onDispose { speaker.stop() } }

    Column(Modifier.fillMaxSize()) {
        TopBar("${story.emoji} ${story.title}", onBack)
        if (quiz) {
            QuizRunner("story_${story.id}", story.quiz, { progress.put("story_${story.id}", it) }) { _, _, retry ->
                DuoButton(onClick = retry, kind = DuoKind.Outline, modifier = Modifier.fillMaxWidth()) { Text("ULANGI KUIS") }
                TextButton(onClick = onBack) { Text("Kembali ke Stories & Radio", color = DuoSub, fontWeight = FontWeight.Bold) }
            }
        } else {
            val current = byId.getValue(trail.last())
            LaunchedEffect(trail.size) {
                speaker.say(current.text, voice = charOf(current.who).voice)
                listState.animateScrollToItem(trail.size - 1)
            }
            LazyColumn(
                Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(trail.toList()) { i, id ->
                    val sc = byId.getValue(id)
                    Bubble(sc.who, sc.text, highlight = i == trail.lastIndex) {
                        speaker.say(sc.text, voice = charOf(sc.who).voice)
                    }
                }
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val nx = current.next
                when {
                    current.choices.isNotEmpty() -> {
                        Text("Pilih apa yang terjadi selanjutnya:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DuoText)
                        current.choices.forEach { c ->
                            DuoButton(onClick = { trail.add(c.to) }, kind = DuoKind.Outline, modifier = Modifier.fillMaxWidth()) { Text(c.text) }
                        }
                    }
                    nx != null -> DuoButton(onClick = { trail.add(nx) }, modifier = Modifier.fillMaxWidth()) { Text("LANJUT ▶") }
                    else -> DuoButton(onClick = { speaker.stop(); quiz = true }, kind = DuoKind.Blue, modifier = Modifier.fillMaxWidth()) {
                        Text("LATIHAN PEMAHAMAN BACAAN ▶")
                    }
                }
            }
        }
    }
}

@Composable
fun RadioScreen(show: RadioShow, speaker: Speaker, progress: Progress, onBack: () -> Unit) {
    var quiz by remember { mutableStateOf(false) }
    var hide by remember { mutableStateOf(false) }
    var slow by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var cur by remember { mutableStateOf(-1) }
    val listState = rememberLazyListState()
    DisposableEffect(Unit) { onDispose { speaker.stop(); speaker.speedFactor = 1f } }
    // Transkrip ikut bergulir mengikuti audio: baris yang sedang dibacakan selalu terlihat.
    LaunchedEffect(cur) { if (cur >= 0) listState.animateScrollToItem(cur) }

    fun stopAll() { speaker.stop(); playing = false; cur = -1 }

    Column(Modifier.fillMaxSize()) {
        TopBar("${show.emoji} ${show.title}", onBack)
        if (quiz) {
            QuizRunner("radio_${show.id}", show.quiz, { progress.put("radio_${show.id}", it) }) { _, _, retry ->
                DuoButton(onClick = retry, kind = DuoKind.Outline, modifier = Modifier.fillMaxWidth()) { Text("ULANGI KUIS") }
                TextButton(onClick = { quiz = false }) { Text("Dengarkan lagi", color = DuoBlue, fontWeight = FontWeight.Bold) }
                TextButton(onClick = onBack) { Text("Kembali ke Stories & Radio", color = DuoSub, fontWeight = FontWeight.Bold) }
            }
        } else {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!playing) {
                        DuoButton(onClick = {
                            playing = true
                            speaker.speedFactor = if (slow) 0.7f else 1f
                            speaker.playSequence(
                                show.lines.map { it.text to charOf(it.speaker).voice },
                                onLine = { cur = it },
                                onEnd = { playing = false; cur = -1 },
                            )
                        }, kind = DuoKind.Blue) { Text("▶ PUTAR SIARAN") }
                    } else {
                        DuoButton(onClick = { stopAll() }, kind = DuoKind.Red) { Text("⏹ BERHENTI") }
                    }
                    DuoButton(onClick = { stopAll(); quiz = true }) { Text("MULAI SOAL ▶") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = hide, onCheckedChange = { hide = it }, colors = SwitchDefaults.colors(checkedTrackColor = DuoGreen))
                    Text("  Sembunyikan teks (latihan mendengarkan)", fontSize = 13.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = slow, onCheckedChange = { slow = it }, colors = SwitchDefaults.colors(checkedTrackColor = DuoGreen))
                    Text("  🐢 Putar pelan", fontSize = 13.sp)
                }
            }
            LazyColumn(
                Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(show.lines) { i, line ->
                    Bubble(line.speaker, line.text, hidden = hide, highlight = cur == i) {
                        stopAll()
                        speaker.say(line.text, voice = charOf(line.speaker).voice)
                    }
                }
            }
        }
    }
}
