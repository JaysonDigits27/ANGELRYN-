import { useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, type User } from 'firebase/auth';
import { Users, X } from 'lucide-react';
import {
  auth,
  handlePendingAuthRedirect,
  isFirebaseConfigured,
  signInWithGoogle,
} from './lib/firebase';
import {
  ensureSignedInProfile,
  fetchBookById,
  fetchPostById,
  fetchUserProfileById,
  markNotificationRead,
  pingPresence,
  sendFriendRequest,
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
  fetchCommunityByInviteCode,
  fetchConversationById,
  joinGroupByInviteCode,
  openOrCreateDirectConversation,
  subscribeAnonymousInbox,
  subscribeConversations,
  subscribeFeaturedGroups,
  subscribeFounderModerationData,
  subscribeHelpTickets,
  subscribeMyVerificationRequests,
  subscribePaymentConfig,
  subscribePublicCommunities,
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
import { AuthWelcomeModal, FounderProfileModal, GetAppModal, WriterAvatar } from './components/SharedUi';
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
  const [extraWritersById, setExtraWritersById] = useState<Record<string, UserProfile>>({});
  const [selectedBook, setSelectedBook] = useState<Book | null>(null);
  const [selectedConvId, setSelectedConvId] = useState<string | null>(null);
  const [highlightedWhisperId, setHighlightedWhisperId] = useState<string | null>(null);
  const [commentsState, setCommentsState] = useState<{ post: Post; highlightId?: string | null } | null>(null);
  const [composeState, setComposeState] = useState<{ type?: PostType; challengeId?: string } | null>(null);
  const [founderCardOpen, setFounderCardOpen] = useState(false);
  const [signInModalOpen, setSignInModalOpen] = useState(false);
  const [getAppModalOpen, setGetAppModalOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [syncError, setSyncError] = useState<string | null>(null);
  const [syncRetryNonce, setSyncRetryNonce] = useState(0);

  const [pendingJoinCode, setPendingJoinCode] = useState<string | null>(() => {
    const params = new URLSearchParams(window.location.search);
    return params.get('join')?.trim().toUpperCase() || null;
  });
  const [invitePreviewGroup, setInvitePreviewGroup] = useState<Conversation | null>(null);
  const [livePopupNotif, setLivePopupNotif] = useState<NotificationItem | null>(null);
  const notifInitializedRef = useRef(false);
  const seenNotifIdsRef = useRef<Set<string>>(new Set());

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
  const [publicCommunities, setPublicCommunities] = useState<Conversation[]>([]);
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

  const isAdmin = isFounderAdminEmail(authUser?.email) && Boolean(authUser?.emailVerified);

  const showToast = (msg: string) => {
    setToast(msg);
  };

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 3500);
    return () => clearTimeout(t);
  }, [toast]);

  // Auth listener + redirect completion
  useEffect(() => {
    if (!auth) return;
    let active = true;
    handlePendingAuthRedirect()
      .then((redirectUser) => {
        if (active && redirectUser) {
          showToast('Signed in with Google!');
        }
      })
      .catch((err: unknown) => {
        if (active) showToast((err as Error).message);
      });

    return onAuthStateChanged(auth, async (u) => {
      if (!active) return;
      setAuthUser(u);
      setSyncError(null);
      if (u) {
        try {
          const profile = await ensureSignedInProfile(u);
          if (active && profile) {
            setCurrentUser(profile);
          }
        } catch (err: unknown) {
          const msg = (err as Error).message || 'Could not sync your profile with Firestore.';
          if (active) {
            setSyncError(msg);
            showToast(msg);
          }
        }
      } else {
        setCurrentUser(null);
        notifInitializedRef.current = false;
        seenNotifIdsRef.current = new Set();
      }
    });
  }, []);

  // Re-attempt profile sync manually when requested
  useEffect(() => {
    if (!authUser || syncRetryNonce === 0) return;
    let active = true;
    setSyncError(null);
    ensureSignedInProfile(authUser)
      .then((profile) => {
        if (active && profile) {
          setCurrentUser(profile);
          showToast('ANGELRYN live sync reconnected.');
        }
      })
      .catch((err: unknown) => {
        if (active) setSyncError((err as Error).message || 'Sync retry failed.');
      });
    return () => {
      active = false;
    };
  }, [authUser, syncRetryNonce]);

  // Live Firestore subscriptions while signed in
  useEffect(() => {
    if (!authUser) {
      setWriters([]);
      setPublicPosts([]);
      setMyPosts([]);
      setBooks([]);
      setConversations([]);
      setFeaturedGroups([]);
      setPublicCommunities([]);
      setNotifications([]);
      return;
    }
    const uid = authUser.uid;
    const handleSyncErr = (err: Error) => {
      setSyncError(err.message || 'Live Firestore sync interrupted.');
    };
    const unsubs = [
      subscribeCurrentProfile(uid, setCurrentUser, handleSyncErr),
      subscribePrivateAccount(uid, setPrivateAcc),
      subscribePublicUsers(isAdmin, setWriters, handleSyncErr),
      subscribePublicPosts(uid, isAdmin, setPublicPosts, handleSyncErr),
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
      subscribePublicCommunities(setPublicCommunities),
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
  }, [authUser?.uid, isAdmin, syncRetryNonce]);

  // Resolve deep-linked ?join=CODE community invitation
  useEffect(() => {
    if (!pendingJoinCode || !authUser) {
      setInvitePreviewGroup(null);
      return;
    }
    let cancelled = false;
    fetchCommunityByInviteCode(pendingJoinCode)
      .then((group) => {
        if (cancelled) return;
        if (group) {
          setInvitePreviewGroup(group);
        } else {
          showToast(`No community found for invite code "${pendingJoinCode}".`);
          setPendingJoinCode(null);
        }
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [pendingJoinCode, authUser]);

  // Live floating notification pop-up for newly arrived unread alerts
  useEffect(() => {
    if (!currentUser) return;
    if (!notifInitializedRef.current) {
      seenNotifIdsRef.current = new Set(notifications.map((n) => n.id));
      notifInitializedRef.current = true;
      return;
    }
    const freshUnread = notifications.find(
      (n) => !n.readStatus && !seenNotifIdsRef.current.has(n.id)
    );
    for (const n of notifications) seenNotifIdsRef.current.add(n.id);
    if (freshUnread) {
      setLivePopupNotif(freshUnread);
    }
  }, [notifications, currentUser]);

  useEffect(() => {
    if (!livePopupNotif) return;
    const timer = setTimeout(() => setLivePopupNotif(null), 6500);
    return () => clearTimeout(timer);
  }, [livePopupNotif]);

  const writersById = useMemo(() => {
    const map: Record<string, UserProfile> = { ...extraWritersById };
    for (const w of writers) map[w.userId] = w;
    if (currentUser) map[currentUser.userId] = currentUser;
    return map;
  }, [writers, extraWritersById, currentUser]);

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

  const friendSet = useMemo(() => {
    const s = new Set<string>();
    if (!currentUser) return s;
    for (const f of friendships) {
      for (const uid of f.userIds) {
        if (uid !== currentUser.userId) s.add(uid);
      }
    }
    return s;
  }, [friendships, currentUser]);

  const pendingFriendSet = useMemo(
    () => new Set(outgoingReq.map((r) => r.toUserId)),
    [outgoingReq]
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

  const handleAddFriend = async (target: UserProfile) => {
    if (!currentUser) {
      setSignInModalOpen(true);
      return;
    }
    if (target.userId === currentUser.userId) return;
    if (friendSet.has(target.userId)) {
      showToast(`You and ${target.displayName} are already friends.`);
      return;
    }
    if (pendingFriendSet.has(target.userId)) {
      showToast(`Friend request already sent to ${target.displayName}.`);
      return;
    }
    await sendFriendRequest(currentUser, target);
    showToast(`Friend request sent to ${target.displayName}!`);
  };

  const handleJoinGroupCode = async (code: string) => {
    if (!currentUser) {
      setSignInModalOpen(true);
      return;
    }
    try {
      const cid = await joinGroupByInviteCode(currentUser, code);
      setSelectedConvId(cid);
      setRoute('messenger');
      setPendingJoinCode(null);
      setInvitePreviewGroup(null);
      if (window.location.search.includes('join=')) {
        window.history.replaceState({}, '', window.location.pathname);
      }
      showToast('Joined literary community!');
    } catch (err: unknown) {
      showToast((err as Error).message);
    }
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

  const handleNotificationClick = async (n: NotificationItem) => {
    setLivePopupNotif(null);
    if (currentUser && !n.readStatus) {
      markNotificationRead(currentUser.userId, n.id).catch(() => undefined);
    }

    if (
      n.type === 'LIKE' ||
      n.type === 'COMMENT' ||
      n.type === 'REPLY' ||
      n.type === 'REPOST'
    ) {
      const post =
        mergedPosts.find((p) => p.id === n.targetId) ||
        (await fetchPostById(n.targetId));
      if (post) {
        setCommentsState({ post, highlightId: n.secondaryTargetId || null });
      } else {
        setRoute('home');
        showToast('That post is no longer available.');
      }
      return;
    }

    if (n.type === 'FOLLOW' || n.type === 'FRIEND_REQUEST' || n.type === 'FRIEND_ACCEPT') {
      const targetUid = n.targetId || n.actorId;
      if (targetUid && !writersById[targetUid]) {
        const fetched = await fetchUserProfileById(targetUid);
        if (fetched) {
          setExtraWritersById((prev) => ({ ...prev, [fetched.userId]: fetched }));
        }
      }
      handleOpenProfile(targetUid);
      return;
    }

    if (n.type === 'GROUP_INVITE') {
      if (currentUser && n.secondaryTargetId) {
        await handleJoinGroupCode(n.secondaryTargetId);
        return;
      }
      if (n.targetId) setSelectedConvId(n.targetId);
      setRoute('messenger');
      return;
    }

    if (
      n.type === 'MESSAGE' ||
      n.type === 'GROUP_EVENT' ||
      n.type === 'POEM_PERMISSION'
    ) {
      if (n.targetId) {
        const exists = conversations.some((c) => c.id === n.targetId);
        if (!exists) {
          await fetchConversationById(n.targetId);
        }
        setSelectedConvId(n.targetId);
      }
      setRoute('messenger');
      return;
    }

    if (n.type === 'BOOK_REVIEW') {
      const book =
        books.find((b) => b.id === n.targetId) ||
        (await fetchBookById(n.targetId));
      if (book) setSelectedBook(book);
      setRoute('books');
      return;
    }

    if (n.type === 'ANONYMOUS_MESSAGE') {
      setHighlightedWhisperId(n.targetId || null);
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

  const activeProfileUser = selectedProfileUid ? writersById[selectedProfileUid] || null : currentUser;

  return (
    <Layout
      route={route}
      onNavigate={setRoute}
      currentUser={currentUser}
      isAdmin={isAdmin}
      unreadMessagesCount={unreadMessagesCount}
      unreadNotificationsCount={unreadNotificationsCount}
      founderHelpUnreadCount={founderHelpUnreadCount}
      searchQuery={searchQuery}
      onSearchChange={setSearchQuery}
      onOpenSignInModal={() => setSignInModalOpen(true)}
      onOpenGetAppModal={() => setGetAppModalOpen(true)}
      onOpenFounderCard={() => setFounderCardOpen(true)}
      onOpenCompose={() => {
        if (!currentUser) setSignInModalOpen(true);
        else setComposeState({ type: 'POEM' });
      }}
      onOpenProfileSelf={() => {
        setSelectedProfileUid(currentUser?.userId || null);
        setRoute('profile');
      }}
    >
      {authUser && syncError && (
        <div
          className="card-compact"
          role="alert"
          style={{
            marginBottom: 14,
            borderColor: 'rgba(244, 63, 94, 0.45)',
            background: 'rgba(244, 63, 94, 0.12)',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
            flexWrap: 'wrap',
          }}
        >
          <span style={{ fontSize: '0.86rem', color: '#fecdd3' }}>
            Sync notice: {syncError}
          </span>
          <button
            type="button"
            className="btn btn-outline"
            style={{ minHeight: 34, padding: '5px 12px', fontSize: '0.8rem' }}
            onClick={() => setSyncRetryNonce((n) => n + 1)}
          >
            Retry Sync
          </button>
        </div>
      )}

      {route === 'home' && (
        <HomePage
          currentUser={currentUser}
          posts={mergedPosts.filter((p) => p.visibility === 'PUBLIC' || p.authorId === currentUser?.userId)}
          writers={writers}
          writersById={writersById}
          announcements={announcements}
          publicCommunities={publicCommunities}
          likedMap={likedMap}
          bookmarkSet={bookmarkSet}
          followingSet={followingSet}
          friendSet={friendSet}
          pendingFriendSet={pendingFriendSet}
          onAddFriend={handleAddFriend}
          onJoinGroup={handleJoinGroupCode}
          onOpenSignInModal={() => setSignInModalOpen(true)}
          onNavigate={setRoute}
          onOpenCompose={(t) => {
            if (!currentUser) setSignInModalOpen(true);
            else setComposeState({ type: t || 'POEM' });
          }}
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
          publicCommunities={publicCommunities}
          followingSet={followingSet}
          friendSet={friendSet}
          pendingFriendSet={pendingFriendSet}
          onFollow={(t, f) => currentUser && toggleFollowWriter(currentUser, t, f)}
          onAddFriend={handleAddFriend}
          onMessageWriter={handleMessageWriter}
          onAuthorClick={handleOpenProfile}
          onFounderBadgeClick={() => setFounderCardOpen(true)}
          onOpenBook={(b) => {
            setSelectedBook(b);
            setRoute('books');
          }}
          onJoinGroup={handleJoinGroupCode}
          onCommunityCreated={(cid) => {
            setSelectedConvId(cid);
            setRoute('messenger');
            showToast('Community created & invite links ready!');
          }}
          onToast={showToast}
        />
      )}

      {route === 'poetry' && (
        <PoetryPage
          posts={mergedPosts}
          onOpenComposePoem={() => {
            if (!currentUser) setSignInModalOpen(true);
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
            if (!currentUser) setSignInModalOpen(true);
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
            if (!currentUser) setSignInModalOpen(true);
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
          onOpenSignInModal={() => setSignInModalOpen(true)}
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
        <NglWhispersPage
          currentUser={currentUser}
          writers={writers}
          inbox={nglInbox}
          highlightWhisperId={highlightedWhisperId}
          onToast={showToast}
        />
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

      {/* Community Invite Preview Modal (via ?join=CODE link) */}
      {pendingJoinCode && (invitePreviewGroup || !authUser) && (
        <div
          className="modal-backdrop"
          onClick={() => {
            setPendingJoinCode(null);
            setInvitePreviewGroup(null);
          }}
        >
          <div className="modal-panel" style={{ maxWidth: 440 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <span className="badge-tag badge-gold">
                <Users size={12} /> Community Invitation
              </span>
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => {
                  setPendingJoinCode(null);
                  setInvitePreviewGroup(null);
                }}
              >
                <X size={18} />
              </button>
            </div>
            <h3 className="font-serif" style={{ margin: '0 0 6px' }}>
              {invitePreviewGroup?.groupName || `Join Circle (${pendingJoinCode})`}
            </h3>
            <p style={{ margin: '0 0 16px', fontSize: '0.9rem', color: 'var(--text-secondary)' }}>
              {invitePreviewGroup?.groupDescription ||
                'You were invited to join an ANGELRYN literary community chat.'}
            </p>
            {authUser ? (
              <button
                type="button"
                className="btn btn-primary"
                style={{ width: '100%' }}
                onClick={() => handleJoinGroupCode(pendingJoinCode)}
              >
                Accept Invite & Enter Community
              </button>
            ) : (
              <button
                type="button"
                className="btn btn-gold"
                style={{ width: '100%' }}
                onClick={() => setSignInModalOpen(true)}
              >
                Sign in with Google to Join
              </button>
            )}
          </div>
        </div>
      )}

      {/* Live Floating Notification Pop-up */}
      {livePopupNotif && (
        <div className="live-notif-popup" role="alert">
          <WriterAvatar
            name={livePopupNotif.actorName}
            avatarKey={livePopupNotif.actorAvatarKey}
            avatarData={livePopupNotif.actorAvatarData}
            size={40}
            showOnline={false}
          />
          <div style={{ flex: 1, minWidth: 0 }}>
            <div style={{ fontSize: '0.82rem', fontWeight: 700, color: 'var(--gold)' }}>
              {livePopupNotif.actorName} • {livePopupNotif.type.replace(/_/g, ' ')}
            </div>
            <div
              style={{
                fontSize: '0.82rem',
                color: 'var(--text-secondary)',
                overflow: 'hidden',
                textOverflow: 'ellipsis',
                whiteSpace: 'nowrap',
              }}
            >
              {livePopupNotif.message}
            </div>
          </div>
          <button
            type="button"
            className="btn btn-primary"
            style={{ minHeight: 32, padding: '4px 11px', fontSize: '0.78rem' }}
            onClick={() => handleNotificationClick(livePopupNotif)}
          >
            View
          </button>
          <button
            type="button"
            className="btn btn-ghost"
            style={{ padding: 4, minHeight: 28 }}
            onClick={() => setLivePopupNotif(null)}
            aria-label="Dismiss alert"
          >
            <X size={15} />
          </button>
        </div>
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

      {signInModalOpen && (
        <AuthWelcomeModal
          isFirebaseConfigured={isFirebaseConfigured}
          onContinueWithGoogle={async () => {
            const signedInUser = await signInWithGoogle();
            return Boolean(signedInUser);
          }}
          onClose={() => setSignInModalOpen(false)}
        />
      )}

      {getAppModalOpen && <GetAppModal onClose={() => setGetAppModalOpen(false)} />}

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
