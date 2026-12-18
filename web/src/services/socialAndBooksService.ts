import type { User } from 'firebase/auth';
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  increment,
  limit,
  onSnapshot,
  orderBy,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  type Unsubscribe,
} from 'firebase/firestore';
import { db } from '../lib/firebase';
import {
  DEFAULT_NGL_PROMPT,
  FOUNDER_NAME,
  FOUNDER_USERNAME,
  isFounderAdminEmail,
  type AnnouncementItem,
  type Book,
  type BookReview,
  type BookmarkItem,
  type Challenge,
  type Chapter,
  type FollowRecord,
  type FriendRequest,
  type Friendship,
  type LikedPostItem,
  type LiveChatMessage,
  type LiveRoom,
  type NotificationItem,
  type NotificationType,
  type Post,
  type PostComment,
  type PostType,
  type PrivateAccount,
  type ReactionType,
  type ReadingProgress,
  type UserProfile,
} from '../types/models';

export function cleanObj<T extends Record<string, unknown>>(obj: T): Record<string, unknown> {
  const out: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v !== undefined) out[k] = v;
  }
  return out;
}

export function deterministicPairId(a: string, b: string): string {
  return a < b ? `${a}_${b}` : `${b}_${a}`;
}

export async function ensureSignedInProfile(user: User): Promise<UserProfile | null> {
  if (!db) return null;
  const uid = user.uid;
  const isFounder = isFounderAdminEmail(user.email) && Boolean(user.emailVerified);
  const userRef = doc(db, 'users', uid);
  const snap = await getDoc(userRef);
  const rawName = (user.displayName || user.email?.split('@')[0] || 'Poet').trim().slice(0, 60);
  const cleanHandle =
    rawName.toLowerCase().replace(/[^a-z0-9_]/g, '_').replace(/^_+|_+$/g, '') || 'poet';
  const baseHandle = isFounder
    ? 'jaybenta_digits'
    : `${cleanHandle.slice(0, 20)}_${uid.slice(0, 4)}`;

  let profile: UserProfile | null = null;

  if (!snap.exists()) {
    const newProfilePayload = {
      userId: uid,
      username: baseHandle,
      displayName: isFounder ? `${FOUNDER_NAME} (${FOUNDER_USERNAME})` : rawName,
      nickname: isFounder ? FOUNDER_USERNAME : '',
      gender: '',
      location: isFounder ? 'Philippines' : '',
      bio: isFounder
        ? 'Founder & Publisher of ANGELRYN — Where Words Find Their Way.'
        : 'Poet, reader, and storyteller on ANGELRYN.',
      favoriteCategory: 'Filipino Poetry',
      avatarKey: 'quill_navy',
      coverTheme: 'midnight_lavender',
      publicAccount: true,
      followersCount: 0,
      followingCount: 0,
      likesReceivedCount: 0,
      poemsCount: 0,
      booksCount: 0,
      points: 10,
      badges: isFounder ? ['Founder & Publisher'] : ['Poetry Contributor'],
      suspended: false,
      restricted: false,
      featured: false,
      nominatedTitle: '',
      verifiedBadgeTier: isFounder ? ('GOLD' as const) : ('NONE' as const),
      anonymousRevealUnlocked: false,
      nglPrompt: DEFAULT_NGL_PROMPT,
      allowAnonymousMessages: true,
      nglBlockedWords: [],
      online: true,
      activityStatus: '',
      lastActiveAt: serverTimestamp(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    await setDoc(userRef, newProfilePayload);
    const createdSnap = await getDoc(userRef).catch(() => null);
    profile =
      createdSnap && createdSnap.exists()
        ? { ...(createdSnap.data() as Omit<UserProfile, 'id'>), id: createdSnap.id }
        : {
            id: uid,
            userId: uid,
            username: baseHandle,
            displayName: newProfilePayload.displayName,
            nickname: newProfilePayload.nickname,
            gender: '',
            location: newProfilePayload.location,
            bio: newProfilePayload.bio,
            favoriteCategory: 'Filipino Poetry',
            avatarKey: 'quill_navy',
            coverTheme: 'midnight_lavender',
            publicAccount: true,
            followersCount: 0,
            followingCount: 0,
            likesReceivedCount: 0,
            poemsCount: 0,
            booksCount: 0,
            points: 10,
            badges: newProfilePayload.badges,
            suspended: false,
            restricted: false,
            featured: false,
            nominatedTitle: '',
            verifiedBadgeTier: newProfilePayload.verifiedBadgeTier,
            anonymousRevealUnlocked: false,
            nglPrompt: DEFAULT_NGL_PROMPT,
            allowAnonymousMessages: true,
            nglBlockedWords: [],
            online: true,
            activityStatus: '',
          };
  } else {
    const existing = { ...(snap.data() as Omit<UserProfile, 'id'>), id: snap.id };
    await updateDoc(userRef, {
      online: true,
      lastActiveAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }).catch((e) => console.warn('[ANGELRYN] presence update skipped:', e));

    let tier = existing.verifiedBadgeTier;
    if (isFounder && existing.verifiedBadgeTier !== 'GOLD') {
      await updateDoc(userRef, {
        verifiedBadgeTier: 'GOLD',
        updatedAt: serverTimestamp(),
      })
        .then(() => {
          tier = 'GOLD';
        })
        .catch((e) => console.warn('[ANGELRYN] founder badge update skipped:', e));
    }
    profile = { ...existing, online: true, verifiedBadgeTier: tier };
  }

  const privRef = doc(db, 'users', uid, 'private', 'account');
  const privSnap = await getDoc(privRef).catch(() => null);
  if (!privSnap || !privSnap.exists()) {
    await setDoc(privRef, {
      userId: uid,
      email: (user.email || '').slice(0, 160),
      blockedUserIds: [],
      updatedAt: serverTimestamp(),
    }).catch((e) => console.warn('[ANGELRYN] private account init skipped:', e));
  }

  return profile;
}

export async function pingPresence(uid: string, online: boolean, activityStatus?: string): Promise<void> {
  if (!db) return;
  const payload: Record<string, unknown> = {
    online,
    lastActiveAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (activityStatus !== undefined) payload.activityStatus = activityStatus.slice(0, 60);
  await updateDoc(doc(db, 'users', uid), payload).catch(() => undefined);
}

export async function emitNotification(params: {
  recipientId: string;
  actorId: string;
  actorName: string;
  actorUsername?: string;
  actorAvatarKey?: string;
  actorAvatarData?: string;
  type: NotificationType;
  message: string;
  targetId: string;
  secondaryTargetId?: string;
}): Promise<void> {
  if (!db || !params.recipientId || params.recipientId === params.actorId) return;
  await addDoc(
    collection(db, 'users', params.recipientId, 'notifications'),
    cleanObj({
      recipientId: params.recipientId,
      actorId: params.actorId,
      actorName: params.actorName.slice(0, 80),
      actorUsername: (params.actorUsername || '').slice(0, 40),
      actorAvatarKey: (params.actorAvatarKey || 'quill_navy').slice(0, 60),
      actorAvatarData:
        params.actorAvatarData && params.actorAvatarData.length <= 190_000
          ? params.actorAvatarData
          : undefined,
      type: params.type,
      message: params.message.slice(0, 280),
      targetId: params.targetId.slice(0, 128),
      secondaryTargetId: params.secondaryTargetId?.slice(0, 128),
      readStatus: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
}

export function subscribePublicUsers(
  isAdmin: boolean,
  cb: (users: UserProfile[]) => void,
  onError?: (err: Error) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = isAdmin
    ? query(collection(db, 'users'), limit(120))
    : query(collection(db, 'users'), where('publicAccount', '==', true), limit(120));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<UserProfile, 'id'>), id: d.id }));
      cb(list);
    },
    (err) => {
      console.warn('[ANGELRYN] subscribePublicUsers error:', err);
      onError?.(err);
    }
  );
}

