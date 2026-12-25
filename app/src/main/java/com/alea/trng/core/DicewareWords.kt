package com.alea.trng.core

/**
 * Built-in offline Diceware wordlists (512 unique words each = 9 bits per word).
 * Words are short, common, easy to read aloud and type without typos.
 */
object DicewareWords {

    val UK_512: List<String> = listOf(
        // 1–64: природа і небо
        "дуб", "бук", "клен", "липа", "верба", "сосна", "ялина", "тополя",
        "береза", "вільха", "явір", "калина", "горох", "мак", "льон", "жито",
        "пшениця", "овес", "трава", "мох", "листя", "корінь", "гілка", "квітка",
        "кущ", "ліс", "гай", "степ", "луг", "поле", "гора", "скеля",
        "пагорб", "яр", "печера", "ріка", "озеро", "став", "море", "затока",
        "острів", "берег", "хвиля", "піна", "джерело", "потік", "роса", "туман",
        "хмара", "небо", "зоря", "місяць", "сонце", "вітер", "бриз", "буря",
        "грім", "дощ", "злива", "сніг", "іній", "крига", "лід", "веселка",
        // 65–128: тварини і птахи
        "вовк", "лис", "ведмідь", "олень", "лось", "зубр", "кабан", "заєць",
        "білка", "їжак", "бобер", "видра", "барсук", "кріт", "миша", "кіт",
        "пес", "кінь", "лоша", "бик", "корова", "коза", "вівця", "осел",
        "лев", "тигр", "рись", "барс", "ягуар", "зебра", "жираф", "слон",
        "орел", "сокіл", "яструб", "сова", "пугач", "крук", "лелека", "журавель",
        "лебідь", "гусак", "качка", "чайка", "голуб", "синиця", "горобець", "шпак",
        "короп", "щука", "окунь", "сом", "карась", "форель", "акула", "кит",
        "краб", "бджола", "джміль", "метелик", "мураха", "цвіркун", "жаба", "черепаха",
        // 129–192: дім і побут
        "дім", "хата", "дача", "вежа", "замок", "брама", "двері", "вікно",
        "стіна", "дах", "горище", "підвал", "сходи", "ганок", "кімната", "кухня",
        "зал", "спальня", "балкон", "стіл", "стілець", "диван", "ліжко", "шафа",
        "полиця", "скриня", "лампа", "ліхтар", "свічка", "дзеркало", "годинник", "килим",
        "штора", "ковдра", "подушка", "книга", "зошит", "аркуш", "ручка", "олівець",
        "фарба", "пензель", "ножиці", "нитка", "голка", "ключ", "клямка", "дзвінок",
        "чашка", "горня", "тарілка", "миска", "ложка", "виделка", "ніж", "чайник",
        "каструля", "сковорода", "банка", "пляшка", "глечик", "відро", "кошик", "мішок",
        // 193–256: їжа і напої
        "хліб", "булка", "пиріг", "корж", "млинець", "вареник", "борщ", "суп",
        "каша", "сир", "масло", "молоко", "вершки", "йогурт", "мед", "цукор",
        "сіль", "перець", "м'ята", "чебрець", "кріп", "часник", "цибуля", "морква",
        "буряк", "капуста", "огірок", "помідор", "гарбуз", "редис", "гриб", "ягода",
        "малина", "ожина", "порічка", "вишня", "черешня", "слива", "груша", "яблуко",
        "персик", "абрикос", "диня", "кавун", "лимон", "апельсин", "банан", "манго",
        "горіх", "мигдаль", "каштан", "жолудь", "кава", "чай", "какао", "сік",
        "компот", "узвар", "квас", "лимонад", "шоколад", "цукерка", "печиво", "зефір",
        // 257–320: ремесло, інструменти, техніка
        "молот", "сокира", "пила", "рубанок", "свердло", "цвях", "гвинт", "болт",
        "гайка", "кліщі", "лопата", "граблі", "сапа", "коса", "серп", "плуг",
        "колесо", "вісь", "ланцюг", "мотузка", "канат", "якір", "вітрило", "весло",
        "човен", "корабель", "пором", "плід", "вагон", "потяг", "трамвай", "автобус",
        "машина", "байк", "скутер", "літак", "ракета", "компас", "карта", "глобус",
        "радар", "маяк", "антена", "екран", "кнопка", "диск", "файл", "папка",
        "сервер", "кабель", "чип", "плата", "батарея", "мотор", "насос", "клапан",
        "гніздо", "пружина", "шестерня", "лінза", "призма", "магніт", "спіраль", "рамка",
        // 321–384: місто, подорожі, місця
        "місто", "село", "вулиця", "проспект", "провулок", "площа", "парк", "сквер",
        "бульвар", "міст", "арка", "фонтан", "ринок", "крамниця", "пекарня", "кав'ярня",
        "школа", "ліцей", "музей", "театр", "кіно", "бібліотека", "архів", "пошта",
        "вокзал", "порт", "причал", "аеропорт", "дорога", "шлях", "траса", "стежка",
        "перевал", "тунель", "канал", "гребля", "млин", "ферма", "пасіка", "садок",
        "двір", "огорожа", "паркан", "веранда", "тераса", "клуб", "сцена", "арена",
        "стадіон", "басейн", "корт", "трамплін", "табір", "намет", "вогнище", "комфорт",
        "готель", "хатина", "форт", "гавань", "пірс", "набережна", "альтанка", "колодязь",
        // 385–448: мистецтво, звук, час, числа, форми
        "музика", "пісня", "звук", "луна", "ритм", "темп", "акорд", "нота",
        "струна", "скрипка", "гітара", "флейта", "труба", "барабан", "арфа", "хор",
        "танець", "вальс", "вірш", "роман", "казка", "байка", "легенда", "образ",
        "лінія", "крапка", "коло", "овал", "квадрат", "ромб", "куб", "сфера",
        "конус", "дуга", "кут", "грань", "візерунок", "штрих", "тінь", "блиск",
        "ранок", "день", "вечір", "ніч", "світанок", "захід", "північ", "опівдень",
        "весна", "літо", "осінь", "зима", "січень", "лютий", "квітень", "травень",
        "червень", "липень", "серпень", "вересень", "жовтень", "грудень", "мить", "епоха",
        // 449–512: якості, рух, явища, матеріали
        "золото", "срібло", "мідь", "латунь", "бронза", "залізо", "сталь", "олово",
        "свинець", "граніт", "мармур", "кварц", "бурштин", "перлина", "алмаз", "рубін",
        "смарагд", "сапфір", "нефрит", "кремінь", "глина", "пісок", "щебінь", "цегла",
        "бетон", "скло", "фарфор", "дерево", "корок", "папір", "картон", "шкіра",
        "шовк", "вовна", "бавовна", "полотно", "сукно", "оксамит", "віск", "смола",
        "іскра", "полум'я", "дим", "попіл", "вугілля", "тепло", "холод", "світло",
        "промінь", "спалах", "рух", "крок", "стрибок", "політ", "старт", "фініш",
        "сила", "спокій", "радість", "сміх", "мрія", "надія", "довіра", "свобода"
    )

