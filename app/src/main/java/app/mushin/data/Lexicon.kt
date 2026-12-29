package app.mushin.data

/**
 * The dictionary behind emotion detection. Each line: feeling, base strength (1..100), stems.
 * A stem matches any word that starts with it; a phrase is several stems in a row.
 * Written by hand for Mushin (no third-party lexicon, so no licence limits), in three layers:
 * plain words, slang (Russian and English), and everyday chat words and swearing.
 */
internal object Lexicon {
    class Line(val emotion: String, val base: Int, val stems: List<String>)

    private fun l(emotion: String, base: Int, stems: String) = Line(emotion, base, stems.split(',').map { it.trim() }.filter { it.isNotEmpty() })

    val plain = listOf(
        l("Счастье", 70, "счастл, счастье, счастья, счастьем, блаженств, ликую, ликова, восторг, happy, happi, bliss, delight, overjoyed, ecstatic"),
        l("Радость", 55, "рад, радост, радуюс, радуе, радова, обрадова, весел, смеял, смеюс, смешн, улыба, хорошо, хорошее, хороший, приятн, клас, отличн, прекрасн, чудесн, joy, glad, cheerful, laugh, smil, pleas, wonderful, good day"),
        l("Благодарность", 55, "благодар, спасиб, признател, ценю, grateful, gratitude, thank, appreciat"),
        l("Энергия", 55, "энерги, бодр, заряж, полон сил, много сил, активн, energ, energetic, lively, refreshed"),
        l("Воодушевление", 60, "воодушев, вдохнов, окрыл, не терпится, жду не дождусь, мотивир, excited, excit, inspir, thrill, eager, motivated"),
        l("Интерес", 45, "интерес, любопыт, увлек, увлеч, затянул, curious, interest, fascinat, intrigu"),
        l("Спокойствие", 50, "спокой, спокойн, умиротвор, тихо, тише, расслаб, гармони, безмятеж, ровно, calm, peace, relax, serene, at ease"),
        l("Облегчение", 50, "облегч, легче, полегч, отпустил, отпустило, выдохнул, гора с плеч, relief, reliev, weight off"),
        l("Безопасность", 50, "безопас, защищ, уютн, уют, надежн, в безопасности, safe, secure, cozy, protected"),
        l("Грусть", 55, "груст, печал, тоск, плак, плач, слез, грущ, уныл, разочаров, огорч, жаль, жалко, sad, sorrow, cry, cried, tear, gloom, unhappy, disappoint, heartbroken, blue"),
        l("Одиночество", 60, "одинок, одиноч, никому не нуж, не с кем, покинут, брошен, lonely, loneliness, alone, isolat, left out"),
        l("Пустота", 60, "пусто, пустой, пустая, пустот, ничего не чувств, безразлич, бессмыс, opustoshen, опустош, empty, emptiness, numb, pointless, hollow, meaningless"),
        l("Тревога", 60, "тревог, тревож, волну, беспоко, пережива, переживаю, ждал ответа, жду ответа, жду сообщ, проверял телефон, проверяю телефон, накрут, мысли по кругу, не могу перестать думать, anx, worr, nervous, uneasy, overthink"),
        l("Напряжение", 55, "напряж, стресс, нервн, нервнича, не мог сосредоточ, не могу сосредоточ, сжат, дерган, на взводе, неловк, не по себе, tense, tension, stress, on edge, awkward, overwhelm"),
        l("Страх", 65, "страш, страх, боюс, боял, испуг, пуга, паник, ужасно боюсь, afraid, scare, scared, fear, panic, terrif, frighten, dread"),
        l("Злость", 65, "зло, злые, злое, злил, злоб, злюк, злюс, злит, злой, злая, бешен, ярост, гнев, взбес, angry, anger, furious, rage, livid, pissed"),
        l("Раздражение", 55, "раздраж, достал, надоел, бесит, бесят, бесил, нервиру, annoy, irritat, fed up, frustrat"),
        l("Обида", 60, "обид, обидн, задел, предал, предательств, несправедлив, hurt, offend, betray, resent, unfair"),
        l("Усталость", 60, "устал, усталост, разбит, выжат, выжал, вымот, измот, без сил, нет сил, выгор, обессил, tired, exhaust, drained, worn out, burn out, burnt out, burned out, fatigue"),
        l("Апатия", 60, "апати, ничего не хочется, ничего не хочу, не хочется, мне все равно, мне пофиг, безразлично, лень, ленюсь, apath, unmotivated, can't be bothered, don't care, lazy"),
        l("Сонливость", 50, "сонлив, хочу спать, хочется спать, клонит в сон, зева, не выспал, sleepy, drowsy, yawn"),
    )

