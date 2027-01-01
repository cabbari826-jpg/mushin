package app.mushin.data

import java.time.LocalDate

/** A plain-text summary for the doctor, built on the phone. */
object Report {
    fun text(p: Profile, entries: List<Entry>, sleep: List<Sleep>, meds: List<Med>, days: Long, ex: Extras = Extras()): String {
        val since = LocalDate.now().minusDays(days)
        val es = entries.filter { Insights.day(it).isAfter(since) }
        val sl = sleep.filter { LocalDate.parse(it.day).isAfter(since) && it.hours > 0 }
        val top = es.flatMap { it.felt }.groupBy { it.name }.mapValues { (_, v) -> v.size to v.map { it.intensity }.average() }
            .entries.sortedByDescending { it.value.first }.take(6)
        return buildString {
            appendLine(I18n.tr("Mushin · сводка" + if (p.name.isNotBlank()) " · ${p.name}" else ""))
            appendLine(I18n.tr("Период: ${if (days > 1000) "всё время" else "последние $days дней"} · записей: ${es.size}"))
            if (p.diagnoses.isNotEmpty()) appendLine(I18n.tr("Диагнозы (со слов): ${p.diagnoses.joinToString { Dx.label(it) }}"))
            if (meds.isNotEmpty()) appendLine(I18n.tr("Лекарства: ${meds.joinToString { "${it.name} (${it.time})" }}"))
            appendLine()
            appendLine(I18n.tr("Чаще всего:"))
            top.forEach { (n, v) -> appendLine(I18n.tr("• $n: ${v.first} раз, средняя сила ${v.second.toInt()}/100")) }
            if (sl.isNotEmpty()) {
                appendLine()
                appendLine(I18n.tr("Сон: в среднем ${"%.1f".format(sl.map { it.hours }.average())} ч, меньше 6 ч: ${sl.count { it.hours < 6 }} ночей из ${sl.size}"))
            }
            // medicines started or stopped in the period, with what changed around them
            val changes = ex.medLog.filter { LocalDate.parse(it.day).isAfter(since) }.sortedBy { it.day }
            if (changes.isNotEmpty()) {
                appendLine(); appendLine(I18n.tr("Смена схемы и самочувствие:"))
                changes.forEach { appendLine("• " + MedTimeline.line(MedTimeline.compare(it, entries, sleep, ex.sideFx))) }
            }
            val fx = ex.sideFx.filter { LocalDate.parse(it.day).isAfter(since) }
            if (fx.isNotEmpty()) {
                appendLine(); appendLine(I18n.tr("Побочные эффекты (отмечены в приложении):"))
                fx.groupBy { it.name }.entries.sortedByDescending { it.value.size }.forEach { (n, v) ->
                    val ds = v.map { LocalDate.parse(it.day) }.sorted()
                    appendLine("• " + I18n.tr(n) + ": " + I18n.tr("${v.size} ${Wrapped.dayWord(v.size)}") + ", " + ds.joinToString(", ") { "${it.dayOfMonth}.${"%02d".format(it.monthValue)}" })
                }
            }
            val visit = ex.notes.filter { it.about == "visit" && java.time.Instant.ofEpochMilli(it.at).atZone(java.time.ZoneId.systemDefault()).toLocalDate().isAfter(since) }.sortedBy { it.at }
            if (visit.isNotEmpty()) {
                appendLine(); appendLine(I18n.tr("Заметки после приёма:"))
                visit.forEach { appendLine("• " + I18n.tr(Insights.whenLabel(Entry(at = it.at, text = "", felt = emptyList()), false)) + ": " + it.text) }
            }
            val pats = Patterns.find(entries, sleep, since, ex.factEdits)
            if (pats.isNotEmpty()) {
                appendLine(); appendLine(I18n.tr("Повторяющиеся темы, сколько раз:"))
                // only what the entries really say: typical steps are hints for the user, not facts for the doctor
                pats.forEach { p ->
                    val own = listOfNotNull(("Мысль" to p.thought).takeIf { p.seen[1] }, ("Что делаю" to p.action).takeIf { p.seen[2] }, ("Что помогло" to p.helped).takeIf { p.seen[3] && p.said })
                    appendLine("• " + I18n.tr(p.title) + ": " + p.times + (if (own.isEmpty()) "" else " (" + own.joinToString("; ") { (k, v) -> I18n.tr(k).lowercase() + ": " + I18n.tr(v) } + ")"))
                }
            }
            appendLine(); appendLine(I18n.tr("Записи:"))
            es.sortedBy { it.at }.forEach { e -> appendLine(I18n.tr("— ${Insights.whenLabel(e, false)} ${Insights.title(e)}") + if (e.text.isNotBlank()) ": ${e.text}" else "") }
            appendLine(); append(I18n.tr("Это наблюдения из дневника, не диагноз."))
        }
    }
}
