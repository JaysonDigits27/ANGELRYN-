import React, { useEffect, useMemo, useState } from 'react';
import {
  BookOpen,
  CheckSquare,
  Download,
  ExternalLink,
  Feather,
  FileText,
  Globe,
  Image as ImageIcon,
  Plus,
  Search,
  Star,
  Volume2,
  X,
} from 'lucide-react';
import { FREE_LITERATURE_RESOURCES, GUEST_SHOWCASE_POSTS } from '../lib/curatedDirectories';
import {
  base64ToBlobUrl,
  fileToCompressedImageDataUrl,
  isSafeExternalUrl,
  readBookFileAttachment,
} from '../lib/firebase';
import {
  addBookChapter,
  publishDigitalBook,
  saveReadingProgress,
  subscribeBookChapters,
  subscribeBookReviews,
  submitBookReview,
} from '../services/socialAndBooksService';
import {
  BOOK_COVER_KEYS,
  DEFAULT_POETRY_CATEGORIES,
  getBookCoverSrc,
  type Book,
  type BookReview,
  type Chapter,
  type Post,
  type ReadingProgress,
  type UserProfile,
} from '../types/models';
import { PoetryAroundWebSection } from '../components/SharedUi';

export const PoetryPage: React.FC<{
  posts: Post[];
  onOpenComposePoem: () => void;
  onAuthorClick: (uid: string) => void;
}> = ({ posts, onOpenComposePoem, onAuthorClick }) => {
  const [selectedCat, setSelectedCat] = useState<string>('All');
  const [queryText, setQueryText] = useState('');
  const [readingPoem, setReadingPoem] = useState<Post | null>(null);

  const poems = useMemo(() => {
    const q = queryText.trim().toLowerCase();
    const source = posts.length > 0 ? posts : GUEST_SHOWCASE_POSTS;
    return source.filter(
      (p) =>
        (p.postType === 'POEM' || p.postType === 'CHALLENGE_ENTRY') &&
        (selectedCat === 'All' || p.category === selectedCat) &&
        (!q ||
          p.title.toLowerCase().includes(q) ||
          p.body.toLowerCase().includes(q) ||
          p.authorName.toLowerCase().includes(q))
    );
  }, [posts, selectedCat, queryText]);

  const speakPoem = (p: Post) => {
    if (!('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(`${p.title}. By ${p.authorName}. ${p.body}`);
    utter.rate = 0.92;
    window.speechSynthesis.speak(utter);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 className="font-serif" style={{ margin: 0 }}>ANGELRYN Poetry Library</h2>
          <p style={{ margin: '4px 0 0', fontSize: '0.9rem', color: 'var(--text-secondary)' }}>
            Tagalog, Ilocano, English, and bilingual Filipino poetry curated by our writing community.
          </p>
        </div>
        <button type="button" className="btn btn-primary" onClick={onOpenComposePoem}>
          <Feather size={16} /> Publish Poem
        </button>
      </div>

      <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
        <div className="search-box" style={{ maxWidth: 320 }}>
          <Search size={15} color="var(--text-muted)" />
          <input
            value={queryText}
            onChange={(e) => setQueryText(e.target.value)}
            placeholder="Filter poems..."
          />
        </div>
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {['All', ...DEFAULT_POETRY_CATEGORIES].map((cat) => (
            <button
              key={cat}
              type="button"
              className={`pill ${selectedCat === cat ? 'active' : ''}`}
              onClick={() => setSelectedCat(cat)}
            >
              {cat}
            </button>
          ))}
        </div>
      </div>

      <div className="grid-2">
        {poems.map((p) => (
          <article key={p.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
              <span className="badge-tag badge-blue">{p.category}</span>
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => speakPoem(p)}
                title="Listen to poem aloud"
              >
                <Volume2 size={16} />
              </button>
            </div>
            <h3 className="font-serif" style={{ margin: 0 }}>{p.title || 'Untitled Verse'}</h3>
            <button
              type="button"
              onClick={() => onAuthorClick(p.authorId)}
              style={{ background: 'none', border: 'none', padding: 0, textAlign: 'left', color: 'var(--lavender)', fontSize: '0.82rem', cursor: 'pointer' }}
            >
              by {p.authorName} (@{p.authorUsername})
            </button>
            <p className="font-literary" style={{ margin: 0, color: 'var(--text-secondary)', whiteSpace: 'pre-line', lineHeight: 1.6 }}>
              {p.body.length > 240 ? `${p.body.slice(0, 240)}...` : p.body}
            </p>
            <button type="button" className="btn btn-outline" onClick={() => setReadingPoem(p)}>
              Read Full Poem
            </button>
          </article>
        ))}
      </div>

      <PoetryAroundWebSection compact />

      {readingPoem && (
        <div className="modal-backdrop" onClick={() => setReadingPoem(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <span className="badge-tag badge-blue">{readingPoem.category}</span>
              <div style={{ display: 'flex', gap: 8 }}>
                <button type="button" className="btn btn-outline" onClick={() => speakPoem(readingPoem)}>
                  <Volume2 size={15} /> Read Aloud
                </button>
                <button type="button" className="btn btn-ghost" onClick={() => setReadingPoem(null)}>
                  <X size={18} />
                </button>
              </div>
            </div>
            <h2 className="font-serif" style={{ margin: '0 0 6px' }}>{readingPoem.title || 'Untitled Poem'}</h2>
            <p style={{ margin: '0 0 16px', color: 'var(--lavender)', fontSize: '0.88rem' }}>
              by {readingPoem.authorName} (@{readingPoem.authorUsername})
            </p>
            <div className="font-literary" style={{ whiteSpace: 'pre-line', lineHeight: 1.8, fontSize: '1.06rem' }}>
              {readingPoem.body}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export const BookshelfPage: React.FC<{
  currentUser: UserProfile | null;
  books: Book[];
  readingLists: ReadingProgress[];
  selectedBook: Book | null;
  onSelectBook: (b: Book | null) => void;
  onAuthorClick: (uid: string) => void;
  onToast: (msg: string) => void;
}> = ({ currentUser, books, readingLists, selectedBook, onSelectBook, onAuthorClick, onToast }) => {
  const [publishOpen, setPublishOpen] = useState(false);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 className="font-serif" style={{ margin: 0 }}>ANGELRYN Digital Bookshelf</h2>
          <p style={{ margin: '4px 0 0', fontSize: '0.9rem', color: 'var(--text-secondary)' }}>
            Publish full digital books with chapters, PDF or EPUB uploads, custom cover art, online reading mode, and verified free classics.
          </p>
        </div>
        {currentUser && (
          <button type="button" className="btn btn-gold" onClick={() => setPublishOpen(true)}>
            <Plus size={16} /> Publish Book / PDF / EPUB
          </button>
        )}
      </div>

      {/* Personal Reading Progress */}
      {readingLists.length > 0 && (
        <section className="card-compact">
          <strong style={{ color: 'var(--lavender)', fontSize: '0.9rem' }}>Your Reading Progress & Lists</strong>
          <div style={{ display: 'flex', gap: 12, overflowX: 'auto', marginTop: 10, paddingBottom: 4 }}>
            {readingLists.map((rp) => {
              const targetBook = books.find((b) => b.id === rp.bookId);
              return (
                <div
                  key={rp.id}
                  className="card-compact"
                  style={{ minWidth: 220, cursor: targetBook ? 'pointer' : 'default' }}
                  onClick={() => targetBook && onSelectBook(targetBook)}
                >
                  <div style={{ fontSize: '0.74rem', color: 'var(--gold)', fontWeight: 700 }}>{rp.listName}</div>
                  <div style={{ fontWeight: 700, marginTop: 2 }}>{rp.bookTitle}</div>
                  <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                    {rp.progressPercent}% complete
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Community Digital Books */}
      <section className="card">
        <h3 className="font-serif" style={{ margin: '0 0 14px' }}>Community Books & Manuscripts</h3>
        {books.length === 0 ? (
          <p style={{ color: 'var(--text-muted)', margin: 0 }}>
            No books published yet. Publish the first original e-book or poetry collection!
          </p>
        ) : (
          <div className="grid-3">
            {books.map((book) => (
              <div
                key={book.id}
                className="card-compact"
                style={{ display: 'flex', flexDirection: 'column', gap: 10, cursor: 'pointer' }}
                onClick={() => onSelectBook(book)}
              >
                <img
                  src={getBookCoverSrc(book.coverKey, book.coverData)}
                  alt={book.title}
                  style={{ width: '100%', height: 170, objectFit: 'cover', borderRadius: 10 }}
                />
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
                  <span className="badge-tag badge-blue">{book.fileType || 'CHAPTERS'}</span>
                  <span style={{ fontSize: '0.78rem', color: 'var(--gold)' }}>
                    ★ {book.averageRating.toFixed(1)} ({book.reviewsCount})
                  </span>
                </div>
                <h4 className="font-serif" style={{ margin: 0 }}>{book.title}</h4>
                <div style={{ fontSize: '0.78rem', color: 'var(--lavender)' }}>
                  by {book.authorName} • {book.language || 'English'}
                </div>
                <p style={{ margin: 0, fontSize: '0.82rem', color: 'var(--text-secondary)', flex: 1 }}>
                  {book.synopsis.length > 110 ? `${book.synopsis.slice(0, 110)}...` : book.synopsis}
                </p>
                <button type="button" className="btn btn-outline">
                  <BookOpen size={15} /> Open Reader
                </button>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Free Public-Domain Literature */}
      <section className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6 }}>
          <Globe size={18} color="var(--emerald)" />
          <h3 className="font-serif" style={{ margin: 0 }}>Free Literature (Public Domain Archives)</h3>
        </div>
        <p style={{ margin: '0 0 14px', fontSize: '0.86rem', color: 'var(--text-secondary)' }}>
          Direct external reading links to legally free Filipino & world classics on Tagalog Wikisource and Project Gutenberg.
        </p>
        <div className="grid-3">
          {FREE_LITERATURE_RESOURCES.map((item) => (
            <div key={item.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              <img src={item.coverSrc} alt={item.title} style={{ width: '100%', height: 130, objectFit: 'cover', borderRadius: 10 }} />
              <span className="badge-tag badge-external">{item.sourceName}</span>
              <h4 className="font-serif" style={{ margin: 0 }}>{item.title}</h4>
              <div style={{ fontSize: '0.78rem', color: 'var(--gold)' }}>
                {item.author} • {item.language}
              </div>
              <p style={{ margin: 0, fontSize: '0.82rem', color: 'var(--text-secondary)', flex: 1 }}>
                {item.description}
              </p>
              {isSafeExternalUrl(item.readUrl) && (
                <a
                  href={item.readUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn btn-primary"
                  style={{ textDecoration: 'none' }}
                >
                  <ExternalLink size={15} /> Read Free Classic
                </a>
              )}
            </div>
          ))}
        </div>
      </section>

      {selectedBook && (
        <BookReaderModal
          book={selectedBook}
          currentUser={currentUser}
          onClose={() => onSelectBook(null)}
          onAuthorClick={onAuthorClick}
          onToast={onToast}
        />
      )}

      {publishOpen && currentUser && (
        <PublishBookModal
          currentUser={currentUser}
          onClose={() => setPublishOpen(false)}
          onToast={onToast}
        />
      )}
    </div>
  );
};

const BookReaderModal: React.FC<{
  book: Book;
  currentUser: UserProfile | null;
  onClose: () => void;
  onAuthorClick: (uid: string) => void;
  onToast: (msg: string) => void;
}> = ({ book, currentUser, onClose, onAuthorClick, onToast }) => {
  const [chapters, setChapters] = useState<Chapter[]>([]);
  const [reviews, setReviews] = useState<BookReview[]>([]);
  const [activeChIdx, setActiveChIdx] = useState(0);
  const [rating, setRating] = useState(5);
  const [reviewText, setReviewText] = useState('');
  const [addChapterOpen, setAddChapterOpen] = useState(false);
  const [chTitle, setChTitle] = useState('');
  const [chContent, setChContent] = useState('');

  useEffect(() => {
    const u1 = subscribeBookChapters(book.id, setChapters);
    const u2 = subscribeBookReviews(book.id, setReviews);
    return () => {
      u1();
      u2();
    };
  }, [book.id]);

  const pdfBlobUrl = useMemo(() => {
    if (book.fileType === 'PDF' && book.fileData) {
      try {
        return base64ToBlobUrl(book.fileData, 'application/pdf');
      } catch {
        return null;
      }
    }
    return null;
  }, [book.fileType, book.fileData]);

  useEffect(() => {
    return () => {
      if (pdfBlobUrl) URL.revokeObjectURL(pdfBlobUrl);
    };
  }, [pdfBlobUrl]);

  const handleDownloadBookFile = () => {
    if (!book.fileData) return;
    const mime = book.fileType === 'PDF' ? 'application/pdf' : 'application/epub+zip';
    const url = base64ToBlobUrl(book.fileData, mime);
    const a = document.createElement('a');
    a.href = url;
    a.download = book.fileName || `${book.title}.${book.fileType === 'PDF' ? 'pdf' : 'epub'}`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 4000);
    onToast('Book file downloaded!');
  };

  const handleSaveList = async (listName: string) => {
    if (!currentUser) return;
    const pct = chapters.length > 0 ? Math.round(((activeChIdx + 1) / chapters.length) * 100) : 100;
    await saveReadingProgress(currentUser.userId, book, listName, activeChIdx, pct);
    onToast(`Saved to "${listName}" (${pct}%)`);
  };

  const handleSubmitReview = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!currentUser || !reviewText.trim()) return;
    await submitBookReview(currentUser, book, rating, reviewText);
    setReviewText('');
    onToast('Review published!');
  };

  const handleAddChapter = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!currentUser || !chTitle.trim() || !chContent.trim()) return;
    await addBookChapter(currentUser.userId, book.id, chapters.length + 1, chTitle, chContent);
    setChTitle('');
    setChContent('');
    setAddChapterOpen(false);
    onToast('New chapter published!');
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" style={{ maxWidth: 820 }} onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 12, marginBottom: 14 }}>
          <div style={{ display: 'flex', gap: 14, alignItems: 'center' }}>
            <img
              src={getBookCoverSrc(book.coverKey, book.coverData)}
              alt={book.title}
              style={{ width: 68, height: 92, objectFit: 'cover', borderRadius: 10 }}
            />
            <div>
              <h2 className="font-serif" style={{ margin: 0 }}>{book.title}</h2>
              <button
                type="button"
                onClick={() => onAuthorClick(book.authorId)}
                style={{ background: 'none', border: 'none', padding: 0, color: 'var(--lavender)', cursor: 'pointer', fontSize: '0.88rem' }}
              >
                by {book.authorName} (@{book.authorUsername})
              </button>
              <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)', marginTop: 4 }}>
                {book.language || 'English'} • {book.genre || book.category} • {book.readingCategory || 'Literary'}
                {book.publicationDate ? ` • ${book.publicationDate}` : ''}
              </div>
            </div>
          </div>
          <button type="button" className="btn btn-ghost" onClick={onClose}><X size={18} /></button>
        </div>

        <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', lineHeight: 1.55 }}>{book.synopsis}</p>

        {/* Actions */}
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 }}>
          {currentUser && (
            <>
              <button type="button" className="pill" onClick={() => handleSaveList('Currently Reading')}>
                Save Progress
              </button>
              <button type="button" className="pill" onClick={() => handleSaveList('Favorites')}>
                ★ Favorite
              </button>
            </>
          )}
          {book.fileData && (
            <button type="button" className="btn btn-gold" onClick={handleDownloadBookFile}>
              <Download size={15} /> Download {book.fileType} ({book.fileName})
            </button>
          )}
          {currentUser?.userId === book.authorId && (
            <button type="button" className="btn btn-outline" onClick={() => setAddChapterOpen(!addChapterOpen)}>
              <Plus size={15} /> Add Chapter
            </button>
          )}
        </div>

        {addChapterOpen && (
          <form onSubmit={handleAddChapter} className="card-compact" style={{ display: 'grid', gap: 8, marginBottom: 14 }}>
            <input className="input" value={chTitle} onChange={(e) => setChTitle(e.target.value)} placeholder="Chapter title" required />
            <textarea className="textarea" rows={5} value={chContent} onChange={(e) => setChContent(e.target.value)} placeholder="Write chapter text..." required />
            <button type="submit" className="btn btn-primary">Publish Chapter</button>
          </form>
        )}

        {/* Inline PDF Reader */}
        {pdfBlobUrl && (
          <div style={{ marginBottom: 16 }}>
            <strong style={{ display: 'block', marginBottom: 6, color: 'var(--gold)' }}>
              Online PDF Reader
            </strong>
            <iframe
              src={pdfBlobUrl}
              title={book.title}
              style={{ width: '100%', height: 420, borderRadius: 12, border: '1px solid var(--border-strong)', background: '#fff' }}
            />
          </div>
        )}

        {/* Preview Text */}
        {book.previewText && (
          <div className="card-compact" style={{ marginBottom: 14 }}>
            <strong style={{ color: 'var(--lavender)', fontSize: '0.84rem' }}>Book Excerpt / Preview</strong>
            <p className="font-literary" style={{ margin: '6px 0 0', whiteSpace: 'pre-line', lineHeight: 1.7 }}>
              {book.previewText}
            </p>
          </div>
        )}

        {/* Chapters Reader */}
        {chapters.length > 0 && (
          <div className="card-compact" style={{ marginBottom: 16 }}>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 10 }}>
              {chapters.map((ch, idx) => (
                <button
                  key={ch.id}
                  type="button"
                  className={`pill ${activeChIdx === idx ? 'active' : ''}`}
                  onClick={() => setActiveChIdx(idx)}
                >
                  Ch. {ch.chapterNumber}
                </button>
              ))}
            </div>
            {chapters[activeChIdx] && (
              <div>
                <h4 className="font-serif" style={{ margin: '0 0 8px' }}>
                  Chapter {chapters[activeChIdx].chapterNumber}: {chapters[activeChIdx].title}
                </h4>
                <div className="font-literary" style={{ whiteSpace: 'pre-line', lineHeight: 1.75, fontSize: '0.98rem' }}>
                  {chapters[activeChIdx].content}
                </div>
              </div>
            )}
          </div>
        )}

        {/* Reviews */}
        <div className="card-compact">
          <h4 style={{ margin: '0 0 10px' }}>Reader Reviews ({reviews.length})</h4>
          {currentUser && (
            <form onSubmit={handleSubmitReview} style={{ display: 'grid', gap: 8, marginBottom: 12 }}>
              <div style={{ display: 'flex', gap: 6 }}>
                {[1, 2, 3, 4, 5].map((n) => (
                  <button
                    key={n}
                    type="button"
                    className={`pill ${rating >= n ? 'active' : ''}`}
                    onClick={() => setRating(n)}
                  >
                    <Star size={13} fill={rating >= n ? 'currentColor' : 'none'} /> {n}
                  </button>
                ))}
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <input
                  className="input"
                  value={reviewText}
                  onChange={(e) => setReviewText(e.target.value)}
                  placeholder="Share your book review..."
                />
                <button type="submit" className="btn btn-primary" disabled={!reviewText.trim()}>
                  Post
                </button>
              </div>
            </form>
          )}
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {reviews.map((r) => (
              <div key={r.id} style={{ borderTop: '1px solid var(--border-subtle)', paddingTop: 8 }}>
                <div style={{ fontSize: '0.82rem', color: 'var(--gold)' }}>
                  {r.reviewerName} • {'★'.repeat(r.rating)}
                </div>
                <p style={{ margin: '2px 0 0', fontSize: '0.88rem' }}>{r.comment}</p>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};

const PublishBookModal: React.FC<{
  currentUser: UserProfile;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({ currentUser, onClose, onToast }) => {
  const [title, setTitle] = useState('');
  const [synopsis, setSynopsis] = useState('');
  const [category, setCategory] = useState<string>(DEFAULT_POETRY_CATEGORIES[8]);
  const [coverKey, setCoverKey] = useState('moonlight');
  const [coverData, setCoverData] = useState<string | undefined>(undefined);
  const [language, setLanguage] = useState('Tagalog / English');
  const [genre, setGenre] = useState('Poetry & Prose');
  const [publicationDate, setPublicationDate] = useState(new Date().toISOString().slice(0, 10));
  const [readingCategory, setReadingCategory] = useState('Contemporary Filipino');
  const [fileType, setFileType] = useState<'CHAPTERS' | 'PDF' | 'EPUB'>('CHAPTERS');
  const [fileName, setFileName] = useState('');
  const [fileData, setFileData] = useState<string | undefined>(undefined);
  const [previewText, setPreviewText] = useState('');
  const [firstChTitle, setFirstChTitle] = useState('Chapter 1');
  const [firstChContent, setFirstChContent] = useState('');
  const [copyrightOk, setCopyrightOk] = useState(false);
  const [busy, setBusy] = useState(false);

  const handleCoverUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await fileToCompressedImageDataUrl(file, 680, 230_000);
      setCoverData(dataUrl);
    } catch (err: unknown) {
      onToast((err as Error).message);
    }
  };

  const handleBookFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const res = await readBookFileAttachment(file);
      setFileType(res.fileType);
      setFileName(res.fileName);
      setFileData(res.fileData);
      if (!previewText.trim()) setPreviewText(res.previewText);
      onToast(`${res.fileName} attached cleanly!`);
    } catch (err: unknown) {
      onToast((err as Error).message);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!copyrightOk) {
      onToast('Please confirm copyright / authorship permission before publishing.');
      return;
    }
    setBusy(true);
    try {
      await publishDigitalBook(currentUser, {
        title,
        synopsis,
        category,
        coverKey,
        coverData,
        language,
        genre,
        publicationDate,
        readingCategory,
        fileType,
        fileName: fileName || undefined,
        fileData,
        previewText: previewText || undefined,
        copyrightConfirmed: copyrightOk,
        firstChapterTitle: firstChTitle,
        firstChapterContent: firstChContent,
      });
      onToast('Digital book published to ANGELRYN Bookshelf!');
      onClose();
    } catch (err: unknown) {
      onToast((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" style={{ maxWidth: 680 }} onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <h3 className="font-serif" style={{ margin: 0 }}>Publish Digital Book</h3>
          <button type="button" className="btn btn-ghost" onClick={onClose}><X size={18} /></button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 10 }}>
          <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Book Title" required />
          <textarea className="textarea" rows={3} value={synopsis} onChange={(e) => setSynopsis(e.target.value)} placeholder="Book synopsis & description..." required />

          <div className="grid-2">
            <input className="input" value={language} onChange={(e) => setLanguage(e.target.value)} placeholder="Language" />
            <input className="input" value={genre} onChange={(e) => setGenre(e.target.value)} placeholder="Genre" />
            <input className="input" value={publicationDate} onChange={(e) => setPublicationDate(e.target.value)} placeholder="Publication Date (YYYY-MM-DD)" />
            <input className="input" value={readingCategory} onChange={(e) => setReadingCategory(e.target.value)} placeholder="Reading Category" />
          </div>

          <div className="grid-2">
            <select className="select" value={category} onChange={(e) => setCategory(e.target.value)}>
              {DEFAULT_POETRY_CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
            <select className="select" value={coverKey} onChange={(e) => setCoverKey(e.target.value)}>
              {BOOK_COVER_KEYS.map((c) => <option key={c.key} value={c.key}>{c.label}</option>)}
            </select>
          </div>

          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            <label className="btn btn-outline" style={{ cursor: 'pointer' }}>
              <ImageIcon size={16} />
              <span>{coverData ? 'Cover Image Ready' : 'Upload Cover Image'}</span>
              <input type="file" accept="image/*" hidden onChange={handleCoverUpload} />
            </label>
            <label className="btn btn-outline" style={{ cursor: 'pointer' }}>
              <FileText size={16} />
              <span>{fileName ? `${fileType}: ${fileName}` : 'Attach PDF or EPUB (≤385 KB)'}</span>
              <input type="file" accept=".pdf,.epub,application/pdf,application/epub+zip" hidden onChange={handleBookFileUpload} />
            </label>
          </div>

          <textarea
            className="textarea"
            rows={2}
            value={previewText}
            onChange={(e) => setPreviewText(e.target.value)}
            placeholder="Optional opening preview / excerpt..."
          />

          <div className="card-compact" style={{ display: 'grid', gap: 8 }}>
            <strong style={{ fontSize: '0.84rem', color: 'var(--lavender)' }}>Optional Opening Chapter (Read Directly Online)</strong>
            <input className="input" value={firstChTitle} onChange={(e) => setFirstChTitle(e.target.value)} placeholder="Chapter 1 Title" />
            <textarea className="textarea" rows={4} value={firstChContent} onChange={(e) => setFirstChContent(e.target.value)} placeholder="Chapter 1 content..." />
          </div>

          <label style={{ display: 'flex', gap: 10, alignItems: 'flex-start', cursor: 'pointer', fontSize: '0.84rem', color: 'var(--text-secondary)' }}>
            <input
              type="checkbox"
              checked={copyrightOk}
              onChange={(e) => setCopyrightOk(e.target.checked)}
              style={{ marginTop: 3 }}
            />
            <span>
              <CheckSquare size={14} style={{ verticalAlign: 'middle', marginRight: 4 }} />
              I confirm this book is my original creation, authorized by the rights holder, or verified public domain.
            </span>
          </label>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
            <button type="button" className="btn btn-outline" onClick={onClose}>Cancel</button>
            <button type="submit" className="btn btn-gold" disabled={busy}>
              {busy ? 'Publishing...' : 'Publish Digital Book'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
