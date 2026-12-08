package pt.sinergias.vozauto

import pt.sinergias.vozauto.Step.*

/**
 * Macros "à medida" para apps concretas.
 * Para criar uma nova: copia uma função, ajusta os passos e liga-a em CommandParser.specific().
 * Para descobrir os textos exatos dos botões, diz "mostra o ecrã" com a app aberta
 * (o ficheiro fica em Android/data/pt.sinergias.vozauto/files/).
 */
object Macros {

    const val WHATSAPP = "com.whatsapp"
    const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    /** Botão dos 3 pontinhos (menu). "overflow" apanha o id interno se a descrição mudar. */
    private val MORE_OPTIONS = listOf("Mais opções", "More options", "Outras opções", "overflow")

    private val LINKED_DEVICES = listOf(
        "Dispositivos ligados", "Dispositivos associados", "Dispositivos conectados",
        "Aparelhos conectados", "Linked devices",
    )

    private val LINK_A_DEVICE = listOf(
        "Ligar um dispositivo", "Associar um dispositivo", "Conectar um dispositivo",
        "Conectar um aparelho", "Ligar dispositivo", "Associar dispositivo", "Link a device",
    )

    /** "vai abrir whatsapp e adicionar novo dispositivo" */
    fun whatsappLinkDevice() = Command(
        "WhatsApp → ligar novo dispositivo",
        listOf(
            Say("A abrir o WhatsApp"),
            LaunchApp(listOf(WHATSAPP, WHATSAPP_BUSINESS)),
            Wait(800),
            Click(MORE_OPTIONS),
            Click(LINKED_DEVICES),
            Click(LINK_A_DEVICE, timeoutMs = 8000),
            Say("Se pedir, confirma com a impressão digital. Depois aponta a câmara para o código QR."),
        )
    )

    /** "abre a câmara do whatsapp" */
    fun whatsappCamera() = Command(
        "WhatsApp → câmara",
        listOf(
            LaunchApp(listOf(WHATSAPP, WHATSAPP_BUSINESS)),
            Wait(800),
            Click(listOf("Câmara", "Câmera", "Camera")),
        )
    )

    const val HELP =
        "Exemplos de comandos:\n" +
            "• «abre o WhatsApp e adiciona novo dispositivo»\n" +
            "• «abre a câmara do WhatsApp»\n" +
            "• «abre o Spotify» (qualquer app pelo nome)\n" +
            "• «toca em Definições» / «carrega em Enviar»\n" +
            "• «escreve olá a todos»\n" +
            "• «pesquisa farmácias em Lisboa»\n" +
            "• «volta» · «ecrã inicial» · «notificações» · «recentes»\n" +
            "• «desce» · «sobe»\n" +
            "• «tira uma foto»\n" +
            "• «mostra o ecrã» (guarda os nomes dos botões, para criares macros)\n" +
            "• Encadear: «abre o WhatsApp e depois toca em Conversas»"
}
