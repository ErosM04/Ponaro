package ErosM04.ponaro.util

/**
 * Compares names case-insensitively, treating digit runs as whole numbers:
 * "Gallina_3" < "Gallina_12" and "Abc4" < "Abc12".
 */
fun naturalCompare(a: String, b: String): Int {
    val left = a.trim()
    val right = b.trim()
    var i = 0
    var j = 0
    while (i < left.length && j < right.length) {
        val leftChar = left[i]
        val rightChar = right[j]
        if (leftChar.isDigit() && rightChar.isDigit()) {
            val startLeft = i
            val startRight = j
            while (i < left.length && left[i].isDigit()) i++
            while (j < right.length && right[j].isDigit()) j++
            val numberLeft = left.substring(startLeft, i).trimStart('0')
            val numberRight = right.substring(startRight, j).trimStart('0')
            val byLength = numberLeft.length.compareTo(numberRight.length)
            if (byLength != 0) return byLength
            val byValue = numberLeft.compareTo(numberRight)
            if (byValue != 0) return byValue
            val byZeros = (i - startLeft).compareTo(j - startRight)
            if (byZeros != 0) return byZeros
        } else {
            val leftLower = leftChar.lowercaseChar()
            val rightLower = rightChar.lowercaseChar()
            if (leftLower != rightLower) return leftLower.compareTo(rightLower)
            i++
            j++
        }
    }
    return (left.length - i).compareTo(right.length - j)
}

/** Comparator ordering values by the natural comparison of their [key]. */
fun <T> naturalNameComparator(key: (T) -> String): Comparator<T> =
    Comparator { a, b -> naturalCompare(key(a), key(b)) }
