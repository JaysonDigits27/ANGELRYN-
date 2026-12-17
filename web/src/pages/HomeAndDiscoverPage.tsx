import React, { useMemo, useState } from 'react';
import {
  BookOpen,
  Feather,
  LogIn,
  Megaphone,
  MessageCircle,
  Palette,
  RefreshCw,
  Sparkles,
  UserCheck,
  UserPlus,
} from 'lucide-react';
import { POST_TYPE_LABELS, isUserOnline, type AnnouncementItem, type Book, type Conversation, type LikedPostItem, type Post, type PostType, type UserProfile } from '../types/models';
import { PostCard } from '../components/PostCardAndComments';
import { PoetryAroundWebSection, VerifiedBadge, WriterAvatar, WritersDirectorySection } from '../components/SharedUi';
import type { NavRoute } from '../components/Layout';

export const HomePage: React.FC<{
  currentUser: UserProfile | null;
  isFirebaseConfigured: boolean;
  posts: Post[];
  writers: UserProfile[];
  writersById: Record<string, UserProfile>;
  announcements: AnnouncementItem[];
  likedMap: Record<string, LikedPostItem>;
  bookmarkSet: Set<string>;
  followingSet: Set<string>;
  onSignIn: () => void;
  onNavigate: (r: NavRoute) => void;
  onOpenCompose: (type?: PostType) => void;
  onOpenComments: (p: Post) => void;
  onAuthorClick: (uid: string) => void;
  onFounderBadgeClick: () => void;
  onToast: (msg: string) => void;
}> = ({
  currentUser,
  isFirebaseConfigured,
  posts,
  writers,
  writersById,
  announcements,
  likedMap,
  bookmarkSet,
  followingSet,
  onSignIn,
  onNavigate,
  onOpenCompose,
  onOpenComments,
  onAuthorClick,
  onFounderBadgeClick,
  onToast,
}) => {
  const [filterType, setFilterType] = useState<'ALL' | PostType>('ALL');
  const [shuffleSeed, setShuffleSeed] = useState(0);

  const onlineWriters = useMemo(
    () => writers.filter((w) => isUserOnline(w) || w.featured).slice(0, 14),
    [writers]
  );

  const displayedPosts = useMemo(() => {
    const base =
      filterType === 'ALL' ? posts : posts.filter((p) => p.postType === filterType);
    if (shuffleSeed === 0) return base;
    const copy = [...base];
    for (let i = copy.length - 1; i > 0; i--) {
      const j = Math.abs((shuffleSeed * 9301 + i * 49297) % (i + 1));
      [copy[i], copy[j]] = [copy[j], copy[i]];
    }
    return copy;
  }, [posts, filterType, shuffleSeed]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {/* Hero Banner */}
      <section
        className="card"
        style={{
          position: 'relative',
          overflow: 'hidden',
          padding: '28px 24px',
          background:
            'linear-gradient(125deg, rgba(15,30,61,0.92), rgba(45,28,82,0.86)), url(/images/img_hero_literary_banner.jpg) center/cover',
          borderColor: 'var(--border-strong)',
        }}
      >
        <div style={{ maxWidth: 680 }}>
          <span className="badge-tag badge-gold" style={{ marginBottom: 10 }}>
            🇵🇭 Gawang Pinoy • Official ANGELRYN Web Platform
          </span>
          <h2 className="font-serif" style={{ margin: '0 0 8px', fontSize: 'clamp(1.6rem, 3vw, 2.3rem)' }}>
            Where Words Find Their Way.
          </h2>
          <p style={{ margin: '0 0 18px', color: 'var(--text-secondary)', lineHeight: 1.6, fontSize: '0.96rem' }}>
            Publish original poems, stylized quote cards, spoken-word videos, and full PDF/EPUB digital books — synchronized seamlessly between your phone and desktop browser.
          </p>
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            {currentUser ? (
              <>
                <button type="button" className="btn btn-primary" onClick={() => onOpenCompose('POEM')}>
                  <Feather size={16} /> Write a Poem
                </button>
                <button type="button" className="btn btn-outline" onClick={() => onNavigate('quote_studio')}>
                  <Palette size={16} /> Open Quote Studio
                </button>
                <button type="button" className="btn btn-outline" onClick={() => onNavigate('books')}>
                  <BookOpen size={16} /> Publish Book / PDF
                </button>
                <button type="button" className="btn btn-outline" onClick={() => onNavigate('angel_ai')}>
                  <Sparkles size={16} color="var(--gold)" /> AI Angel & Quiz
                </button>
              </>
            ) : (
              <>
                <button
                  type="button"
                  className="btn btn-gold"
                  onClick={onSignIn}
                  disabled={!isFirebaseConfigured}
                >
                  <LogIn size={16} /> Sign in with Google to Sync Live Feed
                </button>
                <button type="button" className="btn btn-outline" onClick={() => onNavigate('discover')}>
                  Explore Poetry & Writers Directory
                </button>
              </>
            )}
          </div>
        </div>
      </section>

      {!isFirebaseConfigured && (
        <div className="card-compact" style={{ borderColor: 'var(--gold)', background: 'rgba(242,201,110,0.1)' }}>
          <strong style={{ color: 'var(--gold)' }}>Firebase Web Configuration Required for Live Sync</strong>
          <p style={{ margin: '4px 0 0', fontSize: '0.85rem', color: 'var(--text-secondary)' }}>
            Add <code>VITE_FIREBASE_API_KEY</code> and <code>VITE_FIREBASE_APP_ID</code> in Vercel Environment Variables (or <code>.env.local</code>) targeting project <code>gen-lang-client-0784956532</code> and named Firestore DB <code>ai-studio-android-angelryn-28220e20-b8ca-4154-ace4-94c5a5e99d1a</code>. Curated Poetry Web links & Directories remain browsable below.
          </p>
        </div>
      )}

      {/* Official Announcements */}
      {announcements.length > 0 && (
        <section className="card-compact" style={{ borderColor: 'rgba(242,201,110,0.4)', background: 'rgba(242,201,110,0.08)' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6, color: 'var(--gold)' }}>
            <Megaphone size={17} />
            <strong>Founder Announcement: {announcements[0].title}</strong>
          </div>
          <p style={{ margin: 0, fontSize: '0.9rem', color: 'var(--text-secondary)' }}>
            {announcements[0].body}
          </p>
        </section>
      )}

      {/* Active Writers Strip */}
      {onlineWriters.length > 0 && (
        <section className="card-compact">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <strong style={{ fontSize: '0.88rem', color: 'var(--lavender)' }}>Active & Featured Poets</strong>
            <button type="button" className="btn btn-ghost" onClick={() => onNavigate('discover')}>
              See all
            </button>
          </div>
          <div style={{ display: 'flex', gap: 14, overflowX: 'auto', paddingBottom: 4 }}>
            {onlineWriters.map((w) => (
              <div
                key={w.userId}
                onClick={() => onAuthorClick(w.userId)}
                style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6, minWidth: 74, cursor: 'pointer' }}
              >
                <WriterAvatar user={w} size={50} />
                <span style={{ fontSize: '0.75rem', textAlign: 'center', color: 'var(--text-secondary)', maxWidth: 74, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                  {w.displayName.split(' ')[0]}
                </span>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Feed Filter Bar + Refresh Mix */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <button
            type="button"
            className={`pill ${filterType === 'ALL' ? 'active' : ''}`}
            onClick={() => setFilterType('ALL')}
          >
            All Feed
          </button>
          {(['POEM', 'QUOTE_CARD', 'SHORT_STORY', 'VIDEO', 'BOOK_REC'] as PostType[]).map((t) => (
            <button
              key={t}
              type="button"
              className={`pill ${filterType === t ? 'active' : ''}`}
              onClick={() => setFilterType(t)}
            >
              {POST_TYPE_LABELS[t]}
            </button>
          ))}
        </div>

        <button
          type="button"
          className="btn btn-outline"
          onClick={() => {
            setShuffleSeed((s) => s + 1);
            onToast('Feed freshly shuffled!');
          }}
        >
          <RefreshCw size={15} /> Refresh Feed
        </button>
      </div>

      {/* Posts Feed */}
      {displayedPosts.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 32 }}>
          <Feather size={30} color="var(--lavender)" style={{ marginBottom: 10 }} />
          <h3 className="font-serif" style={{ margin: '0 0 6px' }}>
            {currentUser ? 'No verses match this filter yet' : 'Sign in with Google to view live community works'}
          </h3>
          <p style={{ margin: 0, color: 'var(--text-muted)', fontSize: '0.9rem' }}>
            Be the first to share a poem, quote card, or short story on ANGELRYN.
          </p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          {displayedPosts.map((post) => (
            <PostCard
              key={post.id}
              post={post}
              author={writersById[post.authorId]}
              currentUser={currentUser}
              myReaction={likedMap[post.id]?.reactionType}
              isBookmarked={bookmarkSet.has(post.id)}
              isFollowing={followingSet.has(post.authorId)}
              onOpenComments={onOpenComments}
              onAuthorClick={onAuthorClick}
              onFounderBadgeClick={onFounderBadgeClick}
              onToast={onToast}
            />
          ))}
        </div>
      )}

      {/* Curated Web Showcase right on Homepage for public discovery */}
      <PoetryAroundWebSection compact />
    </div>
  );
};

export const DiscoverPage: React.FC<{
  searchQuery: string;
  currentUser: UserProfile | null;
  writers: UserProfile[];
  posts: Post[];
  books: Book[];
  featuredGroups: Conversation[];
  followingSet: Set<string>;
  onFollow: (target: UserProfile, isFollowing: boolean) => void;
  onMessageWriter: (target: UserProfile) => void;
  onAuthorClick: (uid: string) => void;
  onFounderBadgeClick: () => void;
  onOpenBook: (b: Book) => void;
  onJoinGroup: (code: string) => void;
}> = ({
  searchQuery,
  currentUser,
  writers,
  posts,
  books,
  featuredGroups,
  followingSet,
  onFollow,
  onMessageWriter,
  onAuthorClick,
  onFounderBadgeClick,
  onOpenBook,
  onJoinGroup,
}) => {
  const q = searchQuery.trim().toLowerCase();
  const filteredWriters = writers.filter(
    (w) =>
      !q ||
      w.displayName.toLowerCase().includes(q) ||
      w.username.toLowerCase().includes(q) ||
      w.favoriteCategory.toLowerCase().includes(q)
  );
  const filteredPosts = posts.filter(
    (p) =>
      !q ||
      p.title.toLowerCase().includes(q) ||
      p.body.toLowerCase().includes(q) ||
      p.authorName.toLowerCase().includes(q) ||
      p.category.toLowerCase().includes(q)
  );
  const filteredBooks = books.filter(
    (b) =>
      !q ||
      b.title.toLowerCase().includes(q) ||
      b.authorName.toLowerCase().includes(q) ||
      (b.genre || '').toLowerCase().includes(q)
  );

  const featuredWriters = filteredWriters.filter((w) => w.featured || w.nominatedTitle);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="card">
        <h2 className="font-serif" style={{ margin: '0 0 6px' }}>Discover Poets, Books & Web Archives</h2>
        <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: '0.92rem' }}>
          {q
            ? `Showing matches for "${searchQuery}" (${filteredWriters.length} writers, ${filteredPosts.length} posts, ${filteredBooks.length} books).`
            : 'Explore rising ANGELRYN writers, featured literary circles, and curated poetry collections across the web.'}
        </p>
      </div>

      {/* Featured Writers & Founder Nominations */}
      {featuredWriters.length > 0 && (
        <section className="card">
          <h3 className="font-serif" style={{ margin: '0 0 12px' }}>Featured Voices & Nominations</h3>
          <div className="grid-3">
            {featuredWriters.map((w) => (
              <div key={w.userId} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <WriterAvatar user={w} size={46} onClick={() => onAuthorClick(w.userId)} />
                  <div style={{ minWidth: 0 }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                      <strong style={{ cursor: 'pointer' }} onClick={() => onAuthorClick(w.userId)}>
                        {w.displayName}
                      </strong>
                      <VerifiedBadge tier={w.verifiedBadgeTier} onGoldClick={onFounderBadgeClick} />
                    </div>
                    <div style={{ fontSize: '0.78rem', color: 'var(--gold)' }}>
                      {w.nominatedTitle || 'Featured ANGELRYN Poet'}
                    </div>
                  </div>
                </div>
                <p style={{ margin: 0, fontSize: '0.83rem', color: 'var(--text-secondary)' }}>
                  {w.bio || w.favoriteCategory}
                </p>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Featured Group Circles */}
      {featuredGroups.length > 0 && (
        <section className="card">
          <h3 className="font-serif" style={{ margin: '0 0 12px' }}>Featured Literary Circles</h3>
          <div className="grid-3">
            {featuredGroups.map((g) => (
              <div key={g.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                <strong>{g.groupName}</strong>
                <p style={{ margin: 0, fontSize: '0.82rem', color: 'var(--text-secondary)' }}>
                  {g.groupDescription || 'Collaborative poetry & reading circle'}
                </p>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                    {g.participantIds.length} members
                  </span>
                  {g.inviteCode && (
                    <button type="button" className="btn btn-outline" onClick={() => onJoinGroup(g.inviteCode!)}>
                      Join Circle
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Community Writers */}
      {filteredWriters.length > 0 && (
        <section className="card">
          <h3 className="font-serif" style={{ margin: '0 0 12px' }}>Community Writers on ANGELRYN</h3>
          <div className="grid-2">
            {filteredWriters.slice(0, 12).map((w) => {
              const isMe = currentUser?.userId === w.userId;
              const isFollowing = followingSet.has(w.userId);
              return (
                <div key={w.userId} className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', gap: 10, alignItems: 'center' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                    <WriterAvatar user={w} size={44} onClick={() => onAuthorClick(w.userId)} />
                    <div style={{ minWidth: 0 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                        <strong style={{ cursor: 'pointer' }} onClick={() => onAuthorClick(w.userId)}>
                          {w.displayName}
                        </strong>
                        <VerifiedBadge tier={w.verifiedBadgeTier} onGoldClick={onFounderBadgeClick} />
                      </div>
                      <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                        @{w.username} • {w.favoriteCategory} • {w.followersCount} followers
                      </div>
                    </div>
                  </div>
                  {currentUser && !isMe && (
                    <div style={{ display: 'flex', gap: 6 }}>
                      <button
                        type="button"
                        className={`pill ${isFollowing ? 'active' : ''}`}
                        onClick={() => onFollow(w, isFollowing)}
                      >
                        {isFollowing ? <UserCheck size={13} /> : <UserPlus size={13} />}
                      </button>
                      <button
                        type="button"
                        className="btn btn-outline"
                        style={{ minHeight: 34, padding: '4px 10px' }}
                        onClick={() => onMessageWriter(w)}
                        title="Send message"
                      >
                        <MessageCircle size={15} />
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Books Search Matches */}
      {filteredBooks.length > 0 && q && (
        <section className="card">
          <h3 className="font-serif" style={{ margin: '0 0 12px' }}>Matching Digital Books</h3>
          <div className="grid-3">
            {filteredBooks.slice(0, 6).map((b) => (
              <div key={b.id} className="card-compact" style={{ cursor: 'pointer' }} onClick={() => onOpenBook(b)}>
                <strong>{b.title}</strong>
                <div style={{ fontSize: '0.78rem', color: 'var(--lavender)' }}>by {b.authorName}</div>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Writers Discovery Directory & Poetry Around the Web */}
      <WritersDirectorySection />
      <PoetryAroundWebSection />
    </div>
  );
};
