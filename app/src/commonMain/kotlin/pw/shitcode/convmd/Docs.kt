package pw.shitcode.convmd

private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
private fun inl(s: String) = esc(s)
    .replace(Regex("`([^`]+)`"), "<code>$1</code>")
    .replace(Regex("\\*\\*([^*]+)\\*\\*"), "<b>$1</b>")
    .replace(Regex("\\*([^*]+)\\*"), "<i>$1</i>")
    .replace(Regex("\\[([^\\]]+)\\]\\(([^)\\s]+)\\)"), "<a href=\"$2\">$1</a>")

private fun md2body(m: String): String {
    val o = mutableListOf<String>(); val pa = mutableListOf<String>(); var ul = false; var cd = false
    fun fp() { if (pa.isNotEmpty()) { o += "<p>" + inl(pa.joinToString(" ")) + "</p>"; pa.clear() } }
    fun fl() { if (ul) { o += "</ul>"; ul = false } }
    for (l in m.replace("\r", "").split('\n')) {
        val h = Regex("^(#{1,6})\\s+(.*)").find(l); val li = Regex("^\\s*[-*]\\s+(.*)").find(l)
        when {
            l.startsWith("```") -> { fp(); fl(); o += if (cd) "</code></pre>" else "<pre><code>"; cd = !cd }
            cd -> o += esc(l)
            h != null -> { fp(); fl(); val n = h.groupValues[1].length; o += "<h$n>" + inl(h.groupValues[2]) + "</h$n>" }
            li != null -> { fp(); if (!ul) { o += "<ul>"; ul = true }; o += "<li>" + inl(li.groupValues[1]) + "</li>" }
            l.isBlank() -> { fp(); fl() }
            else -> { fl(); pa += l.trim() }
        }
    }
    fp(); fl(); return o.joinToString("\n")
}

private fun page(b: String, n: String) =
    "<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>${esc(n)}</title></head>\n<body>\n$b\n</body></html>\n"
private fun tidy(x: String) = x.replace(Regex("\n{3,}"), "\n\n").trim() + "\n"

fun convertDoc(name: String, target: String, s: String): String? {
    val base = name.substringBeforeLast('.')
    val ext = name.substringAfterLast('.', "").lowercase().let { if (it == "htm") "html" else it }
    return when ("$ext>${target.lowercase()}") {
        "md>html" -> page(md2body(s), base)
        "md>txt" -> tidy(
            s.replace(Regex("(?m)^```.*$"), "").replace(Regex("(?m)^#{1,6}\\s+"), "")
                .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1").replace(Regex("\\*([^*]+)\\*"), "$1")
                .replace(Regex("`([^`]+)`"), "$1").replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")
        )
        "html>txt" -> tidy(
            s.replace(Regex("(?is)<(script|style|head)[^>]*>.*?</\\1>"), "")
                .replace(Regex("(?i)</(p|div|h[1-6]|li|pre)>|<br\\s*/?>"), "\n\n")
                .replace(Regex("<[^>]+>"), "").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
                .replace(Regex("[ \\t]+"), " ").replace(Regex(" ?\\n ?"), "\n")
        )
        "txt>html" -> page(
            s.replace("\r", "").split(Regex("\n{2,}")).filter { it.isNotBlank() }
                .joinToString("\n") { "<p>" + esc(it.trim()).replace("\n", "<br>") + "</p>" }, base
        )
        "txt>md" -> s
        else -> null
    }
}
