package app.byteme.whois

import org.json.JSONArray
import org.json.JSONObject

enum class WhoisField {
    DOMAIN, REGISTRAR, NETWORK, RANGE, ORGANIZATION, COUNTRY, HANDLE,
    CREATED, UPDATED, EXPIRES, STATUS, NAME_SERVERS
}

data class WhoisResult(
    val source: String,
    val fields: List<Pair<WhoisField, String>>,
    val raw: String,
)

object WhoisParser {

    fun parseRdap(json: JSONObject, source: String): WhoisResult {
        val fields = mutableListOf<Pair<WhoisField, String>>()
        val isIp = json.optString("objectClassName") == "ip network"

        if (isIp) {
            json.optStringOrNull("name")?.let { fields += WhoisField.NETWORK to it }
            val start = json.optStringOrNull("startAddress")
            val end = json.optStringOrNull("endAddress")
            if (start != null && end != null) fields += WhoisField.RANGE to "$start – $end"
            entityName(json, "registrant")?.let { fields += WhoisField.ORGANIZATION to it }
            json.optStringOrNull("country")?.let { fields += WhoisField.COUNTRY to it }
            json.optStringOrNull("handle")?.let { fields += WhoisField.HANDLE to it }
        } else {
            json.optStringOrNull("ldhName")?.let { fields += WhoisField.DOMAIN to it.lowercase() }
            entityName(json, "registrar")?.let { fields += WhoisField.REGISTRAR to it }
        }

        val events = json.optJSONArray("events") ?: JSONArray()
        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            val date = shortDate(event.optString("eventDate"))
            when (event.optString("eventAction")) {
                "registration" -> fields += WhoisField.CREATED to date
                "last changed" -> fields += WhoisField.UPDATED to date
                "expiration" -> fields += WhoisField.EXPIRES to date
            }
        }

