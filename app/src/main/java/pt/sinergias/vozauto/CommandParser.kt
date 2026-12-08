package pt.sinergias.vozauto

import android.accessibilityservice.AccessibilityService
import android.app.SearchManager
import android.content.Intent
import android.provider.MediaStore
import pt.sinergias.vozauto.Step.*

/**
 * Transforma a frase reconhecida num Command.
 * Ordem: macros específicas → comandos encadeados ("e depois") → comandos genéricos.
 */
object CommandParser {

    // Palavras de cortesia/arranque que são ignoradas no início da frase
    private val FILLERS = listOf(
        "ola claudio", "ola claude", "claudio", "claude", "ok", "olha", "ei",
        "se faz favor", "por favor", "podes", "pode", "consegues", "quero que", "quero",
        "preciso de", "vai", "vais", "va", "vamos", "agora", "entao", "e",
    )

    private val SEP = Regex("\\s+(?:e depois|depois|a seguir|e)\\s+")

    fun parse(raw: String): Command? {
        val t = clean(raw.norm())
        if (t.isEmpty()) return null

        specific(t)?.let { return it }

        val parts = t.split(SEP).map { clean(it) }.filter { it.isNotEmpty() }
        if (parts.size > 1) {
            val cmds = parts.map { single(it, raw) }
            if (cmds.all { it != null }) return cmds.filterNotNull().reduce { a, b -> a + b }
        }
        return single(t, raw)
    }

    // ---------- macros específicas (palavras-chave em qualquer ordem) ----------
    private fun specific(t: String): Command? {
        val whats = t.hasAny("whatsapp", "whats app", "watsapp", "zap")
        if (whats && t.hasAny("dispositivo", "aparelho")) return Macros.whatsappLinkDevice()
        if (whats && t.hasAny("camara", "camera")) return Macros.whatsappCamera()
        return null
    }

    // ---------- comandos genéricos ----------
    private val R_HELP = Regex("^(ajuda|comandos|que comandos.*|o que sabes fazer.*)$")
    private val R_BACK = Regex("^((volta|voltar|retrocede|retroceder|recua|recuar)( atras)?|para tras)$")
    private val R_HOME = Regex("^((vai |volta )?(para |ao |a )?(o )?(ecra inicial|inicio|pagina inicial|casa|home))$")
    private val R_DOWN = Regex("^(desce|descer|desliza para baixo|scroll para baixo|rola para baixo|mais abaixo)$")
    private val R_UP = Regex("^(sobe|subir|desliza para cima|scroll para cima|rola para cima|mais acima)$")
    private val R_CAMERA = Regex("^((abre|abrir|abra|liga)( a)? (camara|camera)|tira( uma)? (foto|fotografia))$")
    private val R_CLICK = Regex(
        "^(toca|tocar|toque|carrega|carregar|carregue|clica|clicar|clique|pressiona|pressionar|" +
            "seleciona|selecionar|escolhe|escolher)( (em|no|na|nos|nas|o|a|sobre))? (.+)$"
    )
    private val R_TYPE = Regex("^(escreve|escrever|escreva|digita|digitar|digite) (.+)$")
    private val R_SEARCH = Regex("^(pesquisa|pesquisar|pesquise|procura|procurar|procure)( por| sobre)? (.+)$")
    private val R_OPEN = Regex(
        "^(abre|abrir|abra|abri|inicia|iniciar|lanca|lancar|executa|executar|liga|ligar)" +
            "( a aplicacao| a app| aplicacao| app| o| a)? (.+)$"
    )

    private fun single(t: String, raw: String): Command? {
        if (R_HELP.matches(t)) return Command("Ajuda", listOf(Say(Macros.HELP)))

        if (t.hasAny("ecra", "ecran", "tela") && t.hasAny("mostra", "analisa", "le ", "guarda", "depura", "descreve"))
            return Command("Guardar estrutura do ecrã", listOf(DumpScreen))

        if (R_BACK.matches(t)) return global("Voltar", AccessibilityService.GLOBAL_ACTION_BACK)
        if (R_HOME.matches(t)) return global("Ecrã inicial", AccessibilityService.GLOBAL_ACTION_HOME)
        if (t.contains("notificac")) return global("Notificações", AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        if (t.contains("definicoes rapidas")) return global("Definições rápidas", AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        if (t.hasAny("recentes", "multitarefa")) return global("Apps recentes", AccessibilityService.GLOBAL_ACTION_RECENTS)

        if (R_DOWN.matches(t)) return Command("Descer", listOf(Scroll(true)))
        if (R_UP.matches(t)) return Command("Subir", listOf(Scroll(false)))

        if (R_CAMERA.matches(t))
            return Command("Câmara", listOf(StartIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))))

        R_CLICK.find(t)?.let {
            val label = it.groupValues[4]
            return Command("Tocar em «$label»", listOf(Click(listOf(label), scroll = true)))
        }

        R_TYPE.find(t)?.let {
            val text = rawTail(raw, "escreve|escrever|escreva|digita|digitar|digite") ?: it.groupValues[2]
            return Command("Escrever «$text»", listOf(TypeText(text)))
        }

        R_SEARCH.find(t)?.let {
            val q = rawTail(raw, "pesquisa|pesquisar|pesquise|procura|procurar|procure")
                ?.replace(Regex("(?i)^(por|sobre)\\s+"), "") ?: it.groupValues[3]
            val intent = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q)
            return Command("Pesquisar «$q»", listOf(StartIntent(intent)))
        }

        R_OPEN.find(t)?.let {
            val name = it.groupValues[3]
            return Command("Abrir «$name»", listOf(LaunchByName(name)))
        }

        return null
    }

    // ---------- utilitários ----------
    private fun global(desc: String, action: Int) = Command(desc, listOf(Global(action)))

    private fun String.hasAny(vararg words: String) = words.any { this.contains(it) }

    private fun clean(s: String): String {
        var r = s.trim()
        var changed = true
        while (changed && r.isNotEmpty()) {
            changed = false
            for (f in FILLERS) {
                if (r == f) { r = ""; changed = true; break }
                if (r.startsWith("$f ")) { r = r.removePrefix("$f ").trim(); changed = true; break }
            }
        }
        return r.replace("por favor", "").replace(Regex("\\s+"), " ").trim()
    }

    /** Devolve o texto original (com acentos e maiúsculas) que vem depois da palavra-chave. */
    private fun rawTail(raw: String, keywords: String): String? =
        Regex("(?i)\\b($keywords)\\s+(.+)$").findAll(raw).lastOrNull()
            ?.groupValues?.get(2)?.trim()?.trimEnd('.', '!', '?')
            ?.takeIf { it.isNotEmpty() }
}
