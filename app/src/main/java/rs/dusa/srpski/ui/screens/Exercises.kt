package rs.dusa.srpski.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.dusa.srpski.app
import rs.dusa.srpski.data.Checker
import rs.dusa.srpski.data.Drill
import rs.dusa.srpski.data.Motivation
import rs.dusa.srpski.data.Phrase
import rs.dusa.srpski.data.Reading
import rs.dusa.srpski.data.Translit
import rs.dusa.srpski.data.WordMark
import rs.dusa.srpski.ui.components.ListenRow
import rs.dusa.srpski.ui.components.Panel
import rs.dusa.srpski.ui.components.PhraseBlock
import rs.dusa.srpski.ui.components.PrimaryButton
import rs.dusa.srpski.ui.components.RoundIconButton
import rs.dusa.srpski.ui.components.SecondaryButton
import rs.dusa.srpski.ui.components.SectionLabel
import rs.dusa.srpski.ui.components.SpeakPanel
import rs.dusa.srpski.ui.theme.C
import rs.dusa.srpski.ui.theme.CyrFont

/** Шаг урока или повторения. */
sealed interface Step {
    val phraseId: String? get() = null
    val tag: String get() = ""

    data class Intro(val p: Phrase) : Step
    data class Grammar(val title: String, val text: String, val refId: String) : Step
    data class ListenChoose(val p: Phrase, val options: List<String>) : Step {
        override val phraseId get() = p.id; override val tag get() = "listen"
    }
    data class ChooseSr(val p: Phrase, val options: List<Phrase>) : Step {
        override val phraseId get() = p.id; override val tag get() = "meaning"
    }
    data class Build(val p: Phrase, val pieces: List<String>) : Step {
        override val phraseId get() = p.id; override val tag get() = "build"
    }
    data class Type(val p: Phrase) : Step {
        override val phraseId get() = p.id; override val tag get() = "writing"
    }
    data class Gap(val d: Drill) : Step {
        override val tag get() = d.tag
    }
    data class Speak(val p: Phrase) : Step {
        override val phraseId get() = p.id; override val tag get() = "speak"
    }
    data class Read(val r: Reading) : Step {
        override val tag get() = "reading"
    }

    val graded: Boolean get() = this !is Intro && this !is Grammar

    /** Фраза, к которой относится шаг (включая знакомство с ней). */
    val anyPhraseId: String? get() = if (this is Intro) p.id else phraseId
}

/** Названия навыков для экрана прогресса. */
val skillNames = mapOf(
    "listen" to "Понимание на слух",
    "meaning" to "Значение фраз",
    "build" to "Порядок слов",
    "writing" to "Письмо на слух",
    "speak" to "Произношение",
    "diacritics" to "Буквы č, ć, š, ž, đ",
    "reading" to "Чтение текстов",
)

/**
 * Показывает шаг. [onDone] вызывается с результатом:
 * true/false — для заданий с проверкой, null — для объяснений и пропуска.
 */
@Composable
fun StepView(step: Step, onDone: (Boolean?) -> Unit, openReference: (String) -> Unit, onKnown: ((String) -> Unit)? = null) {
    when (step) {
        is Step.Intro -> IntroStep(step.p, onDone, onKnown)
        is Step.Grammar -> GrammarStep(step, onDone, openReference)
        is Step.ListenChoose -> ListenChooseStep(step, onDone)
        is Step.ChooseSr -> ChooseSrStep(step, onDone)
        is Step.Build -> BuildStep(step, onDone)
        is Step.Type -> TypeStep(step, onDone)
        is Step.Gap -> GapStep(step, onDone)
        is Step.Speak -> SpeakStep(step, onDone)
        is Step.Read -> ReadStep(step, onDone)
    }
}

// ---------- Объяснение / знакомство ----------

