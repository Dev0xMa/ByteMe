package app.byteme.tracert

data class TracerouteResult(
    val hop: Int,
    val address: String,
    val responseTimes: List<String>
) {
    companion object {
        const val NO_REPLY = "*"
    }
}
