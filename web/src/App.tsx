import { useEffect, useMemo, useState } from 'react';
import { onAuthStateChanged, type User } from 'firebase/auth';
import { auth, isFirebaseConfigured, signInWithGoogle } from './lib/firebase';
import {
  ensureSignedInProfile,
  pingPresence,
  subscribeAnnouncements,
  subscribeBookmarks,
  subscribeChallenges,
  subscribeCurrentProfile,
  subscribeFollows,
  subscribeFriendRequests,
  subscribeFriendships,
  subscribeLikedPosts,
  subscribeLiveRooms,
  subscribeMyPosts,
  subscribeNotifications,
  subscribePrivateAccount,
  subscribePublicBooks,
  subscribePublicPosts,
  subscribePublicUsers,
  subscribeReadingLists,
  toggleFollowWriter,
} from './services/socialAndBooksService';
import {
  joinGroupByInviteCode,
  openOrCreateDirectConversation,
  subscribeAnonymousInbox,
  subscribeConversations,
  subscribeFeaturedGroups,
  subscribeFounderModerationData,
  subscribeHelpTickets,
  subscribeMyVerificationRequests,
  subscribePaymentConfig,
} from './services/messengerAndAdminService';
import {
  isFounderAdminEmail,
  type AnonSafetyAudit,
  type AnnouncementItem,
  type AnonymousMessage,
  type Book,
  type BookmarkItem,
  type Challenge,
  type Conversation,
  type FollowRecord,
  type FriendRequest,
  type Friendship,
  type HelpTicket,
  type LikedPostItem,
  type LiveRoom,
  type NotificationItem,
  type PaymentConfig,
  type Post,
  type PostType,
  type PrivateAccount,
  type ReadingProgress,
  type ReportItem,
  type UserProfile,
  type VerificationRequest,
} from './types/models';
import { Layout, type NavRoute } from './components/Layout';
import { FounderProfileModal } from './components/SharedUi';
import { CommentsModal, ComposePostModal } from './components/PostCardAndComments';
import { DiscoverPage, HomePage } from './pages/HomeAndDiscoverPage';
import { BookshelfPage, PoetryPage } from './pages/PoetryAndBooksPage';
import { MessengerPage } from './pages/MessengerPage';
import { NotificationsPage, ProfilePage } from './pages/NotificationsAndProfilePage';
import {
  AngelAiAndQuizPage,
  ChallengesPage,
  FounderControlPanelPage,
  FriendsPage,
  LivePkPage,
  NglWhispersPage,
  QuoteStudioPage,
  VerificationAndHelpPage,
  VideoHubPage,
} from './pages/StudioAndAdminPages';