@Composable
private fun IntroStep(p: Phrase, onDone: (Boolean?) -> Unit, onKnown: ((String) -> Unit)?) {
    val tts = app().tts
    LaunchedEffect(p.id) { tts.speak(p.sr) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Panel(Modifier.fillMaxWidth()) {
            SectionLabel("Новая фраза")
            PhraseBlock(p.sr, p.ru)
        }
        ListenRow(p.sr)
        if (p.lit.isNotBlank() || p.note.isNotBlank()) {
            Panel(Modifier.fillMaxWidth(), color = C.Tint, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                if (p.lit.isNotBlank()) Text("Дословно: ${p.lit}", style = MaterialTheme.typography.bodyMedium.copy(color = C.SageText))
                if (p.note.isNotBlank()) Text(p.note, style = MaterialTheme.typography.bodyMedium.copy(color = C.Ink))
            }
        }
        SpeakPanel(p.sr)
        if (onKnown != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Уже знаю", { onKnown(p.id) }, Modifier.weight(1f))
                PrimaryButton("Дальше", { onDone(null) }, Modifier.weight(1f))
            }
        } else {
            PrimaryButton("Дальше", { onDone(null) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun GrammarStep(s: Step.Grammar, onDone: (Boolean?) -> Unit, openReference: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Panel(Modifier.fillMaxWidth()) {
            SectionLabel("Грамматика")
            Text(s.title, style = MaterialTheme.typography.headlineMedium)
            RichText(s.text)
        }
        if (s.refId.isNotBlank()) {
            SecondaryButton("Подробнее в справочнике", { openReference(s.refId) }, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Filled.MenuBook)
        }
        PrimaryButton("Понятно, дальше", { onDone(null) }, Modifier.fillMaxWidth())
    }
}

/** Текст с простыми пометками: **жирное**, строки, начинающиеся с «• ». Сербские примеры в [[...]] — с кириллицей. */
@Composable
fun RichText(text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        text.split("\n").filter { it.isNotBlank() }.forEach { line ->
            val ex = Regex("^\\[\\[(.+?)\\]\\](?:\\s*—\\s*(.*))?$").find(line.trim())
            if (ex != null) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface2).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(Translit.plain(ex.groupValues[1]), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = C.Ink)
                    Text(Translit.toCyrillic(ex.groupValues[1]), fontFamily = CyrFont, fontSize = 15.sp, color = C.SageLight)
                    if (ex.groupValues[2].isNotBlank()) Text(ex.groupValues[2], style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Text(bold(line), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private fun bold(line: String) = androidx.compose.ui.text.buildAnnotatedString {
    val parts = line.split("**")
    parts.forEachIndexed { i, part ->
        if (i % 2 == 1) {
            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.ExtraBold, color = C.TerraLight))
            append(part); pop()
        } else append(part)
    }
}

// ---------- Обратная связь ----------

@Composable
fun Feedback(correct: Boolean, p: Phrase?, extra: String = "", onContinue: () -> Unit, title: String? = null) {
    val seed = remember { kotlin.random.Random.nextInt() }
    Panel(Modifier.fillMaxWidth(), color = if (correct) C.Tint else C.Wrong) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(if (correct) C.Moss else C.WrongStrong), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Text(
                title ?: if (correct) "Засчитано!" else "Правильно так:",
                style = MaterialTheme.typography.titleLarge.copy(color = if (correct) C.SageText else C.TerraText),
            )
        }
        if (p != null) PhraseBlock(p.sr, p.ru, big = false)
        if (extra.isNotBlank()) {
            Text(extra, style = MaterialTheme.typography.bodyMedium.copy(color = C.Ink), modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(C.Bg).padding(10.dp))
        }
        Text(
            Motivation.pick(if (correct) Motivation.afterCorrect else Motivation.afterMistake, seed),
            style = MaterialTheme.typography.bodyMedium.copy(color = if (correct) C.SageText else C.TerraText),
        )
        PrimaryButton("Продолжить", onContinue, Modifier.fillMaxWidth(), color = if (correct) C.Moss else C.Terra)
    }
}

@Composable
private fun OptionCard(text: String, state: Int, onClick: () -> Unit, cyr: String? = null) {
    // state: 0 — обычный, 1 — выбран верно, 2 — выбран неверно, 3 — правильный (подсветка после ошибки)
    val border = when (state) { 1, 3 -> C.Sage; 2 -> C.TerraText; else -> C.Line }
    Column(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(18.dp))
            .background(if (state == 2) C.Wrong else if (state == 1 || state == 3) C.Tint else C.Surface)
            .border(2.dp, border, RoundedCornerShape(18.dp))
            .clickable(enabled = state == 0, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp))
        if (cyr != null) Text(cyr, fontFamily = CyrFont, fontSize = 14.sp, color = C.SageLight)
    }
}

// ---------- Слушай и выбери перевод ----------

@Composable
private fun ListenChooseStep(s: Step.ListenChoose, onDone: (Boolean?) -> Unit) {
    val tts = app().tts
    var picked by remember(s) { mutableStateOf<Int?>(null) }
    LaunchedEffect(s) { tts.speak(s.p.sr) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Послушай и выбери перевод", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.AutoMirrored.Filled.VolumeUp, "Прослушать", { tts.speak(s.p.sr) }, color = C.Moss, tint = Color.White, size = 72)
            SecondaryButton("Медленнее", { tts.speak(s.p.sr, slow = true) })
        }
        s.options.forEachIndexed { i, o ->
            val st = when {
                picked == null -> 0
                i == picked && o == s.p.ru -> 1
                i == picked -> 2
                o == s.p.ru -> 3
                else -> 0
            }
            OptionCard(o, st, { picked = i })
        }
        picked?.let { i ->
            val ok = s.options[i] == s.p.ru
            Feedback(ok, s.p, onContinue = { onDone(ok) })
        }
    }
}

