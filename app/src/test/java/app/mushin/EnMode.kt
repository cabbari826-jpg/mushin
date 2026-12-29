package app.mushin

import app.mushin.data.I18n
import java.io.File

/** Screenshots in English when build/lang-en exists (files get an "-en" suffix). */
object EnMode {
    fun load() {
        val m = LinkedHashMap<String, String>()
        File("src/main/assets/en.tsv").forEachLine { l -> val i = l.indexOf('\t'); m[l.substring(0, i).replace("\\n", "\n")] = l.substring(i + 1).replace("\\n", "\n") }
        I18n.load(m)
    }
    fun sfx(): String {
        if (!File("build/lang-en").exists()) { I18n.lang = "ru"; return "" }
        val m = LinkedHashMap<String, String>()
        File("src/main/assets/en.tsv").forEachLine { l -> val i = l.indexOf('\t'); m[l.substring(0, i).replace("\\n", "\n")] = l.substring(i + 1).replace("\\n", "\n") }
        I18n.load(m); I18n.lang = "en"
        return "-en"
    }
}
