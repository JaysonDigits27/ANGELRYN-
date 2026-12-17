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

val POETRY_WEB_RESOURCES = listOf(
    ExternalPoetryResource(
        id = "hellopoetry_tagalog",
        websiteName = "HelloPoetry",
        title = "Tagalog Poetry Collection",
        poetOrCurator = "Tagalog Poets Community",
        language = "Tagalog",
        category = "Tagalog Poetry",
        shortDescription = "Contemporary Tagalog poems, spoken-word reflections, and heartfelt verses written by poets on HelloPoetry.",
        sourceUrl = "https://hellopoetry.com/tags/tagalog"
    ),
    ExternalPoetryResource(
        id = "hellopoetry_love",
        websiteName = "HelloPoetry",
        title = "English & Bilingual Love Verse",
        poetOrCurator = "Independent Poets",
        language = "English",
        category = "English Poetry",
        shortDescription = "Explore modern lyrical love poems and free-verse confessions published directly by authors.",
        sourceUrl = "https://hellopoetry.com/tags/love/"
    ),
    ExternalPoetryResource(
        id = "wikisource_tl_panitikan",
        websiteName = "Tagalog Wikisource",
        title = "Panitikang Pilipino & Mga Tula",
        poetOrCurator = "Philippine Literary Archives",
        language = "Tagalog",
        category = "Filipino Literature",
        shortDescription = "Public-domain Tagalog poetry, awit, korido, and historical Filipino literary manuscripts preserved openly.",
        sourceUrl = "https://tl.wikisource.org/wiki/Unang_Pahina"
    ),
    ExternalPoetryResource(
        id = "wikisource_en_ph",
        websiteName = "English Wikisource",
        title = "Portal: Philippine Literature",
        poetOrCurator = "Wikisource Contributors",
        language = "English / Tagalog",
        category = "Filipino Literature",
        shortDescription = "Curated public-domain classics and historical Filipino essays, poems, and translations.",
        sourceUrl = "https://en.wikisource.org/wiki/Portal:Philippine_literature"
    ),
    ExternalPoetryResource(
        id = "gutenberg_poetry_shelf",
        websiteName = "Project Gutenberg",
        title = "Classic World Poetry Bookshelf",
        poetOrCurator = "Project Gutenberg Archive",
        language = "English",
        category = "Classic Poems",
        shortDescription = "Thousands of free public-domain poetry anthologies and classic verse volumes available to read online.",
        sourceUrl = "https://www.gutenberg.org/ebooks/bookshelf/60"
    ),
    ExternalPoetryResource(
        id = "gutenberg_rizal",
        websiteName = "Project Gutenberg",
        title = "Dr. José Rizal Literary Works",
        poetOrCurator = "José Rizal (Public Domain)",
        language = "Tagalog / English / Spanish",
        category = "Filipino Literature",
        shortDescription = "Complete public-domain editions of José Rizal's historical novels, poems, and correspondence.",
        sourceUrl = "https://www.gutenberg.org/ebooks/author/2183"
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