export function subscribeCurrentProfile(
  uid: string,
  cb: (p: UserProfile | null) => void,
  onError?: (err: Error) => void
): Unsubscribe {
  if (!db) return () => undefined;
  return onSnapshot(
    doc(db, 'users', uid),
    (snap) => {
      cb(snap.exists() ? { ...(snap.data() as Omit<UserProfile, 'id'>), id: snap.id } : null);
    },
    (err) => {
      console.warn('[ANGELRYN] subscribeCurrentProfile error:', err);
      onError?.(err);
    }
  );
}

export function subscribePrivateAccount(
  uid: string,
  cb: (p: PrivateAccount | null) => void,
  onError?: (err: Error) => void
): Unsubscribe {
  if (!db) return () => undefined;
  return onSnapshot(
    doc(db, 'users', uid, 'private', 'account'),
    (snap) => {
      cb(snap.exists() ? { ...(snap.data() as Omit<PrivateAccount, 'id'>), id: snap.id } : null);
    },
    (err) => {
      console.warn('[ANGELRYN] subscribePrivateAccount error:', err);
      onError?.(err);
    }
  );
}

export function subscribePublicPosts(
  uid: string,
  isAdmin: boolean,
  cb: (posts: Post[]) => void,
  onError?: (err: Error) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = isAdmin
    ? query(collection(db, 'posts'), orderBy('createdAt', 'desc'), limit(100))
    : query(collection(db, 'posts'), where('visibility', '==', 'PUBLIC'), limit(100));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<Post, 'id'>), id: d.id }));
      list.sort((a, b) => {
        if (a.featured !== b.featured) return a.featured ? -1 : 1;
        const ta = a.createdAt?.toDate().getTime() ?? 0;
        const tb = b.createdAt?.toDate().getTime() ?? 0;
        return tb - ta;
      });
      cb(list);
    },
    (err) => {
      console.warn('[ANGELRYN] subscribePublicPosts error:', err);
      onError?.(err);
    }
  );
  void uid;
}

