fun main() {
    val words = listOf("code", "review", "code")
    val counts = words.groupingBy { it }.eachCount()
    println(counts)
}