    val EN_512: List<String> = listOf(
        // 1–64: nature
        "oak", "pine", "birch", "maple", "willow", "cedar", "spruce", "ash",
        "elm", "alder", "aspen", "beech", "fern", "moss", "clover", "ivy",
        "reed", "sage", "mint", "thyme", "basil", "lotus", "tulip", "daisy",
        "rose", "lily", "poppy", "iris", "forest", "grove", "meadow", "plain",
        "ridge", "cliff", "canyon", "valley", "cavern", "summit", "hill", "dune",
        "river", "creek", "stream", "brook", "lake", "pond", "ocean", "bay",
        "island", "shore", "beach", "wave", "foam", "tide", "spring", "mist",
        "cloud", "sky", "star", "moon", "sun", "wind", "breeze", "storm",
        // 65–128: animals
        "wolf", "fox", "bear", "deer", "elk", "moose", "bison", "boar",
        "hare", "lynx", "otter", "beaver", "badger", "mole", "mouse", "cat",
        "hound", "horse", "colt", "bull", "goat", "sheep", "ram", "yak",
        "lion", "tiger", "puma", "jaguar", "zebra", "camel", "llama", "panda",
        "eagle", "falcon", "hawk", "owl", "raven", "crow", "crane", "stork",
        "swan", "goose", "duck", "gull", "dove", "robin", "finch", "wren",
        "trout", "salmon", "pike", "perch", "carp", "shark", "whale", "seal",
        "crab", "shrimp", "bee", "wasp", "moth", "ant", "frog", "turtle",
        // 129–192: home & objects
        "home", "cabin", "house", "villa", "tower", "castle", "gate", "door",
        "arch", "wall", "roof", "attic", "cellar", "stairs", "porch", "deck",
        "room", "hall", "kitchen", "study", "den", "lobby", "table", "chair",
        "bench", "sofa", "couch", "cradle", "shelf", "chest", "trunk", "lamp",
        "torch", "candle", "mirror", "clock", "carpet", "rug", "quilt", "pillow",
        "book", "page", "sheet", "memo", "pen", "pencil", "brush", "crayon",
        "paint", "thread", "needle", "button", "key", "lock", "bell", "chime",
        "cup", "mug", "plate", "bowl", "spoon", "fork", "knife", "kettle",
        // 193–256: food & drink
        "bread", "loaf", "toast", "bun", "pie", "cake", "tart", "waffle",
        "soup", "stew", "broth", "pasta", "rice", "grain", "oat", "corn",
        "cheese", "butter", "cream", "milk", "honey", "sugar", "salt", "pepper",
        "garlic", "onion", "carrot", "beet", "bean", "pea", "olive", "fig",
        "apple", "pear", "plum", "cherry", "peach", "berry", "grape", "melon",
        "lemon", "lime", "orange", "mango", "kiwi", "date", "nut", "almond",
        "walnut", "pecan", "acorn", "cocoa", "coffee", "tea", "juice", "cider",
        "fudge", "candy", "cookie", "donut", "muffin", "bagel", "salsa", "jam",
        // 257–320: tools & craft
        "hammer", "mallet", "axe", "saw", "plane", "drill", "chisel", "wrench",
        "pliers", "clamp", "nail", "screw", "bolt", "hinge", "lever", "pulley",
        "shovel", "rake", "spade", "hoe", "plow", "scythe", "wheel", "axle",
        "chain", "rope", "cord", "twine", "knot", "anchor", "sail", "oar",
        "boat", "canoe", "raft", "ferry", "ship", "yacht", "barge", "train",
        "wagon", "cart", "coach", "tram", "truck", "bike", "glider", "rocket",
        "radar", "beacon", "signal", "switch", "cable", "wire", "chip", "board",
        "motor", "pump", "valve", "piston", "gear", "spoke", "lens", "magnet",
        // 321–384: places & travel
        "city", "town", "port", "harbor", "dock", "pier", "marina", "canal",
        "bridge", "tunnel", "plaza", "square", "park", "garden", "yard", "fence",
        "path", "trail", "route", "road", "street", "lane", "avenue", "alley",
        "market", "shop", "bakery", "cafe", "bistro", "inn", "hotel", "camp",
        "tent", "lodge", "ranch", "farm", "barn", "mill", "smithy", "forge",
        "school", "campus", "museum", "cinema", "stage", "arena", "court", "pool",
        "track", "field", "pitch", "dome", "spire", "vault", "crypt", "shrine",
        "desert", "oasis", "tundra", "taiga", "fjord", "lagoon", "reef", "atoll",
        // 385–448: art, music, shapes, time
        "music", "song", "tune", "melody", "rhythm", "tempo", "chord", "note",
        "tone", "echo", "sound", "voice", "choir", "drum", "flute", "harp",
        "violin", "guitar", "piano", "horn", "bugle", "organ", "dance", "waltz",
        "poem", "verse", "story", "fable", "myth", "novel", "essay", "script",
        "line", "point", "circle", "oval", "cone", "cube", "prism", "sphere",
        "arc", "angle", "stripe", "grid", "frame", "sketch", "shade", "glow",
        "dawn", "morning", "noon", "dusk", "night", "april", "june", "july",
        "autumn", "winter", "summer", "march", "monday", "friday", "epoch", "minute",
        // 449–512: materials, elements, ideas
        "gold", "silver", "copper", "brass", "bronze", "iron", "steel", "zinc",
        "quartz", "amber", "pearl", "ruby", "jade", "opal", "agate", "flint",
        "slate", "marble", "clay", "sand", "stone", "brick", "glass", "timber",
        "paper", "card", "leather", "silk", "wool", "cotton", "linen", "velvet",
        "felt", "wax", "resin", "tar", "soot", "smoke", "ember", "flame",
        "spark", "flash", "beam", "ray", "frost", "snow", "hail", "rain",
        "step", "leap", "glide", "drift", "orbit", "pulse", "shift", "climb",
        "calm", "hope", "trust", "pride", "brave", "grace", "craft", "focus"
    )
}
