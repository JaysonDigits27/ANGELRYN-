package com.example.data

data class ExternalPoetryResource(
    val id: String,
    val websiteName: String,
    val title: String,
    val poetOrCurator: String,
    val language: String,
    val category: String,
    val shortDescription: String,
    val sourceUrl: String
)

data class DirectoryWriterEntry(
    val id: String,
    val name: String,
    val eraOrLabel: String,
    val language: String,
    val literaryCategory: String,
    val shortBio: String,
    val sourceName: String,
    val profileUrl: String,
    val readingUrl: String,
    val readingTitle: String
)

data class FreePublicBookEntry(
    val id: String,
    val title: String,
    val author: String,
    val language: String,
    val category: String,
    val sourceName: String,
    val description: String,
    val readUrl: String,
    val coverKey: String = "moonlight"
)

val HELLO_POETRY_ALLOWED_HOSTS = setOf("hellopoetry.com", "www.hellopoetry.com")

val HELLO_POETRY_QUICK_TOPICS = listOf(
    "Tagalog" to "https://hellopoetry.com/tags/tagalog/",
    "Filipino" to "https://hellopoetry.com/tags/filipino/",
    "Love" to "https://hellopoetry.com/tags/love/",
    "Heartbreak" to "https://hellopoetry.com/tags/heartbreak/",
    "Spoken Word" to "https://hellopoetry.com/tags/spoken-word/",
    "Latest" to "https://hellopoetry.com/"
)

val POETRY_WEB_RESOURCES = listOf(
    ExternalPoetryResource(
        id = "hellopoetry_tagalog",
        websiteName = "Hello Poetry",
        title = "Tagalog Poetry Posts",
        poetOrCurator = "Hello Poetry • Tagalog Community",
        language = "Tagalog",
        category = "Tagalog Poetry",
        shortDescription = "Read Tagalog poems, spoken-word pieces, and heartfelt verses directly inside ANGELRYN without leaving the app.",
        sourceUrl = "https://hellopoetry.com/tags/tagalog/"
    ),
    ExternalPoetryResource(
        id = "hellopoetry_filipino",
        websiteName = "Hello Poetry",
        title = "Filipino Poetry & Tula",
        poetOrCurator = "Hello Poetry • Filipino Writers",
        language = "Filipino / Taglish",
        category = "Filipino Poetry",
        shortDescription = "Discover Filipino poets sharing hugot, romance, longing, and life reflections straight from Hello Poetry.",
        sourceUrl = "https://hellopoetry.com/tags/filipino/"
    ),
    ExternalPoetryResource(
        id = "hellopoetry_love",
        websiteName = "Hello Poetry",
        title = "Love & Romance Poems",
        poetOrCurator = "Hello Poetry Community",
        language = "English / Tagalog",
        category = "Love Poetry",
        shortDescription = "Browse modern lyrical love poems and tender confessions directly inside our built-in reader.",
        sourceUrl = "https://hellopoetry.com/tags/love/"
    ),
    ExternalPoetryResource(
        id = "hellopoetry_heartbreak",
        websiteName = "Hello Poetry",
        title = "Heartbreak & Moving On",
        poetOrCurator = "Hello Poetry Community",
        language = "English / Tagalog",
        category = "Heartbreak",
        shortDescription = "Late-night verses about healing, goodbyes, and quiet strength read right here in ANGELRYN.",
        sourceUrl = "https://hellopoetry.com/tags/heartbreak/"
    ),
    ExternalPoetryResource(
        id = "hellopoetry_spoken",
        websiteName = "Hello Poetry",
        title = "Spoken Word & Free Verse",
        poetOrCurator = "Hello Poetry Community",
        language = "English / Tagalog",
        category = "Spoken Word",
        shortDescription = "Performative free-verse poetry posts curated on Hello Poetry — open and read immediately.",
        sourceUrl = "https://hellopoetry.com/tags/spoken-word/"
    )
)