export function subscribeMyPosts(uid: string, cb: (posts: Post[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'posts'), where('authorId', '==', uid), limit(60));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<Post, 'id'>), id: d.id }));
      list.sort((a, b) => (b.createdAt?.toDate().getTime() ?? 0) - (a.createdAt?.toDate().getTime() ?? 0));
      cb(list);
    },
    (err) => console.warn('[ANGELRYN] subscribeMyPosts error:', err)
  );
}

export async function fetchPostById(postId: string): Promise<Post | null> {
  if (!db || !postId) return null;
  const snap = await getDoc(doc(db, 'posts', postId)).catch(() => null);
  return snap && snap.exists() ? { ...(snap.data() as Omit<Post, 'id'>), id: snap.id } : null;
}

export async function fetchUserProfileById(userId: string): Promise<UserProfile | null> {
  if (!db || !userId) return null;
  const snap = await getDoc(doc(db, 'users', userId)).catch(() => null);
  return snap && snap.exists()
    ? { ...(snap.data() as Omit<UserProfile, 'id'>), id: snap.id }
    : null;
}

export async function fetchBookById(bookId: string): Promise<Book | null> {
  if (!db || !bookId) return null;
  const snap = await getDoc(doc(db, 'books', bookId)).catch(() => null);
  return snap && snap.exists() ? { ...(snap.data() as Omit<Book, 'id'>), id: snap.id } : null;
}

export function subscribeLikedPosts(uid: string, cb: (items: LikedPostItem[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  return onSnapshot(
    collection(db, 'users', uid, 'liked_posts'),
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<LikedPostItem, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeLikedPosts error:', err)
  );
}

export function subscribeBookmarks(uid: string, cb: (items: BookmarkItem[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  return onSnapshot(
    collection(db, 'users', uid, 'bookmarks'),
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<BookmarkItem, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeBookmarks error:', err)
  );
}

export function subscribeFollows(uid: string, cb: (items: FollowRecord[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'follows'), where('followerId', '==', uid));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<FollowRecord, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeFollows error:', err)
  );
}

export function subscribePublicBooks(cb: (books: Book[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'books'), where('visibility', '==', 'PUBLIC'), limit(80));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<Book, 'id'>), id: d.id }));
      list.sort((a, b) => {
        if (a.featured !== b.featured) return a.featured ? -1 : 1;
        return (b.createdAt?.toDate().getTime() ?? 0) - (a.createdAt?.toDate().getTime() ?? 0);
      });
      cb(list);
    },
    (err) => console.warn('[ANGELRYN] subscribePublicBooks error:', err)
  );
}

export function subscribeReadingLists(uid: string, cb: (items: ReadingProgress[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  return onSnapshot(
    collection(db, 'users', uid, 'reading_lists'),
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<ReadingProgress, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeReadingLists error:', err)
  );
}

export function subscribeChallenges(cb: (items: Challenge[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'challenges'), where('status', 'in', ['ACTIVE', 'CLOSED']), limit(40));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<Challenge, 'id'>), id: d.id }));
      list.sort((a, b) => (b.createdAt?.toDate().getTime() ?? 0) - (a.createdAt?.toDate().getTime() ?? 0));
      cb(list);
    },
    (err) => console.warn('[ANGELRYN] subscribeChallenges error:', err)
  );
}

export function subscribeNotifications(uid: string, cb: (items: NotificationItem[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'users', uid, 'notifications'), orderBy('createdAt', 'desc'), limit(80));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<NotificationItem, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeNotifications error:', err)
  );
}

export function subscribeAnnouncements(cb: (items: AnnouncementItem[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'announcements'), where('active', '==', true), limit(15));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<AnnouncementItem, 'id'>), id: d.id }));
      list.sort((a, b) => (b.createdAt?.toDate().getTime() ?? 0) - (a.createdAt?.toDate().getTime() ?? 0));
      cb(list);
    },
    (err) => console.warn('[ANGELRYN] subscribeAnnouncements error:', err)
  );
}

export function subscribeLiveRooms(cb: (items: LiveRoom[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(
    collection(db, 'live_rooms'),
    where('status', 'in', ['WAITING_OPPONENT', 'LIVE', 'ENDED']),
    limit(30)
  );
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<LiveRoom, 'id'>), id: d.id }));
      list.sort((a, b) => (b.createdAt?.toDate().getTime() ?? 0) - (a.createdAt?.toDate().getTime() ?? 0));
      cb(list);
    },
    (err) => console.warn('[ANGELRYN] subscribeLiveRooms error:', err)
  );
}

