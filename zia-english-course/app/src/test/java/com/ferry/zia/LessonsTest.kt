package com.ferry.zia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Menjaga data kursus: nomor berurutan (kunci progres) dan setiap soal bisa dijawab. */
class LessonsTest {
    @Test
    fun lessonsAreCompleteAndInOrder() {
        assertEquals((1..lessons.size).toList(), lessons.map { it.no })
        assertEquals(lessons.size, lessons.map { it.title }.toSet().size)
        for (l in lessons) {
            assertEquals("kosakata step ${l.no}", 8, l.vocab.size)
            assertEquals("soal step ${l.no}", 5, l.quiz.size)
            assertTrue("dialog step ${l.no}", l.dialogue.size >= 5)
            for (q in l.quiz) {
                assertTrue("jawaban step ${l.no}: ${q.prompt}", q.answer in q.options.indices)
                assertEquals("pilihan ganda step ${l.no}: ${q.prompt}", q.options.size, q.options.toSet().size)
            }
        }
    }
}