val WRITER_DIRECTORY_ENTRIES = listOf(
    DirectoryWriterEntry(
        id = "dir_balagtas",
        name = "Francisco Balagtas",
        eraOrLabel = "Classic Tagalog Poet (1788–1862)",
        language = "Tagalog",
        literaryCategory = "Filipino Writers & Tagalog Poets",
        shortBio = "Revered laureate of Tagalog poetry and author of the epic awit 'Florante at Laura'.",
        sourceName = "Wikisource Archive",
        profileUrl = "https://tl.wikisource.org/wiki/Awtor:Francisco_Balagtas",
        readingUrl = "https://tl.wikisource.org/wiki/Florante_at_Laura",
        readingTitle = "Read Florante at Laura"
    ),
    DirectoryWriterEntry(
        id = "dir_rizal",
        name = "José Rizal",
        eraOrLabel = "Filipino Novelist & Poet (1861–1896)",
        language = "Tagalog / Spanish / English",
        literaryCategory = "Filipino Writers",
        shortBio = "National hero, poet, and essayist whose novels and verses shaped Philippine literature.",
        sourceName = "Project Gutenberg",
        profileUrl = "https://www.gutenberg.org/ebooks/author/2183",
        readingUrl = "https://www.gutenberg.org/ebooks/6737",
        readingTitle = "Read Noli Me Tángere"
    ),
    DirectoryWriterEntry(
        id = "dir_leona_florentino",
        name = "Leona Florentino",
        eraOrLabel = "Ilocano Poetess (1849–1884)",
        language = "Ilocano / Spanish",
        literaryCategory = "Ilocano Writers",
        shortBio = "Celebrated as the Mother of Philippine Women's Literature, known for lyrical Ilocano poetry.",
        sourceName = "Wikipedia Literary Bio",
        profileUrl = "https://en.wikipedia.org/wiki/Leona_Florentino",
        readingUrl = "https://en.wikisource.org/wiki/Portal:Philippine_literature",
        readingTitle = "Philippine Literature Portal"
    ),
    DirectoryWriterEntry(
        id = "dir_villa",
        name = "José García Villa",
        eraOrLabel = "Filipino-English Poet (1908–1997)",
        language = "English",
        literaryCategory = "English Poets & Filipino Writers",
        shortBio = "National Artist of the Philippines for Literature, famed for 'comma poems' and modernist English verse.",
        sourceName = "Wikipedia Literary Bio",
        profileUrl = "https://en.wikipedia.org/wiki/Jos%C3%A9_Garc%C3%ADa_Villa",
        readingUrl = "https://www.poetryfoundation.org/poets/jose-garcia-villa",
        readingTitle = "Poetry Foundation Profile"
    ),
    DirectoryWriterEntry(
        id = "dir_hellopoetry_tagalog",
        name = "HelloPoetry Tagalog Voices",
        eraOrLabel = "Contemporary Community Directory",
        language = "Tagalog",
        literaryCategory = "Contemporary Writers",
        shortBio = "External directory linking directly to independent Tagalog poets sharing original verse on HelloPoetry.",
        sourceName = "HelloPoetry",
        profileUrl = "https://hellopoetry.com/tags/tagalog",
        readingUrl = "https://hellopoetry.com/tags/tagalog",
        readingTitle = "Explore Tagalog Poets"
    ),
    DirectoryWriterEntry(
        id = "dir_dickinson",
        name = "Emily Dickinson",
        eraOrLabel = "Classic American Poet (1830–1886)",
        language = "English",
        literaryCategory = "Classic Authors & English Poets",
        shortBio = "Master of concise, haunting English lyrics on solitude, nature, love, and immortality.",
        sourceName = "Project Gutenberg",
        profileUrl = "https://www.gutenberg.org/ebooks/author/996",
        readingUrl = "https://www.gutenberg.org/ebooks/12242",
        readingTitle = "Read Poems (Series 1–3)"
    ),
    DirectoryWriterEntry(
        id = "dir_gibran",
        name = "Kahlil Gibran",
        eraOrLabel = "Classic Philosopher-Poet (1883–1931)",
        language = "English",
        literaryCategory = "Classic Authors",
        shortBio = "Renowned for timeless poetic essays on love, sorrow, friendship, and human purpose.",
        sourceName = "Project Gutenberg",
        profileUrl = "https://www.gutenberg.org/ebooks/author/1857",
        readingUrl = "https://www.gutenberg.org/ebooks/58585",
        readingTitle = "Read The Prophet"
    )
)

val FREE_LITERATURE_RESOURCES = listOf(
    FreePublicBookEntry(
        id = "free_florante",
        title = "Florante at Laura",
        author = "Francisco Balagtas",
        language = "Tagalog",
        category = "Filipino Literature",
        sourceName = "Tagalog Wikisource",
        description = "Classic Filipino metrical romance in Tagalog verse — free public-domain edition.",
        readUrl = "https://tl.wikisource.org/wiki/Florante_at_Laura",
        coverKey = "tahanan"
    ),
    FreePublicBookEntry(
        id = "free_noli",
        title = "Noli Me Tángere",
        author = "Dr. José Rizal",
        language = "English / Tagalog",
        category = "Filipino Literature",
        sourceName = "Project Gutenberg",
        description = "Landmark Philippine classic exploring love, sacrifice, and social awakening.",
        readUrl = "https://www.gutenberg.org/ebooks/6737",
        coverKey = "hero"
    ),
    FreePublicBookEntry(
        id = "free_elfili",
        title = "El Filibusterismo (The Reign of Greed)",
        author = "Dr. José Rizal",
        language = "English",
        category = "Filipino Literature",
        sourceName = "Project Gutenberg",
        description = "The dramatic sequel to Noli Me Tángere, preserved openly in Project Gutenberg.",
        readUrl = "https://www.gutenberg.org/ebooks/10676",
        coverKey = "moonlight"
    ),
    FreePublicBookEntry(
        id = "free_dickinson",
        title = "Poems by Emily Dickinson (Complete Series)",
        author = "Emily Dickinson",
        language = "English",
        category = "Public-Domain Poetry",
        sourceName = "Project Gutenberg",
        description = "Iconic lyric poetry anthology on hope, memory, and quiet reflection.",
        readUrl = "https://www.gutenberg.org/ebooks/12242",
        coverKey = "botanical"
    ),
    FreePublicBookEntry(
        id = "free_prophet",
        title = "The Prophet",
        author = "Kahlil Gibran",
        language = "English",
        category = "Classic Literature",
        sourceName = "Project Gutenberg",
        description = "Twenty-six prose poetry fables touching love, work, joy, sorrow, and freedom.",
        readUrl = "https://www.gutenberg.org/ebooks/58585",
        coverKey = "moonlight"
    )
)