export async function createPost(
  author: UserProfile,
  params: {
    postType: PostType;
    category: string;
    title: string;
    body: string;
    quoteBackground?: string;
    quoteFontStyle?: string;
    mediaType?: 'NONE' | 'IMAGE' | 'VIDEO';
    mediaData?: string;
    mediaUri?: string;
    videoDurationSec?: number;
    hashtags?: string[];
    challengeId?: string;
    bookId?: string;
    bookTitle?: string;
    aiAssisted?: boolean;
    visibility?: 'PUBLIC' | 'PRIVATE' | 'FOLLOWERS';
  }
): Promise<string> {
  if (!db) throw new Error('Database not configured');
  const postRef = await addDoc(
    collection(db, 'posts'),
    cleanObj({
      authorId: author.userId,
      authorName: author.displayName,
      authorUsername: author.username,
      authorAvatarKey: author.avatarKey || 'quill_navy',
      postType: params.postType,
      category: params.category || 'Love Poems',
      title: params.title.trim().slice(0, 160),
      body: params.body.trim().slice(0, 10000),
      quoteBackground: params.quoteBackground || 'midnight_navy',
      quoteFontStyle: params.quoteFontStyle || 'SERIF',
      mediaType: params.mediaType || 'NONE',
      mediaData: params.mediaData,
      mediaUri: params.mediaUri,
      videoDurationSec: params.videoDurationSec ?? 0,
      hashtags: (params.hashtags ?? []).slice(0, 10),
      challengeId: params.challengeId,
      bookId: params.bookId,
      bookTitle: params.bookTitle,
      aiAssisted: Boolean(params.aiAssisted),
      visibility: params.visibility || 'PUBLIC',
      featured: false,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  if (params.postType === 'POEM' || params.postType === 'CHALLENGE_ENTRY') {
    await updateDoc(doc(db, 'users', author.userId), {
      poemsCount: increment(1),
      points: increment(10),
      updatedAt: serverTimestamp(),
    });
  }
  if (params.challengeId) {
    await updateDoc(doc(db, 'challenges', params.challengeId), {
      entriesCount: increment(1),
      updatedAt: serverTimestamp(),
    }).catch(() => undefined);
  }
  return postRef.id;
}

export async function updatePostDetails(
  postId: string,
  updates: Partial<Pick<Post, 'title' | 'body' | 'category' | 'hashtags' | 'visibility' | 'quoteBackground' | 'quoteFontStyle'>>
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'posts', postId), {
    ...cleanObj(updates as Record<string, unknown>),
    updatedAt: serverTimestamp(),
  });
}

export async function deletePost(postId: string, ownerId: string, isPoem: boolean): Promise<void> {
  if (!db) return;
  await deleteDoc(doc(db, 'posts', postId));
  if (isPoem) {
    await updateDoc(doc(db, 'users', ownerId), {
      poemsCount: increment(-1),
      updatedAt: serverTimestamp(),
    }).catch(() => undefined);
  }
}

export async function togglePostReaction(
  user: UserProfile,
  post: Post,
  reactionType: ReactionType
): Promise<void> {
  if (!db) return;
  const likeRef = doc(db, 'users', user.userId, 'liked_posts', post.id);
  const postRef = doc(db, 'posts', post.id);
  const authorRef = doc(db, 'users', post.authorId);

  let createdNew = false;
  await runTransaction(db, async (tx) => {
    const likeSnap = await tx.get(likeRef);
    const postSnap = await tx.get(postRef);
    if (!postSnap.exists()) return;
    const currentLikes = Number(postSnap.data().likesCount ?? 0);

    if (likeSnap.exists()) {
      const prevType = likeSnap.data().reactionType;
      if (prevType === reactionType) {
        tx.delete(likeRef);
        tx.update(postRef, {
          likesCount: Math.max(0, currentLikes - 1),
          updatedAt: serverTimestamp(),
        });
        const authorSnap = await tx.get(authorRef);
        if (authorSnap.exists()) {
          tx.update(authorRef, {
            likesReceivedCount: Math.max(0, Number(authorSnap.data().likesReceivedCount ?? 0) - 1),
            updatedAt: serverTimestamp(),
          });
        }
      } else {
        tx.update(likeRef, { reactionType });
      }
    } else {
      createdNew = true;
      tx.set(likeRef, {
        userId: user.userId,
        postId: post.id,
        reactionType,
        createdAt: serverTimestamp(),
      });
      tx.update(postRef, {
        likesCount: currentLikes + 1,
        updatedAt: serverTimestamp(),
      });
      const authorSnap = await tx.get(authorRef);
      if (authorSnap.exists()) {
        tx.update(authorRef, {
          likesReceivedCount: Number(authorSnap.data().likesReceivedCount ?? 0) + 1,
          updatedAt: serverTimestamp(),
        });
      }
    }
  });

  if (createdNew) {
    await emitNotification({
      recipientId: post.authorId,
      actorId: user.userId,
      actorName: user.displayName,
      actorUsername: user.username,
      actorAvatarKey: user.avatarKey,
      actorAvatarData: user.avatarData,
      type: 'LIKE',
      message: `reacted to "${post.title || post.postType}"`,
      targetId: post.id,
    }).catch(() => undefined);
  }
}

export async function toggleBookmark(userId: string, post: Post, isBookmarked: boolean): Promise<void> {
  if (!db) return;
  const ref = doc(db, 'users', userId, 'bookmarks', post.id);
  if (isBookmarked) {
    await deleteDoc(ref);
  } else {
    await setDoc(ref, {
      userId,
      postId: post.id,
      postTitle: (post.title || post.body.slice(0, 48)).slice(0, 160),
      authorName: post.authorName.slice(0, 80),
      category: post.category.slice(0, 60),
      createdAt: serverTimestamp(),
    });
  }
}

export async function incrementPostShare(postId: string): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'posts', postId), {
    sharesCount: increment(1),
    updatedAt: serverTimestamp(),
  }).catch(() => undefined);
}

