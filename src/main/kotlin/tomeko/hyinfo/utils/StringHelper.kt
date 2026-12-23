package tomeko.hyinfo.utils

val FORMATTING = Regex("§[0-9A-FK-OR]", RegexOption.IGNORE_CASE)

fun String.removeFormatting(): String = replace(FORMATTING, "")