    val slang = listOf(
        // Russian
        l("Радость", 60, "кайф, кайфу, кайфан, кайфов, прикольн, прикол, круто, крутой, крутая, кайфово, имба, топчик, огонь, ору, орнул, угар, угарн, ржу, ржака, рофл, лол, кек, жиза, вайбов, годно, збс, заебись, шикарн, найс, класс"),
        l("Счастье", 70, "на седьмом небе, в восторге, прет, прёт, кайфую, лучший день"),
        l("Спокойствие", 50, "чил, чилю, чилл, чиллю, на чиле, расслабон, дзен, норм все, все норм"),
        l("Интерес", 50, "залип, залипа, гиперфикс, затянуло, зацепило, хайп"),
        l("Воодушевление", 60, "горю, загорел идеей, вдохновил, пушка, бомба"),
        l("Тревога", 60, "тревожка, паничка, накрутил, накручива, загон, загоняюсь, загнался, кринжану, на нервах, очкую, очко жмет, мандраж, трясет"),
        l("Напряжение", 50, "кринж, кринжу, кринжую, кринжов, испанский стыд, зашквар, неловкос, душно, душнила, завал, запара, дедлайн, горит, жесть"),
        l("Раздражение", 60, "бомбит, пригорает, пригорело, подгорает, триггер, токсик, токсичн, задолбал, задолбало, достало, заебал, заебыва, заебала, заебало"),
        l("Злость", 65, "бесит пиздец, взбесил, в ярости, рвет, рвёт, бомбануло"),
        l("Грусть", 55, "грустн, грустняш, тлен, депрессняк, дизмораль, печалька, грущу, sadge, плакаю"),
        l("Пустота", 60, "тлен и безысходность, внутри пусто, ничего не чувствую, депрессуха"),
        l("Апатия", 55, "похуй, пофиг, пофигу, плевать, по барабану, лень, ленюсь, мне норм никак"),
        l("Усталость", 65, "сдох, сдохла, вырубаюсь, вырубает, никакой, никакая, заебался, заебалась, задолбался, выдохся, укатали, умотал, еле живой"),
        l("Сонливость", 50, "вырубает, клюю носом, рубит, срубает"),
        l("Одиночество", 60, "некому написать, никто не пишет, один как"),
        // English
        l("Радость", 60, "lol, lmao, lmfao, haha, hehe, rofl, dope, lit, fire, slaps, vibing, vibe, yay, woohoo, w, based, goated, love it"),
        l("Счастье", 70, "on cloud nine, over the moon, living my best life, blessed"),
        l("Спокойствие", 50, "chill, chilling, chillin, zen, vibin, low key good"),
        l("Тревога", 60, "anxious af, freaking out, freakin out, spiral, spiraling, overthinking, on edge, shook, panicking"),
        l("Напряжение", 50, "cringe, cringy, cringey, awkward af, yikes, swamped, crunch"),
        l("Раздражение", 60, "triggered, salty, pissed off, so done, over it, fed up, ugh"),
        l("Злость", 65, "raging, livid, seething, mad af"),
        l("Грусть", 55, "sadge, bummed, down bad, feeling down, low key sad, depressed, depresso"),
        l("Апатия", 55, "meh, whatever, idc, can't even, don't care"),
        l("Усталость", 65, "dead tired, drained af, burnt out, fried, wiped, knackered, running on empty"),
        l("Сонливость", 50, "sleepy af, so sleepy, passing out"),
    )