export async function repostPost(
  user: UserProfile,
  originalPost: Post,
  commentary = ''
): Promise<string> {
  if (!db) throw new Error('Database not configured');
  const rootPostId = originalPost.repostedFromPostId || originalPost.id;
  const rootAuthorId = originalPost.repostedFromAuthorId || originalPost.authorId;
  const rootAuthorName = originalPost.repostedFromAuthorName || originalPost.authorName;
  const rootAuthorUsername =
    originalPost.repostedFromAuthorUsername || originalPost.authorUsername;
  const rootTitle = originalPost.repostedFromTitle ?? originalPost.title;
  const rootBody = originalPost.repostedFromBody ?? originalPost.body;

  const note = commentary.trim();
  const displayBody = (note || rootBody || rootTitle || 'Shared literary post').slice(0, 10000);

  const ref = await addDoc(
    collection(db, 'posts'),
    cleanObj({
      authorId: user.userId,
      authorName: user.displayName.slice(0, 80),
      authorUsername: user.username.slice(0, 40),
      authorAvatarKey: user.avatarKey || 'quill_navy',
      postType: originalPost.postType || 'THOUGHT',
      category: originalPost.category || 'Love Poems',
      title: note ? '' : (rootTitle || '').slice(0, 160),
      body: displayBody,
      quoteBackground: originalPost.quoteBackground || 'midnight_navy',
      quoteFontStyle: originalPost.quoteFontStyle || 'SERIF',
      mediaType: originalPost.mediaType || 'NONE',
      mediaData: originalPost.mediaData,
      mediaUri: originalPost.mediaUri,
      videoDurationSec: originalPost.videoDurationSec ?? 0,
      hashtags: (originalPost.hashtags ?? []).slice(0, 10),
      repostedFromPostId: rootPostId.slice(0, 128),
      repostedFromAuthorId: rootAuthorId.slice(0, 128),
      repostedFromAuthorName: rootAuthorName.slice(0, 80),
      repostedFromAuthorUsername: rootAuthorUsername.slice(0, 40),
      repostedFromTitle: (rootTitle || '').slice(0, 160),
      repostedFromBody: (rootBody || '').slice(0, 6000),
      aiAssisted: Boolean(originalPost.aiAssisted),
      visibility: 'PUBLIC',
      featured: false,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await incrementPostShare(originalPost.id);
  if (rootAuthorId && rootAuthorId !== user.userId) {
    await emitNotification({
      recipientId: rootAuthorId,
      actorId: user.userId,
      actorName: user.displayName,
      actorUsername: user.username,
      actorAvatarKey: user.avatarKey,
      actorAvatarData: user.avatarData,
      type: 'REPOST',
      message: note
        ? `reposted your work: "${note.slice(0, 80)}"`
        : `reposted "${rootTitle || rootBody.slice(0, 50)}"`,
      targetId: ref.id,
      secondaryTargetId: rootPostId,
    }).catch(() => undefined);
  }
  return ref.id;
}

export function subscribePostComments(postId: string, cb: (comments: PostComment[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'posts', postId, 'comments'), orderBy('createdAt', 'asc'), limit(120));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<PostComment, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribePostComments error:', err)
  );
}

export async function addPostComment(
  user: UserProfile,
  post: Post,
  body: string,
  parentCommentId?: string
): Promise<void> {
  if (!db) return;
  const ref = await addDoc(
    collection(db, 'posts', post.id, 'comments'),
    cleanObj({
      postId: post.id,
      authorId: user.userId,
      authorName: user.displayName,
      authorUsername: user.username,
      parentCommentId,
      body: body.trim().slice(0, 1500),
      createdAt: serverTimestamp(),
    })
  );
  await updateDoc(doc(db, 'posts', post.id), {
    commentsCount: increment(1),
    updatedAt: serverTimestamp(),
  });
  await emitNotification({
    recipientId: post.authorId,
    actorId: user.userId,
    actorName: user.displayName,
    actorUsername: user.username,
    actorAvatarKey: user.avatarKey,
    actorAvatarData: user.avatarData,
    type: parentCommentId ? 'REPLY' : 'COMMENT',
    message: `commented: "${body.trim().slice(0, 90)}"`,
    targetId: post.id,
    secondaryTargetId: ref.id,
  }).catch(() => undefined);
}

export async function toggleFollowWriter(
  me: UserProfile,
  target: UserProfile,
  currentlyFollowing: boolean
): Promise<void> {
  if (!db || me.userId === target.userId) return;
  const followId = `${me.userId}_${target.userId}`;
  const followRef = doc(db, 'follows', followId);
  if (currentlyFollowing) {
    await deleteDoc(followRef);
    await updateDoc(doc(db, 'users', me.userId), {
      followingCount: increment(-1),
      updatedAt: serverTimestamp(),
    }).catch(() => undefined);
    await updateDoc(doc(db, 'users', target.userId), {
      followersCount: increment(-1),
      updatedAt: serverTimestamp(),
    }).catch(() => undefined);
  } else {
    await setDoc(followRef, {
      followerId: me.userId,
      targetUserId: target.userId,
      followerName: me.displayName.slice(0, 80),
      targetName: target.displayName.slice(0, 80),
      createdAt: serverTimestamp(),
    });
    await updateDoc(doc(db, 'users', me.userId), {
      followingCount: increment(1),
      updatedAt: serverTimestamp(),
    }).catch(() => undefined);
    await updateDoc(doc(db, 'users', target.userId), {
      followersCount: increment(1),
      updatedAt: serverTimestamp(),
    }).catch(() => undefined);
    await emitNotification({
      recipientId: target.userId,
      actorId: me.userId,
      actorName: me.displayName,
      actorUsername: me.username,
      actorAvatarKey: me.avatarKey,
      actorAvatarData: me.avatarData,
      type: 'FOLLOW',
      message: 'started following your poetry & literary work',
      targetId: me.userId,
    }).catch(() => undefined);
  }
}

export async function updateOwnProfile(
  uid: string,
  updates: Partial<
    Pick<
      UserProfile,
      | 'username'
      | 'displayName'
      | 'nickname'
      | 'gender'
      | 'location'
      | 'bio'
      | 'favoriteCategory'
      | 'avatarKey'
      | 'avatarData'
      | 'coverTheme'
      | 'coverData'
      | 'publicAccount'
      | 'nglPrompt'
      | 'allowAnonymousMessages'
      | 'nglBlockedWords'
    >
  >
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'users', uid), {
    ...cleanObj(updates as Record<string, unknown>),
    updatedAt: serverTimestamp(),
  });
}