export function App() {
  const [authUser, setAuthUser] = useState<User | null>(null);
  const [currentUser, setCurrentUser] = useState<UserProfile | null>(null);
  const [privateAcc, setPrivateAcc] = useState<PrivateAccount | null>(null);

  const [route, setRoute] = useState<NavRoute>('home');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedProfileUid, setSelectedProfileUid] = useState<string | null>(null);
  const [selectedBook, setSelectedBook] = useState<Book | null>(null);
  const [selectedConvId, setSelectedConvId] = useState<string | null>(null);
  const [commentsState, setCommentsState] = useState<{ post: Post; highlightId?: string | null } | null>(null);
  const [composeState, setComposeState] = useState<{ type?: PostType; challengeId?: string } | null>(null);
  const [founderCardOpen, setFounderCardOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  const [writers, setWriters] = useState<UserProfile[]>([]);
  const [publicPosts, setPublicPosts] = useState<Post[]>([]);
  const [myPosts, setMyPosts] = useState<Post[]>([]);
  const [books, setBooks] = useState<Book[]>([]);
  const [readingLists, setReadingLists] = useState<ReadingProgress[]>([]);
  const [challenges, setChallenges] = useState<Challenge[]>([]);
  const [announcements, setAnnouncements] = useState<AnnouncementItem[]>([]);
  const [likedPosts, setLikedPosts] = useState<LikedPostItem[]>([]);
  const [bookmarks, setBookmarks] = useState<BookmarkItem[]>([]);
  const [follows, setFollows] = useState<FollowRecord[]>([]);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [featuredGroups, setFeaturedGroups] = useState<Conversation[]>([]);
  const [friendships, setFriendships] = useState<Friendship[]>([]);
  const [incomingReq, setIncomingReq] = useState<FriendRequest[]>([]);
  const [outgoingReq, setOutgoingReq] = useState<FriendRequest[]>([]);
  const [nglInbox, setNglInbox] = useState<AnonymousMessage[]>([]);
  const [paymentConfig, setPaymentConfig] = useState<PaymentConfig | null>(null);
  const [myVerifications, setMyVerifications] = useState<VerificationRequest[]>([]);
  const [helpTickets, setHelpTickets] = useState<HelpTicket[]>([]);
  const [liveRooms, setLiveRooms] = useState<LiveRoom[]>([]);

  const [adminReports, setAdminReports] = useState<ReportItem[]>([]);
  const [adminVerifs, setAdminVerifs] = useState<VerificationRequest[]>([]);
  const [adminAudits, setAdminAudits] = useState<AnonSafetyAudit[]>([]);

  const isAdmin = isFounderAdminEmail(authUser?.email);

  const showToast = (msg: string) => {
    setToast(msg);
  };

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 3500);
    return () => clearTimeout(t);
  }, [toast]);

  // Auth listener
  useEffect(() => {
    if (!auth) return;
    return onAuthStateChanged(auth, async (u) => {
      setAuthUser(u);
      if (u) {
        try {
          await ensureSignedInProfile(u);
        } catch (err: unknown) {
          showToast((err as Error).message);
        }
      } else {
        setCurrentUser(null);
      }
    });
  }, []);

  // Live Firestore subscriptions while signed in
  useEffect(() => {
    if (!authUser) {
      setWriters([]);
      setPublicPosts([]);
      setMyPosts([]);
      setBooks([]);
      setConversations([]);
      setNotifications([]);
      return;
    }
    const uid = authUser.uid;
    const unsubs = [
      subscribeCurrentProfile(uid, setCurrentUser),
      subscribePrivateAccount(uid, setPrivateAcc),
      subscribePublicUsers(isAdmin, setWriters),
      subscribePublicPosts(uid, isAdmin, setPublicPosts),
      subscribeMyPosts(uid, setMyPosts),
      subscribePublicBooks(setBooks),
      subscribeReadingLists(uid, setReadingLists),
      subscribeChallenges(setChallenges),
      subscribeAnnouncements(setAnnouncements),
      subscribeLikedPosts(uid, setLikedPosts),
      subscribeBookmarks(uid, setBookmarks),
      subscribeFollows(uid, setFollows),
      subscribeNotifications(uid, setNotifications),
      subscribeConversations(uid, setConversations),
      subscribeFeaturedGroups(setFeaturedGroups),
      subscribeFriendships(uid, setFriendships),
      subscribeFriendRequests(uid, (inc, out) => {
        setIncomingReq(inc);
        setOutgoingReq(out);
      }),
      subscribeAnonymousInbox(uid, setNglInbox),
      subscribePaymentConfig(setPaymentConfig),
      subscribeMyVerificationRequests(uid, setMyVerifications),
      subscribeHelpTickets(uid, isAdmin, setHelpTickets),
      subscribeLiveRooms(setLiveRooms),
      subscribeFounderModerationData(isAdmin, (d) => {
        setAdminReports(d.reports);
        setAdminVerifs(d.verifications);
        setAdminAudits(d.audits);
      }),
    ];

    const hb = setInterval(() => {
      pingPresence(uid, true).catch(() => undefined);
    }, 120_000);

    return () => {
      clearInterval(hb);
      unsubs.forEach((fn) => fn());
    };
  }, [authUser?.uid, isAdmin]);

  const writersById = useMemo(() => {
    const map: Record<string, UserProfile> = {};
    for (const w of writers) map[w.userId] = w;
    if (currentUser) map[currentUser.userId] = currentUser;
    return map;
  }, [writers, currentUser]);

  const blockedSet = useMemo(
    () => new Set(privateAcc?.blockedUserIds || []),
    [privateAcc]
  );

  const mergedPosts = useMemo(() => {
    const map = new Map<string, Post>();
    for (const p of myPosts) map.set(p.id, p);
    for (const p of publicPosts) if (!map.has(p.id)) map.set(p.id, p);
    return Array.from(map.values())
      .filter((p) => !blockedSet.has(p.authorId))
      .sort((a, b) => {
        if (a.featured !== b.featured) return a.featured ? -1 : 1;
        return (b.createdAt?.toDate().getTime() ?? 0) - (a.createdAt?.toDate().getTime() ?? 0);
      });
  }, [publicPosts, myPosts, blockedSet]);

  const likedMap = useMemo(() => {
    const m: Record<string, LikedPostItem> = {};
    for (const l of likedPosts) m[l.postId] = l;
    return m;
  }, [likedPosts]);

  const bookmarkSet = useMemo(
    () => new Set(bookmarks.map((b) => b.postId)),
    [bookmarks]
  );

  const followingSet = useMemo(
    () => new Set(follows.map((f) => f.targetUserId)),
    [follows]
  );

  const unreadMessagesCount = useMemo(
    () =>
      currentUser
        ? conversations.filter((c) => (c.unreadBy || []).includes(currentUser.userId)).length
        : 0,
    [conversations, currentUser]
  );

  const unreadNotificationsCount = useMemo(
    () => notifications.filter((n) => !n.readStatus).length,
    [notifications]
  );

  const founderHelpUnreadCount = useMemo(
    () => (isAdmin ? helpTickets.filter((h) => h.unreadByFounder).length : 0),
    [isAdmin, helpTickets]
  );

  const handleOpenProfile = (uid: string) => {
    setSelectedProfileUid(uid);
    setRoute('profile');
  };

  const handleMessageWriter = async (target: UserProfile) => {
    if (!currentUser) {
      showToast('Sign in with Google to message writers.');
      return;
    }
    const cid = await openOrCreateDirectConversation(currentUser, target);
    setSelectedConvId(cid);
    setRoute('messenger');
  };

  const handleNotificationClick = (n: NotificationItem) => {
    if (n.type === 'LIKE' || n.type === 'COMMENT' || n.type === 'REPLY') {
      const post = mergedPosts.find((p) => p.id === n.targetId);
      if (post) {
        setCommentsState({ post, highlightId: n.secondaryTargetId || null });
      } else {
        setRoute('home');
      }
      return;
    }
    if (n.type === 'FOLLOW' || n.type === 'FRIEND_REQUEST' || n.type === 'FRIEND_ACCEPT') {
      handleOpenProfile(n.targetId || n.actorId);
      return;
    }
    if (n.type === 'MESSAGE' || n.type === 'GROUP_INVITE' || n.type === 'GROUP_EVENT' || n.type === 'POEM_PERMISSION') {
      if (n.targetId) setSelectedConvId(n.targetId);
      setRoute('messenger');
      return;
    }
    if (n.type === 'BOOK_REVIEW') {
      const book = books.find((b) => b.id === n.targetId);
      if (book) setSelectedBook(book);
      setRoute('books');
      return;
    }
    if (n.type === 'ANONYMOUS_MESSAGE') {
      setRoute('ngl');
      return;
    }
    if (n.type === 'HELP_SUPPORT') {
      setRoute(isAdmin ? 'founder_panel' : 'help');
      return;
    }
    if (n.type === 'VERIFICATION') {
      setRoute('verify');
      return;
    }
    setRoute('home');
  };

  const handleSignIn = async () => {
    try {
      await signInWithGoogle();
    } catch (err: unknown) {
      showToast((err as Error).message);
    }
  };

  const activeProfileUser = selectedProfileUid ? writersById[selectedProfileUid] || null : currentUser;

  return (
    <Layout
      route={route}
      onNavigate={setRoute}
      currentUser={currentUser}
      isAdmin={isAdmin}
      isFirebaseConfigured={isFirebaseConfigured}
      unreadMessagesCount={unreadMessagesCount}
      unreadNotificationsCount={unreadNotificationsCount}
      founderHelpUnreadCount={founderHelpUnreadCount}
      searchQuery={searchQuery}
      onSearchChange={setSearchQuery}
      onSignIn={handleSignIn}
      onOpenCompose={() => setComposeState({ type: 'POEM' })}
      onOpenProfileSelf={() => {
        setSelectedProfileUid(currentUser?.userId || null);
        setRoute('profile');
      }}
    >
      {route === 'home' && (
        <HomePage
          currentUser={currentUser}
          isFirebaseConfigured={isFirebaseConfigured}
          posts={mergedPosts.filter((p) => p.visibility === 'PUBLIC' || p.authorId === currentUser?.userId)}
          writers={writers}
          writersById={writersById}
          announcements={announcements}
          likedMap={likedMap}
          bookmarkSet={bookmarkSet}
          followingSet={followingSet}
          onSignIn={handleSignIn}
          onNavigate={setRoute}
          onOpenCompose={(t) => setComposeState({ type: t || 'POEM' })}
          onOpenComments={(p) => setCommentsState({ post: p })}
          onAuthorClick={handleOpenProfile}
          onFounderBadgeClick={() => setFounderCardOpen(true)}
          onToast={showToast}
        />
      )}

      {route === 'discover' && (
        <DiscoverPage
          searchQuery={searchQuery}
          currentUser={currentUser}
          writers={writers}
          posts={mergedPosts}
          books={books}
          featuredGroups={featuredGroups}
          followingSet={followingSet}
          onFollow={(t, f) => currentUser && toggleFollowWriter(currentUser, t, f)}
          onMessageWriter={handleMessageWriter}
          onAuthorClick={handleOpenProfile}
          onFounderBadgeClick={() => setFounderCardOpen(true)}
          onOpenBook={(b) => {
            setSelectedBook(b);
            setRoute('books');
          }}
          onJoinGroup={async (code) => {
            if (!currentUser) return;
            const cid = await joinGroupByInviteCode(currentUser, code);
            setSelectedConvId(cid);
            setRoute('messenger');
            showToast('Joined group circle!');
          }}
        />
      )}

      {route === 'poetry' && (
        <PoetryPage
          posts={mergedPosts}
          onOpenComposePoem={() => {
            if (!currentUser) showToast('Sign in to publish poems.');
            else setComposeState({ type: 'POEM' });
          }}
          onAuthorClick={handleOpenProfile}
        />
      )}

      {route === 'books' && (
        <BookshelfPage
          currentUser={currentUser}
          books={books}
          readingLists={readingLists}
          selectedBook={selectedBook}
          onSelectBook={setSelectedBook}
          onAuthorClick={handleOpenProfile}
          onToast={showToast}
        />
      )}

      {route === 'videos' && (
        <VideoHubPage
          posts={mergedPosts}
          onOpenComposeVideo={() => {
            if (!currentUser) showToast('Sign in to post videos.');
            else setComposeState({ type: 'VIDEO' });
          }}
          onAuthorClick={handleOpenProfile}
        />
      )}

      {route === 'challenges' && (
        <ChallengesPage
          currentUser={currentUser}
          challenges={challenges}
          onSubmitChallengeEntry={(cid) => {
            if (!currentUser) showToast('Sign in to enter challenges.');
            else setComposeState({ type: 'CHALLENGE_ENTRY', challengeId: cid });
          }}
          onToast={showToast}
        />
      )}

      {route === 'messenger' && (
        <MessengerPage
          currentUser={currentUser}
          writers={writers}
          writersById={writersById}
          conversations={conversations}
          selectedConversationId={selectedConvId}
          onSelectConversation={setSelectedConvId}
          onOpenFullProfile={handleOpenProfile}
          onFounderBadgeClick={() => setFounderCardOpen(true)}
          onToast={showToast}
        />
      )}

      {route === 'notifications' && (
        <NotificationsPage
          currentUser={currentUser}
          notifications={notifications}
          onNotificationClick={handleNotificationClick}
          onToast={showToast}
        />
      )}

      {route === 'profile' && (
        <ProfilePage
          profileUser={activeProfileUser}
          currentUser={currentUser}
          isAdmin={isAdmin}
          posts={mergedPosts}
          bookmarks={bookmarks}
          followingSet={followingSet}
          friendships={friendships}
          outgoingRequests={outgoingReq}
          incomingRequests={incomingReq}
          onNavigate={setRoute}
          onMessageWriter={handleMessageWriter}
          onOpenComments={(p) => setCommentsState({ post: p })}
          onAuthorClick={handleOpenProfile}
          onFounderBadgeClick={() => setFounderCardOpen(true)}
          onToast={showToast}
        />
      )}

      {route === 'quote_studio' && <QuoteStudioPage currentUser={currentUser} onToast={showToast} />}
      {route === 'angel_ai' && <AngelAiAndQuizPage onToast={showToast} />}
      {route === 'live' && <LivePkPage currentUser={currentUser} rooms={liveRooms} onToast={showToast} />}
      {route === 'friends' && (
        <FriendsPage
          currentUser={currentUser}
          writersById={writersById}
          friendships={friendships}
          incoming={incomingReq}
          onAuthorClick={handleOpenProfile}
          onToast={showToast}
        />
      )}
      {route === 'ngl' && (
        <NglWhispersPage currentUser={currentUser} writers={writers} inbox={nglInbox} onToast={showToast} />
      )}
      {(route === 'verify' || route === 'help') && (
        <VerificationAndHelpPage
          mode={route}
          currentUser={currentUser}
          paymentConfig={paymentConfig}
          myVerifications={myVerifications}
          helpTickets={helpTickets}
          onToast={showToast}
        />
      )}
      {route === 'founder_panel' && isAdmin && currentUser && (
        <FounderControlPanelPage
          currentUser={currentUser}
          writers={writers}
          posts={mergedPosts}
          books={books}
          reports={adminReports}
          verifications={adminVerifs}
          audits={adminAudits}
          helpTickets={helpTickets}
          onToast={showToast}
        />
      )}

      {/* Modals */}
      {commentsState && (
        <CommentsModal
          post={commentsState.post}
          currentUser={currentUser}
          highlightCommentId={commentsState.highlightId}
          onClose={() => setCommentsState(null)}
          onAuthorClick={(uid) => {
            setCommentsState(null);
            handleOpenProfile(uid);
          }}
        />
      )}

      {composeState && currentUser && (
        <ComposePostModal
          currentUser={currentUser}
          defaultType={composeState.type}
          challengeId={composeState.challengeId}
          onClose={() => setComposeState(null)}
          onToast={showToast}
        />
      )}

      {founderCardOpen && <FounderProfileModal onClose={() => setFounderCardOpen(false)} />}

      {/* Toast */}
      {toast && (
        <div
          role="status"
          style={{
            position: 'fixed',
            bottom: 82,
            right: 20,
            zIndex: 100,
            background: '#172a54',
            color: 'var(--text-primary)',
            border: '1px solid var(--gold)',
            padding: '10px 16px',
            borderRadius: 12,
            boxShadow: 'var(--shadow-soft)',
            fontSize: '0.88rem',
            fontWeight: 600,
          }}
        >
          {toast}
        </div>
      )}
    </Layout>
  );
}

export default App;