    /** Gen Z words (Russian and English). */
    val genZ = listOf(
        l("Радость", 55, "ауф, рофлю, рофлить, рофлан, вайбово, вайбик, кайфарик, сасный, сасно, флекс, флексить, флексю, эщкере, имбово, жиза, база, базовичок, вкусно жить, slay, slayed, bussin, sheesh, im dead, i'm dead, ded, dying, crying laughing, iconic, ate, valid, banger, hype, hyped, w rizz, big w"),
        l("Воодушевление", 60, "краш, крашем, крашиха, main character, era, in my era, locked in, lock in, motivated af"),
        l("Интерес", 45, "хайпов, залипаю, залипла, затянуло, obsessed, hooked, rabbit hole"),
        l("Спокойствие", 50, "чилить, чилим, чилю, вайб спокойный, тихий вайб, soft life, cozy vibe, at peace"),
        l("Тревога", 55, "бэд трип, тревожусь, тревожиться, паникую, sus, doomscroll, doomscrolling, scaryyy, lowkey scared, stressed af"),
        l("Напряжение", 50, "кринжово, кринжатина, кринжанул, неловко вышло, душнит, ick, the ick, awkward, secondhand embarrassment"),
        l("Раздражение", 55, "тильт, тильтую, тильтанул, затильтил, агрюсь, агрит, агрится, хейчу, хейтить, фрустрирую, душнила, ick, it's giving annoying, pressed, tilted, tilt"),
        l("Злость", 65, "агрессирую, взорвало, бомбануло, хейт, hate, i hate, rage quit, ragequit"),
        l("Обида", 55, "газлайт, газлайтит, загостил, загостила, гостинг, игнорит, игнорят, абьюз, ghosted, ghosting, left on read, gaslight"),
        l("Грусть", 55, "депрессивлю, грустим, sadboi, sadgirl, big l, took an l, down bad, in my feels, feels"),
        l("Апатия", 40, "мид, мидово, пон, brain rot, brainrot, mid, whatever lol, it's whatever, rotting, bed rotting, bedrot"),
        l("Усталость", 65, "сдохла, разваливаюсь, я труп, руина, dead inside, im done, i'm done, cooked, so cooked, fried"),
        l("Одиночество", 60, "no friends, nobody texts, никто не позвал, некуда пойти"),
    )

    /** Emoji, read as feelings. */
    val emoji = mapOf(
        "😂" to ("Радость" to 55), "🤣" to ("Радость" to 60), "💀" to ("Радость" to 50), "😄" to ("Радость" to 55), "😁" to ("Радость" to 55),
        "😊" to ("Радость" to 45), "🙂" to ("Спокойствие" to 35), "😌" to ("Спокойствие" to 50), "🥰" to ("Счастье" to 65), "😍" to ("Счастье" to 60),
        "🤩" to ("Воодушевление" to 65), "🔥" to ("Воодушевление" to 50), "🙏" to ("Благодарность" to 50), "🤔" to ("Интерес" to 35),
        "😢" to ("Грусть" to 55), "😭" to ("Грусть" to 60), "🥲" to ("Грусть" to 40), "😔" to ("Грусть" to 50), "💔" to ("Обида" to 60),
        "😰" to ("Тревога" to 60), "😟" to ("Тревога" to 50), "😨" to ("Страх" to 60), "😱" to ("Страх" to 70), "😬" to ("Напряжение" to 50),
        "😡" to ("Злость" to 70), "🤬" to ("Злость" to 80), "😤" to ("Раздражение" to 55), "🙄" to ("Раздражение" to 45), "😒" to ("Раздражение" to 45),
        "😩" to ("Усталость" to 60), "😫" to ("Усталость" to 65), "🥱" to ("Сонливость" to 55), "😴" to ("Сонливость" to 60), "😶" to ("Пустота" to 45),
        "😐" to ("Апатия" to 40),
    )

    /** Everyday chat words, laughter and swearing that carry a feeling. */
    val chat = listOf(
        l("Радость", 50, "ахах, ахаха, ахахах, ахахаха, ахахах, ахаххах, ахахха, ура, мило, нескучно, охуенн, ахуенн, прикольно, классно"),
        l("Напряжение", 50, "пиздец, пиздос, кринж, кринжую, кринжов, завал, неловко"),
        l("Раздражение", 50, "охуел, охуели, ахуел, заебыва, заебала, заебал, бесит"),
        l("Радость", 40, "нравится, нравятся, нравиться, понравил, люблю, забавн, вкусн, мемн, ахуеть, охуеть"),
        l("Раздражение", 40, "хуйня, хуйню, хуйней"),
        l("Напряжение", 45, "в ахуе, ужас, кошмар"),
        l("Напряжение", 35, "сложно, сори, сорри, извини, прости, виноват"),
        l("Спокойствие", 30, "нормально, спокойно"),
        l("Апатия", 45, "похуй, лень, скучн"),
        l("Усталость", 70, "сдох, выгорание, выгоран"),
        l("Тревога", 60, "тревожный, нервный, нервнича, волнуюсь"),
        l("Грусть", 45, "разочарован, жаль, жалко, не в настроении, не в духе"),
    )