export async function publishDigitalBook(
  author: UserProfile,
  params: {
    title: string;
    synopsis: string;
    category: string;
    coverKey: string;
    coverData?: string;
    language: string;
    genre: string;
    publicationDate: string;
    readingCategory: string;
    fileType: 'CHAPTERS' | 'PDF' | 'EPUB';
    fileName?: string;
    fileData?: string;
    previewText?: string;
    copyrightConfirmed: boolean;
    firstChapterTitle?: string;
    firstChapterContent?: string;
  }
): Promise<string> {
  if (!db) throw new Error('Database not configured');
  const hasChapter = Boolean(params.firstChapterTitle?.trim() && params.firstChapterContent?.trim());
  const bookRef = await addDoc(
    collection(db, 'books'),
    cleanObj({
      authorId: author.userId,
      authorName: author.displayName,
      authorUsername: author.username,
      title: params.title.trim().slice(0, 160),
      synopsis: params.synopsis.trim().slice(0, 2000),
      category: params.category || 'Filipino Poetry',
      coverKey: params.coverKey || 'moonlight',
      coverData: params.coverData,
      language: params.language.trim().slice(0, 60) || 'English',
      genre: params.genre.trim().slice(0, 60) || 'Poetry',
      publicationDate: params.publicationDate.trim().slice(0, 40),
      readingCategory: params.readingCategory.trim().slice(0, 60) || 'Contemporary Poetry',
      fileType: params.fileType,
      fileName: params.fileName?.slice(0, 160),
      fileData: params.fileData,
      previewText: params.previewText?.slice(0, 12000),
      copyrightConfirmed: params.copyrightConfirmed,
      chapterCount: hasChapter ? 1 : 0,
      averageRating: 0,
      reviewsCount: 0,
      featured: false,
      visibility: 'PUBLIC',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  if (hasChapter) {
    await addDoc(collection(db, 'books', bookRef.id, 'chapters'), {
      bookId: bookRef.id,
      authorId: author.userId,
      chapterNumber: 1,
      title: params.firstChapterTitle!.trim().slice(0, 160),
      content: params.firstChapterContent!.trim().slice(0, 20000),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  await updateDoc(doc(db, 'users', author.userId), {
    booksCount: increment(1),
    points: increment(25),
    updatedAt: serverTimestamp(),
  }).catch(() => undefined);

  return bookRef.id;
}

export async function addBookChapter(
  authorId: string,
  bookId: string,
  chapterNumber: number,
  title: string,
  content: string
): Promise<void> {
  if (!db) return;
  await addDoc(collection(db, 'books', bookId, 'chapters'), {
    bookId,
    authorId,
    chapterNumber,
    title: title.trim().slice(0, 160),
    content: content.trim().slice(0, 20000),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await updateDoc(doc(db, 'books', bookId), {
    chapterCount: increment(1),
    updatedAt: serverTimestamp(),
  });
}

export function subscribeBookChapters(bookId: string, cb: (chapters: Chapter[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'books', bookId, 'chapters'), orderBy('chapterNumber', 'asc'));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<Chapter, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeBookChapters error:', err)
  );
}

export function subscribeBookReviews(bookId: string, cb: (reviews: BookReview[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'books', bookId, 'reviews'), orderBy('createdAt', 'desc'));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<BookReview, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeBookReviews error:', err)
  );
}

export async function submitBookReview(
  reviewer: UserProfile,
  book: Book,
  rating: number,
  comment: string
): Promise<void> {
  if (!db) return;
  const reviewRef = doc(db, 'books', book.id, 'reviews', reviewer.userId);
  const bookRef = doc(db, 'books', book.id);
  const existing = await getDoc(reviewRef);

  if (existing.exists()) {
    await updateDoc(reviewRef, {
      rating,
      comment: comment.trim().slice(0, 1000),
      updatedAt: serverTimestamp(),
    });
  } else {
    await setDoc(reviewRef, {
      bookId: book.id,
      userId: reviewer.userId,
      reviewerName: reviewer.displayName.slice(0, 80),
      rating,
      comment: comment.trim().slice(0, 1000),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  const allRevs = await getDocs(collection(db, 'books', book.id, 'reviews'));
  const total = allRevs.size || 1;
  const avg = allRevs.docs.reduce((acc, d) => acc + Number(d.data().rating ?? 5), 0) / total;
  await updateDoc(bookRef, {
    reviewsCount: total,
    averageRating: Math.round(avg * 10) / 10,
    updatedAt: serverTimestamp(),
  });

  await emitNotification({
    recipientId: book.authorId,
    actorId: reviewer.userId,
    actorName: reviewer.displayName,
    actorUsername: reviewer.username,
    actorAvatarKey: reviewer.avatarKey,
    actorAvatarData: reviewer.avatarData,
    type: 'BOOK_REVIEW',
    message: `rated "${book.title}" ${rating}★: "${comment.trim().slice(0, 80)}"`,
    targetId: book.id,
  }).catch(() => undefined);
}

export async function saveReadingProgress(
  userId: string,
  book: Book,
  listName: string,
  currentChapterIndex: number,
  progressPercent: number
): Promise<void> {
  if (!db) return;
  const ref = doc(db, 'users', userId, 'reading_lists', book.id);
  const existing = await getDoc(ref);
  if (existing.exists()) {
    await updateDoc(ref, {
      listName: listName.slice(0, 60),
      currentChapterIndex,
      progressPercent,
      updatedAt: serverTimestamp(),
    });
  } else {
    await setDoc(ref, {
      userId,
      bookId: book.id,
      bookTitle: book.title.slice(0, 160),
      authorName: book.authorName.slice(0, 80),
      listName: listName.slice(0, 60),
      currentChapterIndex,
      progressPercent,
      updatedAt: serverTimestamp(),
    });
  }
}

export async function markNotificationRead(userId: string, notificationId: string): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'users', userId, 'notifications', notificationId), {
    readStatus: true,
    updatedAt: serverTimestamp(),
  });
}

export async function markAllNotificationsRead(
  userId: string,
  items: NotificationItem[]
): Promise<void> {
  const fs = db;
  if (!fs) return;
  const unread = items.filter((i) => !i.readStatus);
  await Promise.all(
    unread.map((i) =>
      updateDoc(doc(fs, 'users', userId, 'notifications', i.id), {
        readStatus: true,
        updatedAt: serverTimestamp(),
      })
    )
  );
}

export function subscribeFriendRequests(
  uid: string,
  cb: (incoming: FriendRequest[], outgoing: FriendRequest[]) => void
): Unsubscribe {
  if (!db) return () => undefined;
  let inc: FriendRequest[] = [];
  let out: FriendRequest[] = [];
  const u1 = onSnapshot(
    query(collection(db, 'friend_requests'), where('toUserId', '==', uid)),
    (snap) => {
      inc = snap.docs
        .map((d) => ({ ...(d.data() as Omit<FriendRequest, 'id'>), id: d.id }))
        .filter((r) => r.status === 'PENDING');
      cb(inc, out);
    },
    (err) => console.warn('[ANGELRYN] subscribeFriendRequests incoming error:', err)
  );
  const u2 = onSnapshot(
    query(collection(db, 'friend_requests'), where('fromUserId', '==', uid)),
    (snap) => {
      out = snap.docs
        .map((d) => ({ ...(d.data() as Omit<FriendRequest, 'id'>), id: d.id }))
        .filter((r) => r.status === 'PENDING');
      cb(inc, out);
    },
    (err) => console.warn('[ANGELRYN] subscribeFriendRequests outgoing error:', err)
  );
  return () => {
    u1();
    u2();
  };
}

export function subscribeFriendships(uid: string, cb: (list: Friendship[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  return onSnapshot(
    query(collection(db, 'friendships'), where('userIds', 'array-contains', uid)),
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<Friendship, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeFriendships error:', err)
  );
}

export async function sendFriendRequest(me: UserProfile, target: UserProfile): Promise<void> {
  if (!db || me.userId === target.userId) return;
  const id = deterministicPairId(me.userId, target.userId);
  await setDoc(doc(db, 'friend_requests', id), {
    fromUserId: me.userId,
    fromName: me.displayName.slice(0, 80),
    fromUsername: me.username.slice(0, 40),
    fromAvatarKey: me.avatarKey || 'quill_navy',
    toUserId: target.userId,
    toName: target.displayName.slice(0, 80),
    toUsername: target.username.slice(0, 40),
    toAvatarKey: target.avatarKey || 'quill_navy',
    status: 'PENDING',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await emitNotification({
    recipientId: target.userId,
    actorId: me.userId,
    actorName: me.displayName,
    actorUsername: me.username,
    actorAvatarKey: me.avatarKey,
    actorAvatarData: me.avatarData,
    type: 'FRIEND_REQUEST',
    message: 'sent you a friend request on ANGELRYN',
    targetId: me.userId,
  }).catch(() => undefined);
}

export async function respondFriendRequest(
  me: UserProfile,
  req: FriendRequest,
  accept: boolean
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'friend_requests', req.id), {
    status: accept ? 'ACCEPTED' : 'DECLINED',
    updatedAt: serverTimestamp(),
  });
  if (accept) {
    const fid = deterministicPairId(req.fromUserId, req.toUserId);
    await setDoc(doc(db, 'friendships', fid), {
      userIds: [req.fromUserId, req.toUserId],
      userNames: {
        [req.fromUserId]: req.fromName,
        [req.toUserId]: req.toName,
      },
      createdAt: serverTimestamp(),
    });
    await emitNotification({
      recipientId: req.fromUserId,
      actorId: me.userId,
      actorName: me.displayName,
      actorUsername: me.username,
      actorAvatarKey: me.avatarKey,
      actorAvatarData: me.avatarData,
      type: 'FRIEND_ACCEPT',
      message: 'accepted your friend request',
      targetId: me.userId,
    }).catch(() => undefined);
  }
}

export async function createChallenge(
  authorId: string,
  title: string,
  promptText: string,
  challengeType: 'DAILY' | 'WEEKLY',
  requiredWords: string[]
): Promise<void> {
  if (!db) return;
  await addDoc(collection(db, 'challenges'), {
    title: title.trim().slice(0, 140),
    promptText: promptText.trim().slice(0, 1000),
    challengeType,
    requiredWords: requiredWords.slice(0, 10),
    status: 'ACTIVE',
    entriesCount: 0,
    createdBy: authorId,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function createLiveRoom(
  host: UserProfile,
  title: string,
  category: string,
  roomType: 'SOLO' | 'PK_BATTLE',
  hostVerse: string
): Promise<string> {
  if (!db) throw new Error('Database not configured');
  const now = Date.now();
  const ref = await addDoc(collection(db, 'live_rooms'), {
    title: title.trim().slice(0, 140),
    category: category || 'Filipino Poetry',
    roomType,
    status: roomType === 'SOLO' ? 'LIVE' : 'WAITING_OPPONENT',
    hostId: host.userId,
    hostName: host.displayName.slice(0, 80),
    hostUsername: host.username.slice(0, 40),
    hostAvatarKey: host.avatarKey || 'quill_navy',
    hostVerse: hostVerse.slice(0, 4000),
    hostScore: 0,
    opponentId: '',
    opponentName: '',
    opponentUsername: '',
    opponentAvatarKey: 'crescent_lavender',
    opponentVerse: '',
    opponentScore: 0,
    roundDurationSec: 120,
    battleStartedAtMs: roomType === 'SOLO' ? now : 0,
    battleEndsAtMs: roomType === 'SOLO' ? now + 120_000 : 0,
    viewerCount: 1,
    likesCount: 0,
    winnerSide: '',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  return ref.id;
}

export async function cheerLiveRoom(
  sender: UserProfile,
  roomId: string,
  targetSide: 'HOST' | 'OPPONENT',
  points: number,
  giftLabel: string
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'live_rooms', roomId), {
    ...(targetSide === 'HOST' ? { hostScore: increment(points) } : { opponentScore: increment(points) }),
    likesCount: increment(1),
    updatedAt: serverTimestamp(),
  });
  await addDoc(collection(db, 'live_rooms', roomId, 'messages'), {
    roomId,
    senderId: sender.userId,
    senderName: sender.displayName.slice(0, 80),
    senderAvatarKey: sender.avatarKey || 'quill_navy',
    messageType: 'GIFT',
    targetSide,
    text: `sent ${giftLabel} (+${points})`,
    createdAt: serverTimestamp(),
  });
}

export function subscribeLiveRoomChat(
  roomId: string,
  cb: (msgs: LiveChatMessage[]) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'live_rooms', roomId, 'messages'), orderBy('createdAt', 'asc'), limit(80));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<LiveChatMessage, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeLiveRoomChat error:', err)
  );
}

export async function sendLiveChatMessage(
  sender: UserProfile,
  roomId: string,
  text: string
): Promise<void> {
  if (!db) return;
  await addDoc(collection(db, 'live_rooms', roomId, 'messages'), {
    roomId,
    senderId: sender.userId,
    senderName: sender.displayName.slice(0, 80),
    senderAvatarKey: sender.avatarKey || 'quill_navy',
    messageType: 'CHAT',
    targetSide: '',
    text: text.trim().slice(0, 500),
    createdAt: serverTimestamp(),
  });
}
