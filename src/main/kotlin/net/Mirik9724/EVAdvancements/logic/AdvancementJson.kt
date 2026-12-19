package net.Mirik9724.EVAdvancements.logic

/**
 * Сборка JSON настоящих ванильных достижений.
 * Названия и описания — translate-компоненты, поэтому перевод приходит с клиента
 * (языковые файлы ресурспака), а не зашивается в код плагина.
 *
 * Раскладка меню «Достижения» считается на сервере, и клиент рисует только то,
 * что сервер прислал. Ванильные правила видимости:
 *  - вкладка появляется, если в её дереве есть хоть одна закрытая ачивка;
 *  - закрытый узел показывает всех своих предков;
 *  - от закрытого узла показываются максимум два уровня вниз.
 * Поэтому корень вкладки закрывается критерием minecraft:tick — тогда видно
 * всю ветку: корень -> группы -> ачивки.
 */
object AdvancementJson {

    const val NAMESPACE = "ev-advancements"

    /** Имя критерия, который отмечает плагин. */
    const val CRITERION = "trigger"

    /** Критерий, который сам не срабатывает: ачивку выдаёт плагин. */
    const val IMPOSSIBLE = "minecraft:impossible"

    /**
     * Критерий корня вкладки. Сервер закрывает его сам, поэтому корень всегда
     * разблокирован, а меню показывает всю ветку целиком.
     */
    const val TICK = "minecraft:tick"

    /** Ключ перевода: advancements.<namespace>.<path>.<title|description>. */
    fun key(id: String, part: String): String = "advancements.$NAMESPACE.achievements.$id.$part"

    /** Обычная ачивка: критерий закрывает плагин, уведомления — ванильные. */
    fun build(
        id: String,
        parent: String?,
        icon: String,
        frame: String,
        hidden: Boolean,
        toast: Boolean,
        announce: Boolean
    ): String = buildNode(
        parent = parent,
        criterion = IMPOSSIBLE,
        title = key(id, "title"),
        description = key(id, "description"),
        icon = icon,
        frame = frame,
        hidden = hidden,
        toast = toast,
        announce = announce,
        background = null
    )

    /**
     * Корень вкладки: без parent — отдельная вкладка, критерий minecraft:tick.
     * Уведомления выключены: корень не должен ни пилить чат, ни показывать тост.
     */
    fun buildRoot(
        id: String,
        parent: String?,
        icon: String,
        frame: String,
        background: String?
    ): String = buildNode(
        parent = parent,
        criterion = TICK,
        title = key(id, "title"),
        description = key(id, "description"),
        icon = icon,
        frame = frame,
        hidden = false,
        toast = false,
        announce = false,
        background = background
    )

    /**
     * Группа — видимый узел-разделитель между корнем и ачивками.
     * Свой display и своя иконка: группы не прозрачны, поэтому ачивки
     * раскладываются по веткам, а не одной простынёй в корне.
     */
    fun buildGroup(
        id: String,
        parent: String,
        icon: String,
        frame: String
    ): String = buildNode(
        parent = parent,
        criterion = IMPOSSIBLE,
        title = key(id, "title"),
        description = key(id, "description"),
        icon = icon,
        frame = frame,
        hidden = false,
        toast = false,
        announce = false,
        background = null
    )

    private fun buildNode(
        parent: String?,
        criterion: String,
        title: String,
        description: String,
        icon: String,
        frame: String,
        hidden: Boolean,
        toast: Boolean,
        announce: Boolean,
        background: String?
    ): String {
        val sb = StringBuilder()
        sb.append("{")
        if (parent != null) sb.append("\"parent\":").append(quote(parent)).append(",")
        sb.append("\"criteria\":{\"").append(CRITERION).append("\":{\"trigger\":").append(quote(criterion)).append("}},")
        sb.append("\"display\":{")
        sb.append("\"icon\":{\"item\":").append(quote(icon)).append("},")
        sb.append("\"title\":{\"translate\":").append(quote(title)).append("},")
        sb.append("\"description\":{\"translate\":").append(quote(description)).append("},")
        sb.append("\"frame\":").append(quote(frame)).append(",")
        if (background != null) sb.append("\"background\":").append(quote(background)).append(",")
        sb.append("\"announce_to_chat\":").append(announce).append(",")
        sb.append("\"show_toast\":").append(toast).append(",")
        sb.append("\"hidden\":").append(hidden)
        sb.append("}}")
        return sb.toString()
    }

    fun quote(value: String): String {
        val sb = StringBuilder("\"")
        for (c in value) {
            when {
                c == '"' -> sb.append("\\\"")
                c == '\\' -> sb.append("\\\\")
                c == '\n' -> sb.append("\\n")
                c == '\r' -> sb.append("\\r")
                c == '\t' -> sb.append("\\t")
                c.code < 0x20 -> sb.append(String.format("\\u%04x", c.code))
                else -> sb.append(c)
            }
        }
        return sb.append("\"").toString()
    }
}