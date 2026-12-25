package com.alea.trng.core

enum class AlphabetLang(val labelUk: String) {
    UK("Українська"),
    EN("English")
}

enum class LetterFilter(val labelUk: String) {
    ALL("Усі"),
    VOWELS("Голосні"),
    CONSONANTS("Приголосні"),
    NO_RARE("Без рідкісних")
}

class AlphabetEngine(private val trng: TrngEngine) {

    fun pool(lang: AlphabetLang, filter: LetterFilter): List<Char> {
        val all = when (lang) {
            AlphabetLang.UK -> UK_LETTERS
            AlphabetLang.EN -> EN_LETTERS
        }
        val vowels = when (lang) {
            AlphabetLang.UK -> UK_VOWELS
            AlphabetLang.EN -> EN_VOWELS
        }
        val rare = when (lang) {
            AlphabetLang.UK -> UK_RARE
            AlphabetLang.EN -> EN_RARE
        }
        return when (filter) {
            LetterFilter.ALL -> all
            LetterFilter.VOWELS -> all.filter { it in vowels }
            LetterFilter.CONSONANTS -> all.filter { it !in vowels }
            LetterFilter.NO_RARE -> all.filter { it !in rare }
        }
    }

    fun pickLetter(available: List<Char>): Char {
        require(available.isNotEmpty()) { "available letters must not be empty" }
        return available[trng.nextInt(available.size)]
    }

    companion object {
        val UK_LETTERS: List<Char> = listOf(
            'А', 'Б', 'В', 'Г', 'Ґ', 'Д', 'Е', 'Є', 'Ж', 'З', 'И',
            'І', 'Ї', 'Й', 'К', 'Л', 'М', 'Н', 'О', 'П', 'Р', 'С',
            'Т', 'У', 'Ф', 'Х', 'Ц', 'Ч', 'Ш', 'Щ', 'Ь', 'Ю', 'Я'
        )
        private val UK_VOWELS: Set<Char> = setOf('А', 'Е', 'Є', 'И', 'І', 'Ї', 'О', 'У', 'Ю', 'Я')
        private val UK_RARE: Set<Char> = setOf('Ґ', 'Є', 'Ї', 'Й', 'Ф', 'Щ', 'Ь')

        val EN_LETTERS: List<Char> = ('A'..'Z').toList()
        private val EN_VOWELS: Set<Char> = setOf('A', 'E', 'I', 'O', 'U')
        private val EN_RARE: Set<Char> = setOf('J', 'Q', 'W', 'X', 'Z')
    }
}
