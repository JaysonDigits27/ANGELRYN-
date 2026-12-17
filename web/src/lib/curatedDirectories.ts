import type { Post } from '../types/models';

export interface ExternalPoetryResource {
  id: string;
  websiteName: string;
  title: string;
  poetOrCurator: string;
  language: string;
  category: string;
  shortDescription: string;
  sourceUrl: string;
}

export interface DirectoryWriterEntry {
  id: string;
  name: string;
  eraOrLabel: string;
  language: string;
  literaryCategory: string;
  shortBio: string;
  sourceName: string;
  profileUrl: string;
  readingUrl: string;
  readingTitle: string;
}

export interface FreePublicBookEntry {
  id: string;
  title: string;
  author: string;
  language: string;
  category: string;
  sourceName: string;
  description: string;
  readUrl: string;
  coverSrc: string;
}

export const POETRY_WEB_RESOURCES: ExternalPoetryResource[] = [
  {
    id: 'hellopoetry_tagalog',
    websiteName: 'HelloPoetry',
    title: 'Tagalog Poetry Collection',
    poetOrCurator: 'Tagalog Poets Community',
    language: 'Tagalog',
    category: 'Tagalog Poetry',
    shortDescription:
      'Contemporary Tagalog poems, spoken-word reflections, and heartfelt verses published directly by authors on HelloPoetry.',
    sourceUrl: 'https://hellopoetry.com/tags/tagalog',
  },
  {
    id: 'hellopoetry_love',
    websiteName: 'HelloPoetry',
    title: 'English & Bilingual Love Verse',
    poetOrCurator: 'Independent Poets',
    language: 'English',
    category: 'English Poetry',
    shortDescription:
      'Explore modern lyrical love poems and free-verse confessions written by independent poets around the world.',
    sourceUrl: 'https://hellopoetry.com/tags/love/',
  },
  {
    id: 'wikisource_tl_panitikan',
    websiteName: 'Tagalog Wikisource',
    title: 'Panitikang Pilipino & Mga Tula',
    poetOrCurator: 'Philippine Literary Archives',
    language: 'Tagalog',
    category: 'Filipino Literature',
    shortDescription:
      'Public-domain Tagalog poetry, awit, korido, and historical Filipino literary manuscripts preserved openly.',
    sourceUrl: 'https://tl.wikisource.org/wiki/Unang_Pahina',
  },
  {
    id: 'wikisource_en_ph',
    websiteName: 'English Wikisource',
    title: 'Portal: Philippine Literature',
    poetOrCurator: 'Wikisource Contributors',
    language: 'English / Tagalog',
    category: 'Filipino Literature',
    shortDescription:
      'Curated public-domain classics and historical Filipino essays, poems, and translations.',
    sourceUrl: 'https://en.wikisource.org/wiki/Portal:Philippine_literature',
  },
  {
    id: 'gutenberg_poetry_shelf',
    websiteName: 'Project Gutenberg',
    title: 'Classic World Poetry Bookshelf',
    poetOrCurator: 'Project Gutenberg Archive',
    language: 'English',
    category: 'Classic Poems',
    shortDescription:
      'Thousands of free public-domain poetry anthologies and classic verse volumes available to read online.',
    sourceUrl: 'https://www.gutenberg.org/ebooks/bookshelf/60',
  },
  {
    id: 'gutenberg_rizal',
    websiteName: 'Project Gutenberg',
    title: 'Dr. José Rizal Literary Works',
    poetOrCurator: 'José Rizal (Public Domain)',
    language: 'Tagalog / English / Spanish',
    category: 'Filipino Literature',
    shortDescription:
      "Complete public-domain editions of José Rizal's historical novels, poems, and correspondence.",
    sourceUrl: 'https://www.gutenberg.org/ebooks/author/2183',
  },
];