// ---------- Перевод → выбери сербскую фразу ----------

@Composable
private fun ChooseSrStep(s: Step.ChooseSr, onDone: (Boolean?) -> Unit) {
    val tts = app().tts
    var picked by remember(s) { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Как сказать по-сербски?", style = MaterialTheme.typography.headlineMedium)
        Panel(Modifier.fillMaxWidth()) { Text(s.p.ru, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp)) }
        s.options.forEachIndexed { i, o ->
            val st = when {
                picked == null -> 0
                i == picked && o.id == s.p.id -> 1
                i == picked -> 2
                o.id == s.p.id -> 3
                else -> 0
            }
            OptionCard(o.latin, st, { picked = i; tts.speak(o.sr) })
        }
        picked?.let { i ->
            val ok = s.options[i].id == s.p.id
            Feedback(ok, s.p, onContinue = { onDone(ok) })
        }
    }
}

// ---------- Собери фразу ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildStep(s: Step.Build, onDone: (Boolean?) -> Unit) {
    val tts = app().tts
    val chosen = remember(s) { mutableStateListOf<Int>() }
    var checked by remember(s) { mutableStateOf<Boolean?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Собери фразу", style = MaterialTheme.typography.headlineMedium)
        Panel(Modifier.fillMaxWidth()) { Text(s.p.ru, style = MaterialTheme.typography.titleLarge) }
        FlowRow(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(18.dp)).background(C.Surface2).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chosen.forEach { idx ->
                WordChip(s.pieces[idx], enabled = checked == null, filled = true) { chosen.remove(idx) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.pieces.forEachIndexed { idx, w ->
                if (idx !in chosen) WordChip(w, enabled = checked == null, filled = false) { chosen.add(idx); }
            }
        }
        if (checked == null) {
            PrimaryButton("Проверить", {
                val answer = chosen.joinToString(" ") { s.pieces[it] }
                val ok = Checker.tokens(answer) == Checker.tokens(s.p.sr)
                checked = ok
                tts.speak(s.p.sr)
            }, Modifier.fillMaxWidth(), enabled = chosen.isNotEmpty())
        } else {
            Feedback(checked == true, s.p, onContinue = { onDone(checked) })
        }
    }
}

@Composable
private fun WordChip(text: String, enabled: Boolean, filled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (filled) C.Moss else C.Surface)
            .border(1.5.dp, if (filled) C.Moss else C.Line, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium.copy(color = if (filled) Color.White else C.Ink, fontSize = 17.sp))
    }
}

// ---------- Послушай и напиши ----------

@Composable
private fun TypeStep(s: Step.Type, onDone: (Boolean?) -> Unit) {
    val a = app()
    var text by remember(s) { mutableStateOf("") }
    var result by remember(s) { mutableStateOf<rs.dusa.srpski.data.CheckResult?>(null) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(s) { a.tts.speak(s.p.sr) }
    fun check() {
        if (result != null || text.isBlank()) return
        // После проверки поле закрыто: убираем фокус и клавиатуру, чтобы ничего не «висело».
        focus.clearFocus(force = true)
        keyboard?.hide()
        val res = Checker.check(s.p.sr, text)
        result = res
        a.progress.record("diacritics", res.letterHints.isEmpty())
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Послушай и напиши, что услышал", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.AutoMirrored.Filled.VolumeUp, "Прослушать", { a.tts.speak(s.p.sr) }, color = C.Moss, tint = Color.White, size = 72)
            SecondaryButton("Медленнее", { a.tts.speak(s.p.sr, slow = true) })
        }
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            readOnly = result != null,
            enabled = result == null,
            singleLine = true,
            label = { Text("Твой ответ (латиницей или кириллицей)") },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.titleLarge,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = false, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { check() }),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Sage, unfocusedBorderColor = C.Line, cursorColor = C.Sage, focusedLabelColor = C.Ink, unfocusedLabelColor = C.Muted, focusedPlaceholderColor = C.Muted, unfocusedPlaceholderColor = C.Muted, focusedTextColor = C.Ink, unfocusedTextColor = C.Ink, disabledTextColor = C.Ink, disabledBorderColor = C.Line, disabledLabelColor = C.Muted),
        )
        val r = result
        if (r == null) {
            PrimaryButton("Проверить", { check() }, Modifier.fillMaxWidth(), enabled = text.isNotBlank())
        } else {
            val extra = buildString {
                if (r.letterHints.isNotEmpty()) append("Буквы: ${r.letterHints.joinToString(", ")}. Звучат похоже, но пишутся по-разному. ")
                if (r.words.any { it.mark == WordMark.TYPO }) append("Есть маленькая опечатка, но засчитываю. ")
                if (!r.accepted) append("Ты написал: «$text»")
            }
            Feedback(r.accepted, s.p, extra = extra.trim(), onContinue = { onDone(r.accepted) },
                title = if (r.perfect) "Идеально!" else if (r.accepted) "Засчитано! Почти идеально" else null)
        }
    }
}

