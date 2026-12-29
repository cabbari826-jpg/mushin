package app.mushin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.mushin.data.Question
import app.mushin.data.VisitPrep
import app.mushin.ui.Screen
import app.mushin.ui.components.Glass
import app.mushin.ui.components.GlassIconButton
import app.mushin.ui.components.Ic
import app.mushin.ui.components.T
import app.mushin.ui.components.tap
import app.mushin.ui.components.ts
import app.mushin.ui.theme.Mu
import app.mushin.ui.todayLabel

/** Prototype screen 14: before the doctor's visit. */
@Composable
fun VisitScreen(
    sheet: VisitPrep.Sheet, questions: List<Question>,
    onBack: () -> Unit, onQuestions: (List<Question>) -> Unit, onWrite: () -> Unit, onSpeak: () -> Unit,
    notes: List<app.mushin.data.PlainNote> = emptyList(), onDropNote: (app.mushin.data.PlainNote) -> Unit = {}, onPdf: () -> Unit = {},
) {
    var draft by rememberSaveable { mutableStateOf("") }
    Screen {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.padding(horizontal = 4.dp)) { GlassIconButton(Ic.Back, "Назад", onClick = onBack) }
            Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T("К приёму у врача", ts(30f, 800, letterPx = -.5f))
                T(todayLabel() + " · за " + sheet.sinceLabel, ts(15f, 400, Mu.white(.7f)))
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Mu.Blue).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val ink = Color(0xFF06121F)
                T("С ЧЕГО НАЧАТЬ", ts(13f, 800, ink, letterPx = 1.2f))
                T(sheet.start, ts(19f, 800, ink, lineHeight = 1.35f))
                T("Можно просто прочитать это вслух", ts(13f, 600, ink))
            }
            sheet.blocks.forEach { b ->
                Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Head(b.color, b.title)
                        b.items.forEach { T(it, ts(15f, 400, Mu.white(.85f), lineHeight = 1.45f), Modifier.padding(start = 24.dp)) }
                    }
                }
            }
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Head(Mu.Yellow, "Вопросы врачу")
                    if (questions.isEmpty()) T("Запиши, что хочешь спросить, чтобы не забыть в кабинете.", ts(15f, 400, Mu.white(.6f), lineHeight = 1.45f))
                    questions.forEachIndexed { i, q ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp).tap(q.text, androidx.compose.ui.semantics.Role.Checkbox) {
                                onQuestions(questions.mapIndexed { j, x -> if (j == i) x.copy(done = !x.done) else x })
                            },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(24.dp).clip(CircleShape).background(if (q.done) Mu.Yellow else Color.Transparent).border(2.dp, Mu.Yellow, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { if (q.done) T("✓", ts(14f, 900, Mu.Black)) }
                            T(q.text, ts(15f, 400, if (q.done) Mu.white(.5f) else Mu.White, lineHeight = 1.45f).copy(textDecoration = if (q.done) TextDecoration.LineThrough else null), raw = true)
                        }
                    }
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Glass(RoundedCornerShape(24.dp), Modifier.weight(1f).height(48.dp)) {
                            Box(Modifier.fillMaxSize().padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                                if (draft.isEmpty()) T("Добавить вопрос", ts(15f, 400, Mu.white(.45f)))
                                BasicTextField(draft, { draft = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = ts(15f, 400), cursorBrush = SolidColor(Mu.White))
                            }
                        }
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).background(Mu.Yellow).tap("Добавить вопрос") {
                                val d = draft.trim(); if (d.isNotEmpty()) { onQuestions(questions + Question(d)); draft = "" }
                            },
                            contentAlignment = Alignment.Center,
                        ) { T("+", ts(24f, 700, Mu.Black)) }
                    }
                }
            }
            Glass(RoundedCornerShape(28.dp), Modifier.fillMaxWidth().height(56.dp).tap("PDF для врача", onClick = onPdf)) { T("PDF с графиками для врача", ts(15f, 700), Modifier.align(Alignment.Center)) }
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    T("После приёма", ts(17f, 800))
                    T("Запиши, что сказал врач и что изменилось в лечении, пока помнишь. Можно голосом.", ts(14f, 400, Mu.white(.7f), lineHeight = 1.45f))
                    PlainNotes(notes, onDropNote)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(Mu.White).tap("Написать", onClick = onWrite), contentAlignment = Alignment.Center) { T("Написать", ts(15f, 700, Mu.Black)) }
                        Glass(RoundedCornerShape(26.dp), Modifier.weight(1f).height(52.dp).tap("Сказать", onClick = onSpeak)) { T("Сказать", ts(15f, 700), Modifier.align(Alignment.Center)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Head(c: Color, t: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Box(Modifier.size(14.dp).clip(CircleShape).background(c)); T(t, ts(17f, 800))
}

/** Notes that are not mood entries, newest first, with their date and a way to delete. */
@Composable
fun PlainNotes(notes: List<app.mushin.data.PlainNote>, onDrop: (app.mushin.data.PlainNote) -> Unit) {
    notes.sortedByDescending { it.at }.forEach { n ->
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Mu.white(.06f)).padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                T(app.mushin.data.Insights.whenLabel(app.mushin.data.Entry(at = n.at, text = "", felt = emptyList())), ts(12f, 700, Mu.white(.5f)))
                T(n.text, ts(15f, 400, Mu.white(.9f), lineHeight = 1.45f), raw = true)
            }
            Box(Modifier.size(40.dp).clip(CircleShape).tap("Удалить заметку") { onDrop(n) }, contentAlignment = Alignment.Center) { T("×", ts(18f, 500, Mu.white(.5f))) }
        }
    }
}

/** A plain note: a title, a hint and text. No feelings to pick, it never becomes a mood entry. */
@Composable
fun NoteScreen(title: String, hint: String, text: String, onText: (String) -> Unit, onBack: () -> Unit, onVoice: () -> Unit, onSave: () -> Unit) {
    Screen {
        Column(Modifier.fillMaxSize().imePadding().padding(start = 20.dp, end = 20.dp, top = 58.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row { GlassIconButton(Ic.Back, "Назад", onClick = onBack); androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)); GlassIconButton(Ic.Mic, "Сказать голосом", stroke = 1.8f, onClick = onVoice) }
            T(title, ts(28f, 800, letterPx = -.5f, lineHeight = 1.15f))
            Glass(RoundedCornerShape(30.dp), Modifier.fillMaxWidth().weight(1f)) {
                Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
                    if (text.isEmpty()) T(hint, ts(16f, 400, Mu.white(.42f), lineHeight = 1.5f))
                    BasicTextField(text, onText, Modifier.fillMaxSize(), textStyle = ts(16f, 400, lineHeight = 1.5f), cursorBrush = SolidColor(Mu.White))
                }
            }
            app.mushin.ui.components.PrimaryButton("Сохранить заметку") { if (text.isNotBlank()) onSave() }
        }
    }
}