    /**
     * Short and chat spellings, rewritten to the full word before matching
     * ("оч" → "очень", "ппц" → "пиздец", "чё" → "что").
     */
    val short = mapOf(
        "оч" to "очень", "очен" to "очень", "оченно" to "очень", "оооч" to "очень", "ochen" to "очень",
        "ппц" to "пиздец", "пздц" to "пиздец", "писец" to "пиздец", "капец" to "капец", "кпц" to "капец",
        "че" to "что", "чо" to "что", "шо" to "что", "чего" to "чего", "ваще" to "вообще", "вобще" to "вообще",
        "щас" to "сейчас", "ща" to "сейчас", "счас" to "сейчас", "седня" to "сегодня", "сёдня" to "сегодня", "сеня" to "сегодня",
        "спс" to "спасибо", "пасиб" to "спасибо", "пасибо" to "спасибо", "сяп" to "спасибо", "сяб" to "спасибо", "thx" to "thanks", "ty" to "thank",
        "норм" to "нормально", "нормас" to "нормально", "нормуль" to "нормально",
        "чутка" to "чуть", "чуток" to "чуть", "слегонца" to "слегка", "немн" to "немного", "немнога" to "немного",
        "тревожн" to "тревожно", "грусн" to "грустно", "грусно" to "грустно", "устала" to "устала", "заебалс" to "заебался",
        "u" to "you", "rly" to "really", "srsly" to "seriously", "tbh" to "honestly", "ngl" to "honestly", "idk" to "dunno",
        "хд" to "ахаха", "xd" to "ахаха", "хдд" to "ахаха", "азаз" to "ахаха", "азазаз" to "ахаха", "пхпх" to "ахаха", "хпхп" to "ахаха", "хахах" to "ахаха", "хаха" to "ахаха",
    )

    /** Bracket smileys: ")))" is a smile, "(((" is sad. */
    val brackets = listOf(Regex("(?<![(:;])\\){2,}|[:;]-?\\)+|\\bс\\)+") to ("Радость" to 40), Regex("\\({2,}|:-?\\(+") to ("Грусть" to 45))

    val all: List<Line> = plain + slang + genZ + chat

    /** Bright feelings that sarcasm can fake. */
    val bright = setOf("Радость", "Счастье", "Энергия", "Воодушевление", "Спокойствие", "Облегчение")

    /** Bad news: a bright word next to these is offered pale, as a question. */
    val badNews = listOf("болит", "болел", "болею", "заболе", "температур", "простыл", "тошнит", "кашля", "кашель", "уволи", "умер", "сломал", "потерял", "проспал", "опоздал", "поругал", "сорвал", "провалил", "отказал", "hurts", "sick", "fired", "died", "broke", "failed")

    val up = setOf(
        "очень", "сильно", "ужасно", "жутко", "совсем", "крайне", "так", "слишком", "дико", "безумно", "невероятно",
        "максимально", "адски", "люто", "чертовски", "нереально", "капец", "пиздец", "прям", "прямо", "супер", "жесть",
        "very", "really", "so", "fr", "deadass", "highkey", "literally", "rly", "реально", "рил", "по факту", "капец", "блять", "бля", "сука", "extremely", "super", "terribly", "too", "hella", "af", "insanely", "mega",
    )
    val down = setOf(
        "немного", "слегка", "чуть", "чуть-чуть", "капельку", "немножко", "едва", "слабо", "малость", "отчасти",
        "slightly", "bit", "little", "somewhat", "kinda", "kind", "sort", "lowkey", "mildly",
    )
    val negations = setOf("не", "нет", "ни", "без", "not", "no", "never", "don't", "didn't", "isn't", "wasn't", "dont", "didnt", "isnt", "wasnt", "nothing", "ничего")
}