// ---------- Вставь форму ----------

@Composable
private fun GapStep(s: Step.Gap, onDone: (Boolean?) -> Unit) {
    val tts = app().tts
    var picked by remember(s) { mutableStateOf<String?>(null) }
    val d = s.d
    val full = d.q.replace("___", d.answer)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Выбери правильную форму", style = MaterialTheme.typography.headlineMedium)
        Panel(Modifier.fillMaxWidth()) {
            Text(
                Translit.plain(d.q.replace("___", picked ?: "____")),
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
            )
            Text(d.ru, style = MaterialTheme.typography.bodyLarge.copy(color = C.Muted))
        }
        d.options.forEach { o ->
            val st = when {
                picked == null -> 0
                o == picked && o == d.answer -> 1
                o == picked -> 2
                o == d.answer -> 3
                else -> 0
            }
            OptionCard(Translit.plain(o), st, { picked = o; tts.speak(full) })
        }
        picked?.let { p ->
            val ok = p == d.answer
            Feedback(ok, Phrase("gap", full, d.ru), extra = d.why, onContinue = { onDone(ok) })
        }
    }
}

// ---------- Скажи вслух ----------

@Composable
private fun SpeakStep(s: Step.Speak, onDone: (Boolean?) -> Unit) {
    var score by remember(s) { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Скажи вслух", style = MaterialTheme.typography.headlineMedium)
        Panel(Modifier.fillMaxWidth()) { PhraseBlock(s.p.sr, s.p.ru) }
        ListenRow(s.p.sr)
        SpeakPanel(s.p.sr) { r -> score = maxOf(score ?: 0, r.score) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Не сейчас", { onDone(null) }, Modifier.weight(1f))
            PrimaryButton("Дальше", { onDone((score ?: 0) >= 60) }, Modifier.weight(1f), enabled = score != null)
        }
    }
}

// ---------- Чтение ----------

@Composable
private fun ReadStep(s: Step.Read, onDone: (Boolean?) -> Unit) {
    val tts = app().tts
    var showRu by remember(s) { mutableStateOf(false) }
    var showCyr by remember(s) { mutableStateOf(false) }
    val answers = remember(s) { mutableStateListOf<Int?>().apply { repeat(s.r.questions.size) { add(null) } } }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionLabel("Чтение")
        Text(s.r.title, style = MaterialTheme.typography.headlineMedium)
        Panel(Modifier.fillMaxWidth()) {
            Text(Translit.plain(s.r.sr), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp))
            if (showCyr) Text(Translit.toCyrillic(s.r.sr), fontFamily = CyrFont, fontSize = 16.sp, lineHeight = 24.sp, color = C.SageLight)
            if (showRu) Text(s.r.ru, style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Слушать", { tts.speak(s.r.sr) }, Modifier.weight(1f))
            SecondaryButton(if (showCyr) "Скрыть ћ" else "Кириллица", { showCyr = !showCyr }, Modifier.weight(1f))
            SecondaryButton(if (showRu) "Скрыть" else "Перевод", { showRu = !showRu }, Modifier.weight(1f))
        }
        s.r.questions.forEachIndexed { qi, q ->
            Text(q.q, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
            q.options.forEachIndexed { oi, o ->
                val a = answers[qi]
                val st = when {
                    a == null -> 0
                    oi == a && oi == q.answer -> 1
                    oi == a -> 2
                    oi == q.answer -> 3
                    else -> 0
                }
                OptionCard(o, st, { answers[qi] = oi })
            }
        }
        if (answers.all { it != null }) {
            val ok = s.r.questions.indices.all { answers[it] == s.r.questions[it].answer }
            Spacer(Modifier.height(4.dp))
            PrimaryButton(if (ok) "Всё верно — дальше" else "Дальше", { onDone(ok) }, Modifier.fillMaxWidth(), color = if (ok) C.Moss else C.Terra)
        }
    }
}
