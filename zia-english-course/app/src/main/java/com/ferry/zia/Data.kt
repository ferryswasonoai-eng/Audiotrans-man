package com.ferry.zia

data class Vocab(val word: String, val meaning: String, val example: String)
data class Line(val speaker: String, val text: String)
data class Question(val prompt: String, val options: List<String>, val answer: Int)
data class Lesson(
    val no: Int,
    val emoji: String,
    val title: String,
    val goal: String,
    val vocab: List<Vocab>,
    val dialogue: List<Line>,
    val quiz: List<Question>,
)

const val PASS_MARK = 3

val lessons = listOf(
    Lesson(
        1, "👋", "Greetings & Introductions", "Menyapa dan memperkenalkan diri",
        vocab = listOf(
            Vocab("Hello", "Halo", "Hello, my name is Zia."),
            Vocab("Good morning", "Selamat pagi", "Good morning, teacher."),
            Vocab("Good evening", "Selamat malam (saat bertemu)", "Good evening, everyone."),
            Vocab("Goodbye", "Selamat tinggal", "Goodbye, see you tomorrow."),
            Vocab("Please", "Tolong / silakan", "Sit down, please."),
            Vocab("Thank you", "Terima kasih", "Thank you for your help."),
            Vocab("Sorry", "Maaf", "Sorry, I am late."),
            Vocab("Nice to meet you", "Senang bertemu denganmu", "Nice to meet you, Ben."),
        ),
        dialogue = listOf(
            Line("Zia", "Hello! My name is Zia."),
            Line("Ben", "Hi, Zia. I am Ben. Nice to meet you."),
            Line("Zia", "Nice to meet you, too. How are you?"),
            Line("Ben", "I'm fine, thank you. And you?"),
            Line("Zia", "I'm good. Goodbye, Ben!"),
        ),
        quiz = listOf(
            Question("You meet your teacher at 8 a.m. You say:", listOf("Good night", "Good morning", "Goodbye"), 1),
            Question("Someone helps you. You say:", listOf("Sorry", "Please", "Thank you"), 2),
            Question("My name ___ Zia.", listOf("am", "is", "are"), 1),
            Question("\"Nice to meet you.\" Best reply:", listOf("Nice to meet you, too.", "Good night.", "I am twelve."), 0),
            Question("\"How are you?\" Best reply:", listOf("My name is Ben.", "I'm fine, thank you.", "Goodbye."), 1),
        ),
    ),
    Lesson(
        2, "🔢", "Numbers & Days", "Angka, hari, dan jam",
        vocab = listOf(
            Vocab("twelve", "dua belas (12)", "There are twelve months in a year."),
            Vocab("twenty", "dua puluh (20)", "I am twenty years old."),
            Vocab("one hundred", "seratus (100)", "The book costs one hundred rupiah."),
            Vocab("Monday", "Senin", "I have English class on Monday."),
            Vocab("Sunday", "Minggu", "We rest on Sunday."),
            Vocab("today", "hari ini", "Today is Friday."),
            Vocab("tomorrow", "besok", "See you tomorrow."),
            Vocab("o'clock", "pukul (jam tepat)", "It is seven o'clock."),
        ),
        dialogue = listOf(
            Line("Ben", "What day is it today?"),
            Line("Zia", "Today is Monday."),
            Line("Ben", "What time is the class?"),
            Line("Zia", "It is at nine o'clock."),
            Line("Ben", "Great! See you tomorrow."),
        ),
        quiz = listOf(
            Question("Which number is \"twenty\"?", listOf("12", "20", "2"), 1),
            Question("The day after Monday is:", listOf("Tuesday", "Sunday", "Friday"), 0),
            Question("\"It is seven o'clock.\" means:", listOf("7:30", "7:15", "7:00"), 2),
            Question("Today is Friday. Tomorrow is ___.", listOf("Thursday", "Saturday", "Monday"), 1),
            Question("How many days are in a week?", listOf("Five", "Seven", "Ten"), 1),
        ),
    ),
    Lesson(
        3, "👨‍👩‍👧", "Me & My Family", "Mengenalkan keluarga dengan am / is / are",
        vocab = listOf(
            Vocab("mother", "ibu", "My mother is a nurse."),
            Vocab("father", "ayah", "My father is at work."),
            Vocab("sister", "saudara perempuan", "She is my sister."),
            Vocab("brother", "saudara laki-laki", "He is my brother."),
            Vocab("friend", "teman", "Ben is my friend."),
            Vocab("teacher", "guru", "Ms. Rina is our teacher."),
            Vocab("student", "pelajar / siswa", "I am a student."),
            Vocab("family", "keluarga", "I love my family."),
        ),
        dialogue = listOf(
            Line("Ben", "Who is this?"),
            Line("Zia", "This is my sister. Her name is Ani."),
            Line("Ben", "Is she a student?"),
            Line("Zia", "Yes, she is. My parents are teachers."),
            Line("Ben", "You have a nice family."),
        ),
        quiz = listOf(
            Question("I ___ a student.", listOf("am", "is", "are"), 0),
            Question("She ___ my sister.", listOf("am", "is", "are"), 1),
            Question("They ___ my friends.", listOf("is", "am", "are"), 2),
            Question("Your father's wife is your ___.", listOf("sister", "mother", "teacher"), 1),
            Question("Ani is my mother's daughter. Ani is my ___.", listOf("sister", "brother", "friend"), 0),
        ),
    ),
    Lesson(
        4, "⏰", "Daily Routine", "Kegiatan sehari-hari dengan Present Simple",
        vocab = listOf(
            Vocab("wake up", "bangun tidur", "I wake up at six."),
            Vocab("brush my teeth", "menyikat gigi", "I brush my teeth after breakfast."),
            Vocab("have breakfast", "sarapan", "We have breakfast at seven."),
            Vocab("go to school", "pergi ke sekolah", "She goes to school by bus."),
            Vocab("go to work", "pergi bekerja", "My father goes to work early."),
            Vocab("study", "belajar", "I study English every night."),
            Vocab("go home", "pulang", "We go home at five."),
            Vocab("sleep", "tidur", "I sleep at ten."),
        ),
        dialogue = listOf(
            Line("Ben", "What time do you wake up?"),
            Line("Zia", "I wake up at six o'clock."),
            Line("Ben", "Do you have breakfast at home?"),
            Line("Zia", "Yes, I do. Then I go to school."),
            Line("Ben", "I study English every night."),
        ),
        quiz = listOf(
            Question("I ___ breakfast at seven.", listOf("has", "have", "having"), 1),
            Question("She ___ to school every day.", listOf("go", "goes", "going"), 1),
            Question("He ___ like coffee.", listOf("doesn't", "don't", "isn't"), 0),
            Question("Which sentence is correct?", listOf("I wakes up at six.", "I waking up at six.", "I wake up at six."), 2),
            Question("We ___ home at five.", listOf("go", "goes", "is"), 0),
        ),
    ),
    Lesson(
        5, "🛒", "Food & Shopping", "Memesan makanan dan bertanya harga",
        vocab = listOf(
            Vocab("rice", "nasi / beras", "I eat rice every day."),
            Vocab("water", "air", "A glass of water, please."),
            Vocab("coffee", "kopi", "I'd like a coffee."),
            Vocab("bread", "roti", "We buy bread at the shop."),
            Vocab("How much is it?", "Berapa harganya?", "How much is it? It's ten thousand rupiah."),
            Vocab("I'd like ...", "Saya mau ... (sopan)", "I'd like some tea, please."),
            Vocab("expensive", "mahal", "This bag is expensive."),
            Vocab("cheap", "murah", "The bread is cheap."),
        ),
        dialogue = listOf(
            Line("Waiter", "Good afternoon. What would you like?"),
            Line("Zia", "I'd like rice and a glass of water, please."),
            Line("Waiter", "Anything else?"),
            Line("Zia", "No, that's all. How much is it?"),
            Line("Waiter", "It's twenty thousand rupiah."),
        ),
        quiz = listOf(
            Question("\"How much is this?\" asks about the ___.", listOf("price", "time", "name"), 0),
            Question("Order politely: \"___ a coffee, please.\"", listOf("I give", "I'd like", "I am"), 1),
            Question("The opposite of \"cheap\" is:", listOf("small", "expensive", "good"), 1),
            Question("Waiter: \"Anything else?\" Best reply:", listOf("No, that's all. Thank you.", "Yes, I am Zia.", "It is Monday."), 0),
            Question("\"Tea or coffee?\" Best reply:", listOf("Coffee, please.", "Yes, please.", "Twelve."), 0),
        ),
    ),
)