export const WRITER_DIRECTORY_ENTRIES: DirectoryWriterEntry[] = [
  {
    id: 'dir_balagtas',
    name: 'Francisco Balagtas',
    eraOrLabel: 'Classic Tagalog Poet (1788–1862)',
    language: 'Tagalog',
    literaryCategory: 'Filipino Writers & Tagalog Poets',
    shortBio:
      "Revered laureate of Tagalog poetry and author of the epic awit 'Florante at Laura'.",
    sourceName: 'Wikisource Archive',
    profileUrl: 'https://tl.wikisource.org/wiki/Awtor:Francisco_Balagtas',
    readingUrl: 'https://tl.wikisource.org/wiki/Florante_at_Laura',
    readingTitle: 'Read Florante at Laura',
  },
  {
    id: 'dir_rizal',
    name: 'José Rizal',
    eraOrLabel: 'Filipino Novelist & Poet (1861–1896)',
    language: 'Tagalog / Spanish / English',
    literaryCategory: 'Filipino Writers',
    shortBio:
      'National hero, poet, and essayist whose novels and verses shaped Philippine literature.',
    sourceName: 'Project Gutenberg',
    profileUrl: 'https://www.gutenberg.org/ebooks/author/2183',
    readingUrl: 'https://www.gutenberg.org/ebooks/6737',
    readingTitle: 'Read Noli Me Tángere',
  },
  {
    id: 'dir_leona_florentino',
    name: 'Leona Florentino',
    eraOrLabel: 'Ilocano Poetess (1849–1884)',
    language: 'Ilocano / Spanish',
    literaryCategory: 'Ilocano Writers',
    shortBio:
      "Celebrated as the Mother of Philippine Women's Literature, known for lyrical Ilocano poetry.",
    sourceName: 'Wikipedia Literary Bio',
    profileUrl: 'https://en.wikipedia.org/wiki/Leona_Florentino',
    readingUrl: 'https://en.wikisource.org/wiki/Portal:Philippine_literature',
    readingTitle: 'Philippine Literature Portal',
  },
  {
    id: 'dir_villa',
    name: 'José García Villa',
    eraOrLabel: 'Filipino-English Poet (1908–1997)',
    language: 'English',
    literaryCategory: 'English Poets & Filipino Writers',
    shortBio:
      "National Artist of the Philippines for Literature, famed for 'comma poems' and modernist English verse.",
    sourceName: 'Wikipedia Literary Bio',
    profileUrl: 'https://en.wikipedia.org/wiki/Jos%C3%A9_Garc%C3%ADa_Villa',
    readingUrl: 'https://www.poetryfoundation.org/poets/jose-garcia-villa',
    readingTitle: 'Poetry Foundation Profile',
  },
  {
    id: 'dir_hellopoetry_tagalog',
    name: 'HelloPoetry Tagalog Voices',
    eraOrLabel: 'Contemporary Community Directory',
    language: 'Tagalog',
    literaryCategory: 'Contemporary Writers',
    shortBio:
      'External directory linking directly to independent Tagalog poets sharing original verse on HelloPoetry.',
    sourceName: 'HelloPoetry',
    profileUrl: 'https://hellopoetry.com/tags/tagalog',
    readingUrl: 'https://hellopoetry.com/tags/tagalog',
    readingTitle: 'Explore Tagalog Poets',
  },
  {
    id: 'dir_dickinson',
    name: 'Emily Dickinson',
    eraOrLabel: 'Classic American Poet (1830–1886)',
    language: 'English',
    literaryCategory: 'Classic Authors & English Poets',
    shortBio:
      'Master of concise, haunting English lyrics on solitude, nature, love, and immortality.',
    sourceName: 'Project Gutenberg',
    profileUrl: 'https://www.gutenberg.org/ebooks/author/996',
    readingUrl: 'https://www.gutenberg.org/ebooks/12242',
    readingTitle: 'Read Poems (Series 1–3)',
  },
  {
    id: 'dir_gibran',
    name: 'Kahlil Gibran',
    eraOrLabel: 'Classic Philosopher-Poet (1883–1931)',
    language: 'English',
    literaryCategory: 'Classic Authors',
    shortBio:
      'Renowned for timeless poetic essays on love, sorrow, friendship, and human purpose.',
    sourceName: 'Project Gutenberg',
    profileUrl: 'https://www.gutenberg.org/ebooks/author/1857',
    readingUrl: 'https://www.gutenberg.org/ebooks/58585',
    readingTitle: 'Read The Prophet',
  },
];

