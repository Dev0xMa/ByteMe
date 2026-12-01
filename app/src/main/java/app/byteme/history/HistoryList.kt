package app.byteme.history

data class HistoryList(
    val recent: List<String> = emptyList(),
    val favorites: Set<String> = emptySet(),
) {

    val ordered: List<String>
        get() = favorites.toList() + recent.filter { it !in favorites }

    fun add(value: String): HistoryList {
        val v = value.trim()
        if (v.isEmpty()) return this
        val list = listOf(v) + recent.filterNot { it.equals(v, ignoreCase = true) }
        return copy(recent = list.take(MAX_RECENT))
    }

    fun toggleFavorite(value: String): HistoryList =
        if (value in favorites) copy(favorites = favorites - value)
        else copy(favorites = favorites + value)

    fun remove(value: String): HistoryList =
        copy(recent = recent - value, favorites = favorites - value)

    fun clearRecent(): HistoryList = copy(recent = emptyList())

    companion object {
        const val MAX_RECENT = 15
    }
}