        json.optJSONArray("status")?.let { status ->
            val list = (0 until status.length()).map { status.optString(it) }.filter { it.isNotBlank() }
            if (list.isNotEmpty()) fields += WhoisField.STATUS to list.joinToString("\n")
        }
        json.optJSONArray("nameservers")?.let { ns ->
            val list = (0 until ns.length())
                .mapNotNull { ns.optJSONObject(it)?.optStringOrNull("ldhName")?.lowercase() }
            if (list.isNotEmpty()) fields += WhoisField.NAME_SERVERS to list.joinToString("\n")
        }
        return WhoisResult(source, fields.sortedBy { it.first.ordinal }, json.toString(2))
    }

    private fun entityName(json: JSONObject, role: String): String? {
        val entities = json.optJSONArray("entities") ?: return null
        for (i in 0 until entities.length()) {
            val entity = entities.optJSONObject(i) ?: continue
            val roles = entity.optJSONArray("roles")
            val hasRole = roles != null && (0 until roles.length()).any { roles.optString(it) == role }
            if (hasRole) vcardName(entity)?.let { return it }
            entityName(entity, role)?.let { return it }
        }
        return null
    }

    private fun vcardName(entity: JSONObject): String? {
        val vcard = entity.optJSONArray("vcardArray")?.optJSONArray(1) ?: return null
        for (i in 0 until vcard.length()) {
            val prop = vcard.optJSONArray(i) ?: continue
            if (prop.optString(0) == "fn") return prop.optString(3).takeIf { it.isNotBlank() }
        }
        return null
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }

    private val TEXT_KEYS = listOf(
        WhoisField.DOMAIN to listOf("domain name", "domain"),
        WhoisField.REGISTRAR to listOf("registrar", "sponsoring registrar", "registrar name"),
        WhoisField.CREATED to listOf("creation date", "created", "created on", "registered on", "regdate"),
        WhoisField.UPDATED to listOf("updated date", "last updated", "last-modified", "updated", "changed"),
        WhoisField.EXPIRES to listOf("registry expiry date", "registrar registration expiration date",
            "expiration date", "expires on", "expires", "paid-till"),
        WhoisField.STATUS to listOf("domain status", "status"),
        WhoisField.NAME_SERVERS to listOf("name server", "nserver", "nameserver"),
        WhoisField.NETWORK to listOf("netname", "net-name"),
        WhoisField.RANGE to listOf("netrange", "inetnum", "inet6num", "cidr"),
        WhoisField.ORGANIZATION to listOf("orgname", "org-name", "organization", "descr"),
        WhoisField.COUNTRY to listOf("country"),
    )

    private val MULTI = setOf(WhoisField.NAME_SERVERS, WhoisField.STATUS)

    fun parseText(raw: String, source: String): WhoisResult {
        val values = linkedMapOf<WhoisField, MutableList<String>>()
        fun add(field: WhoisField, value: String) {
            val list = values.getOrPut(field) { mutableListOf() }
            if (field in MULTI) { if (value !in list) list += value } else if (list.isEmpty()) list += value
        }
        var section = ""
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("%") && !it.startsWith("#") && !it.startsWith(">>>") }
            .forEach { rawLine ->
                val isHeader = rawLine.startsWith("**")
                val line = rawLine.removePrefix("**").trim()
                val colon = line.indexOf(':')
                if (isHeader && (colon < 0 || line.substring(colon + 1).isBlank())) {
                    section = line.substringBefore(':').trim().lowercase()
                    return@forEach
                }
                if (section == "domain servers") {
                    add(WhoisField.NAME_SERVERS, line.substringBefore(' ').lowercase())
                    return@forEach
                }
                if (colon <= 0) {
                    when (section) {
                        "registrant" -> add(WhoisField.ORGANIZATION, line)
                        "domain servers" -> add(WhoisField.NAME_SERVERS, line.substringBefore(' ').lowercase())
                    }
                    return@forEach
                }
                val key = line.substring(0, colon).trim().trimEnd('.').trim().lowercase()
                val value = line.substring(colon + 1).trim()
                if (value.isEmpty() || value == "-") return@forEach
                if (section == "registrar" && key == "organization name") {
                    add(WhoisField.REGISTRAR, value)
                    return@forEach
                }
                val field = TEXT_KEYS.firstOrNull { (_, keys) -> key in keys }?.first ?: return@forEach
                if (section == "registrar" && field == WhoisField.ORGANIZATION) return@forEach
                val list = values.getOrPut(field) { mutableListOf() }
                val clean = when (field) {
                    WhoisField.CREATED, WhoisField.UPDATED, WhoisField.EXPIRES -> shortDate(value)
                    WhoisField.NAME_SERVERS -> value.substringBefore(' ').lowercase()
                    WhoisField.STATUS -> value.substringBefore(' ')
                    else -> value
                }
                if (field in MULTI) { if (clean !in list) list += clean } else if (list.isEmpty()) list += clean
            }
        val fields = values.entries
            .sortedBy { it.key.ordinal }
            .map { (field, list) -> field to list.joinToString("\n") }
        return WhoisResult(source, fields, raw.trim())
    }

    fun referral(raw: String): String? = raw.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.startsWith("refer:", true) || it.startsWith("whois:", true) }
        ?.substringAfter(':')?.trim()?.takeIf { it.isNotEmpty() }

    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    fun shortDate(value: String): String {
        val text = value.trim().removeSuffix(".")
        Regex("""^(\d{4}-\d{2}-\d{2})""").find(text)?.let { return it.groupValues[1] }
        Regex("""^(\d{4})-([A-Za-z]{3})-(\d{1,2})""").find(text)?.let { m ->
            val month = MONTHS.indexOf(m.groupValues[2].lowercase()) + 1
            if (month > 0) return "%s-%02d-%02d".format(m.groupValues[1], month, m.groupValues[3].toInt())
        }
        return text
    }
}