export const FREE_LITERATURE_RESOURCES: FreePublicBookEntry[] = [
  {
    id: 'free_florante',
    title: 'Florante at Laura',
    author: 'Francisco Balagtas',
    language: 'Tagalog',
    category: 'Filipino Literature',
    sourceName: 'Tagalog Wikisource',
    description:
      'Classic Filipino metrical romance in Tagalog verse — free public-domain edition.',
    readUrl: 'https://tl.wikisource.org/wiki/Florante_at_Laura',
    coverSrc: '/images/img_book_cover_tahanan.jpg',
  },
  {
    id: 'free_noli',
    title: 'Noli Me Tángere',
    author: 'Dr. José Rizal',
    language: 'English / Tagalog',
    category: 'Filipino Literature',
    sourceName: 'Project Gutenberg',
    description:
      'Landmark Philippine classic exploring love, sacrifice, and social awakening.',
    readUrl: 'https://www.gutenberg.org/ebooks/6737',
    coverSrc: '/images/img_hero_literary_banner.jpg',
  },
  {
    id: 'free_elfili',
    title: 'El Filibusterismo (The Reign of Greed)',
    author: 'Dr. José Rizal',
    language: 'English',
    category: 'Filipino Literature',
    sourceName: 'Project Gutenberg',
    description:
      'The dramatic sequel to Noli Me Tángere, preserved openly in Project Gutenberg.',
    readUrl: 'https://www.gutenberg.org/ebooks/10676',
    coverSrc: '/images/img_book_cover_moonlight.jpg',
  },
  {
    id: 'free_dickinson',
    title: 'Poems by Emily Dickinson (Complete Series)',
    author: 'Emily Dickinson',
    language: 'English',
    category: 'Public-Domain Poetry',
    sourceName: 'Project Gutenberg',
    description:
      'Iconic lyric poetry anthology on hope, memory, and quiet reflection.',
    readUrl: 'https://www.gutenberg.org/ebooks/12242',
    coverSrc: '/images/img_quote_canvas_botanical.jpg',
  },
  {
    id: 'free_prophet',
    title: 'The Prophet',
    author: 'Kahlil Gibran',
    language: 'English',
    category: 'Classic Literature',
    sourceName: 'Project Gutenberg',
    description:
      'Twenty-six prose poetry fables touching love, work, joy, sorrow, and freedom.',
    readUrl: 'https://www.gutenberg.org/ebooks/58585',
    coverSrc: '/images/img_book_cover_moonlight.jpg',
  },
];

export const GUEST_SHOWCASE_POSTS: Post[] = [
  {
    id: 'showcase_founder_welcome',
    authorId: 'showcase_founder',
    authorName: 'Jayson Angeles',
    authorUsername: 'jaybenta_digits',
    authorAvatarKey: 'sampaguita_gold',
    postType: 'POEM',
    category: 'Tagalog Poetry',
    title: 'Sa Bawat Pahinang Hindi Masabi',
    body: `May mga liham na sa tinta lamang lumalaya,\nMga damdaming tahimik sa ilalim ng buwan;\nSa bawat taludtod, may pusong nagtitiwala—\nNa balang araw, ang salita ay makakahanap ng daan.`,
    quoteBackground: 'midnight_navy',
    quoteFontStyle: 'SERIF',
    mediaType: 'NONE',
    videoDurationSec: 0,
    hashtags: ['#ANGELRYN', '#TagalogPoetry', '#GawangPinoy'],
    aiAssisted: false,
    visibility: 'PUBLIC',
    featured: true,
    likesCount: 42,
    commentsCount: 6,
    sharesCount: 9,
    createdAt: null,
  },
  {
    id: 'showcase_quote_sanctuary',
    authorId: 'showcase_community_1',
    authorName: 'ANGELRYN Editorial',
    authorUsername: 'angelryn_sanctuary',
    authorAvatarKey: 'crescent_lavender',
    postType: 'QUOTE_CARD',
    category: 'Motivation',
    title: 'Daily Ink Reflection',
    body: 'Sometimes the words we cannot say out loud become the quiet poetry that heals someone else.',
    quoteBackground: 'lavender_mist',
    quoteFontStyle: 'SERIF',
    mediaType: 'NONE',
    videoDurationSec: 0,
    hashtags: ['#WhereWordsFindTheirWay', '#QuoteStudio'],
    aiAssisted: false,
    visibility: 'PUBLIC',
    featured: true,
    likesCount: 31,
    commentsCount: 4,
    sharesCount: 12,
    createdAt: null,
  },
  {
    id: 'showcase_english_dusk',
    authorId: 'showcase_community_2',
    authorName: 'Clara Sampaguita',
    authorUsername: 'clara_verses',
    authorAvatarKey: 'starlight_ink',
    postType: 'POEM',
    category: 'English Poetry',
    title: 'Lanterns Over Midnight Water',
    body: `Keep a small lamp beside your open notebook,\nFor even the quietest syllable carries weight;\nWhat the hurried world forgets before sunrise,\nA careful poet remembers and turns into light.`,
    quoteBackground: 'botanical_watercolor',
    quoteFontStyle: 'LITERARY',
    mediaType: 'NONE',
    videoDurationSec: 0,
    hashtags: ['#EnglishPoetry', '#MidnightInk'],
    aiAssisted: false,
    visibility: 'PUBLIC',
    featured: false,
    likesCount: 19,
    commentsCount: 2,
    sharesCount: 5,
    createdAt: null,
  },
];

