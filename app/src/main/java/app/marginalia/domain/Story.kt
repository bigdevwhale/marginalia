package app.marginalia.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Tr(val ru: String = "", val en: String = "") {
    val text: String get() = tr(ru, en)
    val empty: Boolean get() = ru.isEmpty() && en.isEmpty()
}

@Serializable
data class Scene(val at: Float = 0f, val title: Tr = Tr(), val text: Tr = Tr())

@Serializable
data class StageText(
    val id: String,
    val scenes: List<Scene> = emptyList(),
    val gate: Tr = Tr(),
    val honest: Tr = Tr(),
    val bribe: Tr = Tr(),
)

/** What the runaway was sent down for, chosen at the start: the one true line of the case file, read out at the last gate. */
@Serializable
data class Crime(val id: String, val line: Tr = Tr(), val verdict: Tr = Tr(), val coda: Tr = Tr())

@Serializable
private data class StoryFile(val stages: List<StageText> = emptyList())

/** One page of the book: a scene on the road, the arrival at a guardian, or the way past him. */
data class Page(val stage: Int, val kind: Kind, val n: Int, val title: String, val text: String) {
    enum class Kind { SCENE, GATE, PASS }
    val key: String get() = "${Path.STAGES[stage].id}:$kind:$n"
}

/** All the words of the journey, from the JSON files in assets/story. */
class Story(val stages: Map<String, StageText>, val sins: List<Tr>, val crimes: List<Crime> = emptyList()) {
    fun of(id: String): StageText = stages[id] ?: StageText(id)

    /** The runaway's own crime; "" (or an unknown id) is the one the book was written around, singing off-key. */
    fun crime(id: String = Hero.crime): Crime? = crimes.firstOrNull { it.id == id } ?: crimes.firstOrNull()

    /** A guardian's line from the runaway's mixed-up case file; never the true one, kept for the last gate. */
    fun sin(stageId: String, start: Long): String {
        if (sins.isEmpty()) return tr("{потерял|потеряла} папку с делом", "lost {his|her} case file")
        val own = crime()?.line?.en
        val pool = sins.indices.filter { !sins[it].en.contains("off-key") && sins[it].en != own }
        val i = pool[Math.floorMod((stageId.hashCode() * 31 + start.toInt()), pool.size)]
        return sins[i].text
    }

    internal fun gateText(text: String, stageId: String, start: Long): String {
        var out = text.replace("{sin}", sin(stageId, start))
        if ("{crime}" in out) {
            val c = crime()
            out = out.replace("{crime}", c?.line?.text?.replaceFirstChar { it.uppercase() } ?: "")
                .replace("{verdict}", c?.verdict?.text ?: "").replace("{coda}", c?.coda?.text ?: "")
        }
        return out
    }

    /** The pages opened so far, in order. */
    fun pages(p: Progress, start: Long): List<Page> {
        val out = mutableListOf<Page>()
        for ((i, s) in Path.STAGES.withIndex()) {
            if (i > p.stage) break
            val t = of(s.id)
            val share = if (i < p.stage) 1f else p.pos / s.length.toFloat()
            t.scenes.forEachIndexed { n, sc ->
                if (sc.at <= share + 1e-4f) out += Page(i, Page.Kind.SCENE, n, sc.title.text, sc.text.text)
            }
            val arrived = i < p.stage || p.arrived.containsKey(i) || (i == p.stage && p.pos >= s.length)
            if (arrived && !t.gate.empty) {
                out += Page(i, Page.Kind.GATE, 0, s.guardian.ifEmpty { s.name }, gateText(t.gate.text, s.id, start))
            }
            val pass = p.passed[i]
            if (pass != null) {
                val words = if (pass.bribed && !t.bribe.empty) t.bribe else t.honest
                if (!words.empty) out += Page(i, Page.Kind.PASS, 0, tr("Дальше", "Onwards"), words.text)
            }
        }
        return out
    }

    companion object {
        private val JSON = Json { ignoreUnknownKeys = true }

        fun parse(files: List<String>, sins: String?, crimes: String? = null): Story {
            val stages = files.flatMap { runCatching { JSON.decodeFromString(StoryFile.serializer(), it).stages }.getOrDefault(emptyList()) }
            val s = sins?.let { runCatching { JSON.decodeFromString<List<Tr>>(it) }.getOrNull() } ?: emptyList()
            val c = crimes?.let { runCatching { JSON.decodeFromString<List<Crime>>(it) }.getOrNull() } ?: emptyList()
            return Story(stages.associateBy { it.id }, s, c)
        }

        val EMPTY = Story(emptyMap(), emptyList())
    }
}
