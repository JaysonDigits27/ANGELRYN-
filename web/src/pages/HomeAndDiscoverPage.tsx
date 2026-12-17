import React, { useMemo, useRef, useState } from 'react';
import {
  BookOpen,
  Copy,
  Feather,
  Film,
  Image as ImageIcon,
  LogIn,
  Megaphone,
  MessageCircle,
  Palette,
  Plus,
  RefreshCw,
  Sparkles,
  UserCheck,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { GUEST_SHOWCASE_POSTS } from '../lib/curatedDirectories';
import { rankFeedPosts } from '../lib/feedRanking';
import {
  createGroupConversation,
} from '../services/messengerAndAdminService';
import {
  FOUNDER_NAME,
  FOUNDER_USERNAME,
  POST_TYPE_LABELS,
  isUserOnline,
  type AnnouncementItem,
  type Book,
  type Conversation,
  type LikedPostItem,
  type Post,
  type PostType,
  type UserProfile,
} from '../types/models';
import { PostCard } from '../components/PostCardAndComments';
import { PoetryAroundWebSection, VerifiedBadge, WriterAvatar, WritersDirectorySection } from '../components/SharedUi';
import type { NavRoute } from '../components/Layout';

const FOUNDER_SHOWCASE_PROFILE: UserProfile = {
  id: 'showcase_founder',
  userId: 'showcase_founder',
  username: FOUNDER_USERNAME,
  displayName: FOUNDER_NAME,
  bio: 'Founder & Publisher of ANGELRYN',
  favoriteCategory: 'Tagalog Poetry',
  avatarKey: 'sampaguita_gold',
  coverTheme: 'midnight_lavender',
  publicAccount: true,
  followersCount: 0,
  followingCount: 0,
  likesReceivedCount: 0,
  poemsCount: 0,
  booksCount: 0,
  points: 0,
  badges: ['FOUNDER_GOLD'],
  suspended: false,
  verifiedBadgeTier: 'GOLD',
};

export const HomePage: React.FC<{
  currentUser: UserProfile | null;
  posts: Post[];
  writers: UserProfile[];
  writersById: Record<string, UserProfile>;
  announcements: AnnouncementItem[];
  publicCommunities: Conversation[];
  likedMap: Record<string, LikedPostItem>;
  bookmarkSet: Set<string>;
  followingSet: Set<string>;
  friendSet: Set<string>;
  pendingFriendSet: Set<string>;
  onAddFriend: (target: UserProfile) => void;
  onJoinGroup: (code: string) => void;
  onOpenSignInModal: () => void;
  onNavigate: (r: NavRoute) => void;
  onOpenCompose: (type?: PostType) => void;
  onOpenComments: (p: Post) => void;
  onAuthorClick: (uid: string) => void;
  onFounderBadgeClick: () => void;
  onToast: (msg: string) => void;
}> = ({
  currentUser,
  posts,
  writers,
  writersById,
  announcements,
  publicCommunities,
  likedMap,
  bookmarkSet,
  followingSet,
  friendSet,
  pendingFriendSet,
  onAddFriend,
  onJoinGroup,
  onOpenSignInModal,
  onNavigate,
  onOpenCompose,
  onOpenComments,
  onAuthorClick,
  onFounderBadgeClick,
  onToast,
}) => {
  const [filterType, setFilterType] = useState<'ALL' | PostType>('ALL');
  const [refreshNonce, setRefreshNonce] = useState(0);
  const [seenSnapshot, setSeenSnapshot] = useState<Record<string, number>>({});
  const seenCountsRef = useRef<Record<string, number>>({});

  const onlineWriters = useMemo(
    () => writers.filter((w) => isUserOnline(w) || w.featured).slice(0, 14),
    [writers]
  );

  const suggestedFriends = useMemo(
    () =>
      writers
        .filter((w) => w.userId !== currentUser?.userId && !friendSet.has(w.userId))
        .slice(0, 8),
    [writers, currentUser?.userId, friendSet]
  );

  const isGuestShowcase = !currentUser && posts.length === 0;

  const displayedPosts = useMemo(() => {
    const source = isGuestShowcase ? GUEST_SHOWCASE_POSTS : posts;
    const base =
      filterType === 'ALL' ? source : source.filter((p) => p.postType === filterType);
    return rankFeedPosts(base, seenSnapshot, refreshNonce);
  }, [posts, isGuestShowcase, filterType, seenSnapshot, refreshNonce]);

  const handleRefreshFeed = () => {
    const nextCounts = { ...seenCountsRef.current };
    for (const p of displayedPosts.slice(0, 10)) {
      nextCounts[p.id] = (nextCounts[p.id] || 0) + 1;
    }
    seenCountsRef.current = nextCounts;
    setSeenSnapshot(nextCounts);
    setRefreshNonce((n) => n + 1);
    onToast('Feed refreshed with fresh & popular works!');
  };

  const getFriendStatus = (uid: string): 'NONE' | 'PENDING' | 'FRIENDS' => {
    if (friendSet.has(uid)) return 'FRIENDS';
    if (pendingFriendSet.has(uid)) return 'PENDING';
    return 'NONE';
  };

  const renderFriendCard = (w: UserProfile) => {
    const status = getFriendStatus(w.userId);
    return (
      <div
        key={w.userId}
        className="card-compact"
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 10,
          padding: '10px 12px',
        }}
      >
        <div
          style={{ display: 'flex', alignItems: 'center', gap: 9, minWidth: 0, cursor: 'pointer' }}
          onClick={() => onAuthorClick(w.userId)}
        >
          <WriterAvatar user={w} size={38} />
          <div style={{ minWidth: 0 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
              <strong style={{ fontSize: '0.84rem', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                {w.displayName}
              </strong>
              <VerifiedBadge tier={w.verifiedBadgeTier} onGoldClick={onFounderBadgeClick} />
            </div>
            <div style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
              @{w.username} • {w.favoriteCategory}
            </div>
          </div>
        </div>
        <button
          type="button"
          className={`pill ${status === 'PENDING' ? 'active' : ''}`}
          disabled={status !== 'NONE'}
          onClick={() => {
            if (!currentUser) {
              onOpenSignInModal();
              return;
            }
            onAddFriend(w);
          }}
        >
          <UserPlus size={12} />
          <span>{status === 'PENDING' ? 'Sent' : 'Add'}</span>
        </button>
      </div>
    );
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {/* Clean Welcoming Hero Banner */}
      <section
        className="card"
        style={{
          position: 'relative',
          overflow: 'hidden',
          padding: '24px 22px',
          background:
            'linear-gradient(125deg, rgba(15,30,61,0.92), rgba(45,28,82,0.86)), url(/images/img_hero_literary_banner.jpg) center/cover',
          borderColor: 'var(--border-strong)',
        }}
      >
        <div style={{ maxWidth: 680 }}>
          <span className="badge-tag badge-gold" style={{ marginBottom: 10 }}>
            🇵🇭 Gawang Pinoy • Synced with ANGELRYN Android
          </span>
          <h2 className="font-serif" style={{ margin: '0 0 8px', fontSize: 'clamp(1.45rem, 2.8vw, 2.1rem)' }}>
            Where Words Find Their Way.
          </h2>
          <p style={{ margin: '0 0 16px', color: 'var(--text-secondary)', lineHeight: 1.55, fontSize: '0.93rem' }}>
            Write poems, share photos and video stories, join literary communities, and connect with writers across mobile & web.
          </p>
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            {currentUser ? (
              <>
                <button type="button" className="btn btn-primary" onClick={() => onOpenCompose('POEM')}>
                  <Feather size={16} /> Write a Poem
                </button>
                <button type="button" className="btn btn-outline" onClick={() => onNavigate('quote_studio')}>
                  <Palette size={16} /> Quote Studio
                </button>
                <button type="button" className="btn btn-outline" onClick={() => onNavigate('books')}>
                  <BookOpen size={16} /> Bookshelf
                </button>
                <button type="button" className="btn btn-outline" onClick={() => onNavigate('discover')}>
                  <Users size={16} color="var(--gold)" /> Communities
                </button>
              </>
            ) : (
              <>
                <button type="button" className="btn btn-primary" onClick={() => onNavigate('quote_studio')}>
                  <Palette size={16} /> Try Quote Studio
                </button>
                <button type="button" className="btn btn-outline" onClick={() => onNavigate('poetry')}>
                  <Feather size={16} /> Browse Poetry
                </button>
                <button type="button" className="btn btn-gold" onClick={onOpenSignInModal}>
                  <LogIn size={16} /> Sign in with Google
                </button>
              </>
            )}
          </div>
        </div>
      </section>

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

      {/* 2-column Feed + Desktop Discovery Rail */}
      <div className="home-layout">
        <div className="home-feed-col">
          {/* Quick Post Composer Strip (Mobile-familiar convenience adapted cleanly for Web) */}
          <section className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <WriterAvatar user={currentUser || undefined} name={currentUser?.displayName || 'Guest'} size={40} showOnline={false} />
              <button
                type="button"
                onClick={() => (currentUser ? onOpenCompose('POEM') : onOpenSignInModal())}
                style={{
                  flex: 1,
                  textAlign: 'left',
                  padding: '10px 14px',
                  borderRadius: 999,
                  border: '1px solid var(--border-subtle)',
                  background: 'rgba(9, 19, 38, 0.72)',
                  color: 'var(--text-muted)',
                  cursor: 'pointer',
                  fontSize: '0.88rem',
                }}
              >
                {currentUser
                  ? `Share a poem, photo, video, or quote, ${currentUser.displayName.split(' ')[0]}...`
                  : 'Sign in with Google to publish poems, photos & videos...'}
              </button>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <button
                type="button"
                className="pill"
                onClick={() => (currentUser ? onOpenCompose('POEM') : onOpenSignInModal())}
              >
                <Feather size={13} color="var(--lavender)" /> Poem
              </button>
              <button
                type="button"
                className="pill"
                onClick={() => (currentUser ? onOpenCompose('THOUGHT') : onOpenSignInModal())}
              >
                <ImageIcon size={13} color="var(--emerald)" /> Photo
              </button>
              <button
                type="button"
                className="pill"
                onClick={() => (currentUser ? onOpenCompose('VIDEO') : onOpenSignInModal())}
              >
                <Film size={13} color="var(--rose)" /> Video
              </button>
              <button
                type="button"
                className="pill"
                onClick={() => (currentUser ? onOpenCompose('QUOTE_CARD') : onOpenSignInModal())}
              >
                <Sparkles size={13} color="var(--gold)" /> Quote Card
              </button>
            </div>
          </section>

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
                    style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6, minWidth: 70, cursor: 'pointer' }}
                  >
                    <WriterAvatar user={w} size={48} />
                    <span style={{ fontSize: '0.74rem', textAlign: 'center', color: 'var(--text-secondary)', maxWidth: 70, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                      {w.displayName.split(' ')[0]}
                    </span>
                  </div>
                ))}
              </div>
            </section>
          )}

          {/* Feed Filter Bar + Smart Refresh Mix */}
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
              onClick={handleRefreshFeed}
            >
              <RefreshCw size={15} /> Refresh Feed
            </button>
          </div>

          {isGuestShowcase && (
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8, padding: '2px 4px' }}>
              <span className="badge-tag badge-blue">
                <Sparkles size={12} /> Featured Literary Showcase • Try reading right on the web
              </span>
              <button
                type="button"
                className="btn btn-ghost"
                style={{ fontSize: '0.8rem', padding: '2px 8px', color: 'var(--gold)' }}
                onClick={onOpenSignInModal}
              >
                Sign in to sync live community posts →
              </button>
            </div>
          )}

          {/* Posts Feed + In-Feed Friend Discovery */}
          {displayedPosts.length === 0 ? (
            <div className="card" style={{ textAlign: 'center', padding: 32 }}>
              <Feather size={30} color="var(--lavender)" style={{ marginBottom: 10 }} />
              <h3 className="font-serif" style={{ margin: '0 0 6px' }}>
                No verses match this category yet
              </h3>
              <p style={{ margin: '0 0 14px', color: 'var(--text-muted)', fontSize: '0.9rem' }}>
                Switch back to All Feed or share your own piece with the community.
              </p>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => (currentUser ? onOpenCompose('POEM') : setFilterType('ALL'))}
              >
                {currentUser ? 'Write a Poem' : 'Show Featured Showcase'}
              </button>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              {displayedPosts.map((post, idx) => {
                const isShowcase = post.id.startsWith('showcase_');
                const author =
                  writersById[post.authorId] ||
                  (post.authorId === 'showcase_founder' ? FOUNDER_SHOWCASE_PROFILE : undefined);
                return (
                  <React.Fragment key={post.id}>
                    <PostCard
                      post={post}
                      author={author}
                      currentUser={currentUser}
                      myReaction={likedMap[post.id]?.reactionType}
                      isBookmarked={bookmarkSet.has(post.id)}
                      isFollowing={followingSet.has(post.authorId)}
                      friendStatus={getFriendStatus(post.authorId)}
                      onAddFriend={onAddFriend}
                      onOpenComments={(p) => {
                        if (isShowcase && !currentUser) {
                          onOpenSignInModal();
                        } else {
                          onOpenComments(p);
                        }
                      }}
                      onAuthorClick={(uid) => {
                        if (uid === 'showcase_founder') {
                          onFounderBadgeClick();
                        } else if (isShowcase && !currentUser) {
                          onOpenSignInModal();
                        } else {
                          onAuthorClick(uid);
                        }
                      }}
                      onFounderBadgeClick={onFounderBadgeClick}
                      onRequireSignIn={onOpenSignInModal}
                      onToast={onToast}
                    />

                    {/* In-Feed Friend Discovery Card after the 2nd post */}
                    {idx === 1 && suggestedFriends.length > 0 && (
                      <section className="card-compact infeed-mobile-only" style={{ borderColor: 'var(--border-strong)' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                          <strong style={{ color: 'var(--gold)', fontSize: '0.9rem' }}>
                            Writers & Friends You May Know
                          </strong>
                          <button type="button" className="btn btn-ghost" onClick={() => onNavigate('friends')}>
                            Friends Hub →
                          </button>
                        </div>
                        <div style={{ display: 'grid', gap: 8 }}>
                          {suggestedFriends.slice(0, 3).map(renderFriendCard)}
                        </div>
                      </section>
                    )}
                  </React.Fragment>
                );
              })}
            </div>
          )}

          <PoetryAroundWebSection compact />
        </div>

        {/* Desktop Sticky Right Rail: Friend Suggestions + Communities */}
        <aside className="home-rail">
          {suggestedFriends.length > 0 && (
            <section className="card-compact">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                <strong style={{ color: 'var(--gold)', fontSize: '0.9rem' }}>
                  People You May Know
                </strong>
                <button type="button" className="btn btn-ghost" style={{ padding: '2px 6px', fontSize: '0.76rem' }} onClick={() => onNavigate('friends')}>
                  See all
                </button>
              </div>
              <div style={{ display: 'grid', gap: 8 }}>
                {suggestedFriends.slice(0, 4).map(renderFriendCard)}
              </div>
            </section>
          )}

          <section className="card-compact">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <strong style={{ color: 'var(--lavender)', fontSize: '0.9rem' }}>
                Literary Communities
              </strong>
              <button
                type="button"
                className="btn btn-ghost"
                style={{ padding: '2px 6px', fontSize: '0.76rem' }}
                onClick={() => onNavigate('discover')}
              >
                Explore →
              </button>
            </div>
            {publicCommunities.length === 0 ? (
              <p style={{ margin: '0 0 10px', fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                Start a literary community and invite writers with a shareable link.
              </p>
            ) : (
              <div style={{ display: 'grid', gap: 8, marginBottom: 10 }}>
                {publicCommunities.slice(0, 3).map((g) => (
                  <div key={g.id} className="card-compact" style={{ padding: '9px 11px' }}>
                    <div style={{ fontWeight: 700, fontSize: '0.85rem' }}>{g.groupName || 'Literary Circle'}</div>
                    <div style={{ fontSize: '0.73rem', color: 'var(--text-muted)', marginBottom: 6 }}>
                      {g.participantIds.length} members
                    </div>
                    {g.inviteCode && (
                      <button
                        type="button"
                        className="btn btn-outline"
                        style={{ width: '100%', minHeight: 32, padding: '4px 10px', fontSize: '0.78rem' }}
                        onClick={() => (currentUser ? onJoinGroup(g.inviteCode!) : onOpenSignInModal())}
                      >
                        {currentUser && g.participantIds.includes(currentUser.userId) ? 'Open Circle' : 'Join Community'}
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
            <button
              type="button"
              className="btn btn-primary"
              style={{ width: '100%', minHeight: 36, fontSize: '0.82rem' }}
              onClick={() => (currentUser ? onNavigate('discover') : onOpenSignInModal())}
            >
              <Plus size={14} /> Create or Join Community
            </button>
          </section>
        </aside>
      </div>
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
  publicCommunities: Conversation[];
  followingSet: Set<string>;
  friendSet: Set<string>;
  pendingFriendSet: Set<string>;
  onFollow: (target: UserProfile, isFollowing: boolean) => void;
  onAddFriend: (target: UserProfile) => void;
  onMessageWriter: (target: UserProfile) => void;
  onAuthorClick: (uid: string) => void;
  onFounderBadgeClick: () => void;
  onOpenBook: (b: Book) => void;
  onJoinGroup: (code: string) => void;
  onCommunityCreated: (cid: string) => void;
  onToast: (msg: string) => void;
}> = ({
  searchQuery,
  currentUser,
  writers,
  posts,
  books,
  featuredGroups,
  publicCommunities,
  followingSet,
  friendSet,
  pendingFriendSet,
  onFollow,
  onAddFriend,
  onMessageWriter,
  onAuthorClick,
  onFounderBadgeClick,
  onOpenBook,
  onJoinGroup,
  onCommunityCreated,
  onToast,
}) => {
  const [createCommunityOpen, setCreateCommunityOpen] = useState(false);
  const [joinCodeInput, setJoinCodeInput] = useState('');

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

  const allCommunities = useMemo(() => {
    const map = new Map<string, Conversation>();
    for (const g of featuredGroups) map.set(g.id, g);
    for (const g of publicCommunities) if (!map.has(g.id)) map.set(g.id, g);
    return Array.from(map.values()).filter(
      (g) =>
        !q ||
        (g.groupName || '').toLowerCase().includes(q) ||
        (g.groupDescription || '').toLowerCase().includes(q)
    );
  }, [featuredGroups, publicCommunities, q]);

  const copyCommunityInviteLink = (g: Conversation) => {
    if (!g.inviteCode) return;
    const link = `${window.location.origin}/?join=${g.inviteCode}`;
    navigator.clipboard?.writeText(link);
    onToast(`Invite link copied for "${g.groupName}"!`);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 className="font-serif" style={{ margin: '0 0 6px' }}>Discover Poets, Communities & Web Archives</h2>
          <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: '0.92rem' }}>
            {q
              ? `Showing matches for "${searchQuery}" (${filteredWriters.length} writers, ${filteredPosts.length} posts, ${filteredBooks.length} books).`
              : 'Create or join literary communities, connect with friends, and explore curated collections.'}
          </p>
        </div>
        {currentUser && (
          <button type="button" className="btn btn-primary" onClick={() => setCreateCommunityOpen(true)}>
            <Plus size={16} /> Create Community
          </button>
        )}
      </div>

      {/* Communities Directory & Invite Code Bar */}
      <section className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10, marginBottom: 14 }}>
          <div>
            <h3 className="font-serif" style={{ margin: 0 }}>Communities & Literary Circles</h3>
            <p style={{ margin: '2px 0 0', fontSize: '0.84rem', color: 'var(--text-muted)' }}>
              Share invite links (?join=CODE) to grow your writing circle or join existing groups.
            </p>
          </div>
          {currentUser && (
            <form
              style={{ display: 'flex', gap: 6 }}
              onSubmit={(e) => {
                e.preventDefault();
                if (!joinCodeInput.trim()) return;
                const clean = joinCodeInput.trim().replace(/.*join=/i, '').trim();
                onJoinGroup(clean);
                setJoinCodeInput('');
              }}
            >
              <input
                className="input"
                style={{ width: 170, padding: '7px 10px', fontSize: '0.82rem' }}
                value={joinCodeInput}
                onChange={(e) => setJoinCodeInput(e.target.value)}
                placeholder="Paste invite code..."
              />
              <button type="submit" className="btn btn-outline" style={{ minHeight: 36 }}>
                Join
              </button>
            </form>
          )}
        </div>

        {allCommunities.length === 0 ? (
          <p style={{ margin: 0, color: 'var(--text-muted)', fontSize: '0.88rem' }}>
            No public communities yet. Click "+ Create Community" above to launch the first circle!
          </p>
        ) : (
          <div className="grid-3">
            {allCommunities.map((g) => {
              const isMember = currentUser ? g.participantIds.includes(currentUser.userId) : false;
              return (
                <div key={g.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
                    <strong>{g.groupName}</strong>
                    {g.featuredGroup && <span className="badge-tag badge-gold">★ Featured</span>}
                  </div>
                  <p style={{ margin: 0, fontSize: '0.82rem', color: 'var(--text-secondary)', flex: 1 }}>
                    {g.groupDescription || 'Collaborative poetry & reading circle'}
                  </p>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                    <span style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                      {g.participantIds.length} members
                    </span>
                    <div style={{ display: 'flex', gap: 6 }}>
                      {g.inviteCode && (
                        <button
                          type="button"
                          className="btn btn-ghost"
                          style={{ padding: '4px 8px', minHeight: 32, fontSize: '0.76rem' }}
                          onClick={() => copyCommunityInviteLink(g)}
                          title="Copy community invite link"
                        >
                          <Copy size={13} /> Invite
                        </button>
                      )}
                      {g.inviteCode && currentUser && (
                        <button
                          type="button"
                          className={`btn ${isMember ? 'btn-primary' : 'btn-outline'}`}
                          style={{ minHeight: 32, padding: '4px 10px', fontSize: '0.78rem' }}
                          onClick={() => onJoinGroup(g.inviteCode!)}
                        >
                          {isMember ? 'Open' : 'Join Circle'}
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>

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

      {/* Community Writers */}
      {filteredWriters.length > 0 && (
        <section className="card">
          <h3 className="font-serif" style={{ margin: '0 0 12px' }}>Community Writers on ANGELRYN</h3>
          <div className="grid-2">
            {filteredWriters.slice(0, 14).map((w) => {
              const isMe = currentUser?.userId === w.userId;
              const isFollowing = followingSet.has(w.userId);
              const isFriend = friendSet.has(w.userId);
              const isPending = pendingFriendSet.has(w.userId);
              return (
                <div key={w.userId} className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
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
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {!isFriend && (
                        <button
                          type="button"
                          className={`pill ${isPending ? 'active' : ''}`}
                          disabled={isPending}
                          onClick={() => onAddFriend(w)}
                        >
                          <UserPlus size={12} /> {isPending ? 'Sent' : 'Add Friend'}
                        </button>
                      )}
                      <button
                        type="button"
                        className={`pill ${isFollowing ? 'active' : ''}`}
                        onClick={() => onFollow(w, isFollowing)}
                      >
                        {isFollowing ? <UserCheck size={13} /> : <UserPlus size={13} />}
                        {isFollowing ? 'Following' : 'Follow'}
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

      <WritersDirectorySection />
      <PoetryAroundWebSection />

      {createCommunityOpen && currentUser && (
        <CreateCommunityModal
          currentUser={currentUser}
          writers={writers}
          onClose={() => setCreateCommunityOpen(false)}
          onCreated={(cid) => {
            setCreateCommunityOpen(false);
            onCommunityCreated(cid);
          }}
        />
      )}
    </div>
  );
};

const CreateCommunityModal: React.FC<{
  currentUser: UserProfile;
  writers: UserProfile[];
  onClose: () => void;
  onCreated: (cid: string) => void;
}> = ({ currentUser, writers, onClose, onCreated }) => {
  const [name, setName] = useState('');
  const [desc, setDesc] = useState('');
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    setBusy(true);
    try {
      const members = writers.filter((w) => selectedIds.includes(w.userId));
      const cid = await createGroupConversation(currentUser, name, desc, members);
      onCreated(cid);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" style={{ maxWidth: 480 }} onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 className="font-serif" style={{ margin: 0 }}>Create Literary Community</h3>
          <button type="button" className="btn btn-ghost" onClick={onClose}><X size={18} /></button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 10 }}>
          <input
            className="input"
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Community Name (e.g. Manila Poetry Circle)"
            required
          />
          <textarea
            className="textarea"
            rows={2}
            value={desc}
            onChange={(e) => setDesc(e.target.value)}
            placeholder="Describe your community & invite fellow poets..."
          />
          <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
            Invite Friends & Writers (optional — an invite link is also generated automatically)
          </div>
          <div style={{ display: 'grid', gap: 6, maxHeight: 200, overflowY: 'auto' }}>
            {writers
              .filter((w) => w.userId !== currentUser.userId)
              .map((w) => {
                const picked = selectedIds.includes(w.userId);
                return (
                  <button
                    key={w.userId}
                    type="button"
                    className={`pill ${picked ? 'active' : ''}`}
                    style={{ justifyContent: 'space-between' }}
                    onClick={() =>
                      setSelectedIds((prev) =>
                        picked ? prev.filter((id) => id !== w.userId) : [...prev, w.userId]
                      )
                    }
                  >
                    <span>{w.displayName} (@{w.username})</span>
                    <span>{picked ? '✓ Invited' : '+ Invite'}</span>
                  </button>
                );
              })}
          </div>
          <button type="submit" className="btn btn-primary" disabled={busy}>
            <Plus size={16} /> {busy ? 'Creating...' : 'Launch Community & Invite'}
          </button>
        </form>
      </div>
    </div>
  );
};
