import type { Timestamp } from 'firebase/firestore';

export const FOUNDER_PRIMARY_EMAIL = 'angelesjayso333@gmail.com';
export const FOUNDER_NAME = 'Jayson Angeles';
export const FOUNDER_USERNAME = 'JayBenta Digits';
export const FOUNDER_ROLE = 'Founder & Publisher of ANGELRYN';
export const FOUNDER_DISPLAY_CREDIT = 'Jayson Angeles AKA JayBenta Digits';
export const BRAND_IDENTITY = 'Gawang Pinoy';
export const APP_TAGLINE = 'Where Words Find Their Way.';
export const VERIFICATION_FEE_PHP = 49;
export const DEFAULT_NGL_PROMPT = 'Send me an anonymous verse, confession, or honest note!';

export function isFounderAdminEmail(email?: string | null): boolean {
  return Boolean(email && email.trim().toLowerCase() === FOUNDER_PRIMARY_EMAIL);
}

export const DEFAULT_POETRY_CATEGORIES = [
  'Love Poems',
  'Heartbreak',
  'Friendship',
  'Family',
  'Motivation',
  'Life Lessons',
  'Nature',
  'Dreams and Ambitions',
  'Filipino Poetry',
  'Ilocano Poetry',
  'English Poetry',
  'Tagalog Poetry',
] as const;

export const AVATAR_PRESETS = [
  { key: 'quill_navy', label: 'Quill & Ink', gradient: 'linear-gradient(135deg, #1b3164, #3a2b6d)' },
  { key: 'crescent_lavender', label: 'Moonlight Muse', gradient: 'linear-gradient(135deg, #5f459b, #cbb4f6)' },
  { key: 'sampaguita_gold', label: 'Sampaguita Verse', gradient: 'linear-gradient(135deg, #6e5218, #f2c96e)' },
  { key: 'scroll_ivory', label: 'Classic Scroll', gradient: 'linear-gradient(135deg, #3c4d6f, #91a8d0)' },
  { key: 'starlight_ink', label: 'Starlight Poet', gradient: 'linear-gradient(135deg, #192b52, #f29ab8)' },
] as const;

export const COVER_THEMES = [
  { key: 'midnight_lavender', label: 'Midnight Lavender', gradient: 'linear-gradient(135deg, #1a2252 0%, #4d2e75 55%, #8a56ac 100%)' },
  { key: 'royal_navy', label: 'Deep Navy Dusk', gradient: 'linear-gradient(135deg, #0b1630 0%, #1c3568 60%, #37579a 100%)' },
  { key: 'sampaguita_dawn', label: 'Sampaguita Dawn', gradient: 'linear-gradient(135deg, #2b234d 0%, #6d4776 55%, #c5965f 100%)' },
  { key: 'botanical_ink', label: 'Botanical Ink', gradient: 'linear-gradient(135deg, #102a38 0%, #23535e 60%, #5b8e7d 100%)' },
] as const;

export const QUOTE_BACKGROUNDS = [
  { key: 'midnight_navy', label: 'Deep Navy', style: 'linear-gradient(135deg, #0c1730 0%, #1d366b 100%)', textColor: '#F7F3EB' },
  { key: 'lavender_mist', label: 'Lavender Mist', style: 'linear-gradient(135deg, #2b204d 0%, #654798 100%)', textColor: '#FAF5FF' },
  { key: 'botanical_watercolor', label: 'Botanical Art', style: 'url(/images/img_quote_canvas_botanical.jpg) center/cover', textColor: '#1B2234' },
  { key: 'warm_parchment', label: 'Ivory Parchment', style: 'linear-gradient(135deg, #f6eedf 0%, #e7d9bf 100%)', textColor: '#1B2234' },
  { key: 'twilight_plum', label: 'Twilight Plum', style: 'linear-gradient(135deg, #32183a 0%, #7d3867 100%)', textColor: '#FFF4FA' },
] as const;

export const QUOTE_FONT_STYLES = [
  { key: 'SERIF', label: 'Playfair Editorial', fontFamily: "'Playfair Display', Georgia, serif" },
  { key: 'LITERARY', label: 'Lora Book', fontFamily: "'Lora', Georgia, serif" },
  { key: 'CALLIGRAPHY', label: 'Dancing Script', fontFamily: "'Dancing Script', cursive" },
  { key: 'MODERN', label: 'Jakarta Clean', fontFamily: "'Plus Jakarta Sans', sans-serif" },
] as const;

export const BOOK_COVER_KEYS = [
  { key: 'moonlight', label: 'Crescent Moon', src: '/images/img_book_cover_moonlight.jpg' },
  { key: 'tahanan', label: 'Tahanan Dusk', src: '/images/img_book_cover_tahanan.jpg' },
  { key: 'botanical', label: 'Botanical Ink', src: '/images/img_quote_canvas_botanical.jpg' },
  { key: 'hero', label: 'Evening Journal', src: '/images/img_hero_literary_banner.jpg' },
] as const;

export const ACTIVITY_MOOD_PRESETS = [
  '',
  'Writing a poem ✨',
  'Reading verses 📖',
  'Seeking inspiration 🌙',
  'Open to collab 🤝',
  'Quote studio mood 🎨',
] as const;

export type PostType =
  | 'POEM'
  | 'QUOTE'
  | 'QUOTE_CARD'
  | 'SHORT_STORY'
  | 'BOOK_REC'
  | 'THOUGHT'
  | 'VIDEO'
  | 'CHALLENGE_ENTRY';

export const POST_TYPE_LABELS: Record<PostType, string> = {
  POEM: 'Poem',
  QUOTE: 'Quote',
  QUOTE_CARD: 'Quote Card',
  SHORT_STORY: 'Short Story',
  BOOK_REC: 'Book Rec',
  THOUGHT: 'Thought',
  VIDEO: 'Poetry Video',
  CHALLENGE_ENTRY: 'Challenge Entry',
};

export type ReactionType = 'HEART' | 'INSPIRED' | 'TEARS' | 'APPLAUSE';

export const REACTION_OPTIONS: { type: ReactionType; label: string; emoji: string }[] = [
  { type: 'HEART', label: 'Love', emoji: '❤️' },
  { type: 'INSPIRED', label: 'Inspired', emoji: '✨' },
  { type: 'TEARS', label: 'Moved', emoji: '🥹' },
  { type: 'APPLAUSE', label: 'Applause', emoji: '👏' },
];

export type NotificationType =
  | 'FOLLOW'
  | 'LIKE'
  | 'COMMENT'
  | 'REPLY'
  | 'REPOST'
  | 'BOOK_REVIEW'
  | 'MENTION'
  | 'CHALLENGE'
  | 'FRIEND_REQUEST'
  | 'FRIEND_ACCEPT'
  | 'MESSAGE'
  | 'ANONYMOUS_MESSAGE'
  | 'VERIFICATION'
  | 'GROUP_INVITE'
  | 'GROUP_EVENT'
  | 'POEM_PERMISSION'
  | 'ADMIN_NOTICE'
  | 'HELP_SUPPORT';

export type VerifiedBadgeTier = 'NONE' | 'BLUE' | 'GOLD';

export const MESSAGE_REACTION_EMOJIS = ['❤️', '✨', '🔥', '😂', '👏', '🥹'] as const;

export const FOUNDER_PERSONAL_INTRODUCTION = `Hello! I'm Jayson Angeles, also known as JayBenta Digits.

I created ANGELRYN from a personal story and an inspiration that stayed with me for years.

There was someone I admired from Grade 7 until Grade 12. I never found the courage to tell her how I felt. Even as time passed, that story remained a part of my memories.

Instead of expressing everything through words alone, I decided to turn that inspiration into something creative.

That's one of the personal stories behind the name ANGELRYN.

I wanted to create a platform where people can express their thoughts, emotions, stories, and creativity through poetry.

Because sometimes, the words we cannot say become the stories we write.

Sincerely yours,

Jayson Angeles
AKA JayBenta Digits`;

export const FOUNDER_EDUCATION_BACKGROUND = [
  'Capo Elementary School',
  'Tangkul San Isidro Elementary School',
  'Manaring Integrated School',
  'ISAT – TESDA Diploma in Restaurant Operations Technology',
];

export const COMMUNITY_GUIDELINES = [
  'Originality & Copyright: Publish only your own original poems, stories, quotes, and books—or clearly credit public domain/authorized works.',
  "Protected Digital Books: Copying or republishing another author's book chapters without permission is strictly prohibited.",
  'Respect & Empathy: Critique literature kindly. Harassment, hate speech, bullying, and personal attacks are never tolerated.',
  'AI Transparency: Works created or refined with the ANGELRYN AI Writing Assistant are labeled AI-Assisted to honor human authorship.',
  'Safety Controls: Use Mute, Block, and Report tools anytime to protect your creative space.',
];

export interface UserProfile {
  id: string;
  userId: string;
  username: string;
  displayName: string;
  nickname?: string;
  gender?: string;
  location?: string;
  bio: string;
  favoriteCategory: string;
  avatarKey: string;
  avatarData?: string;
  coverTheme: string;
  coverData?: string;
  publicAccount: boolean;
  followersCount: number;
  followingCount: number;
  likesReceivedCount: number;
  poemsCount: number;
  booksCount: number;
  points: number;
  badges: string[];
  suspended: boolean;
  restricted?: boolean;
  featured?: boolean;
  nominatedTitle?: string;
  verifiedBadgeTier?: VerifiedBadgeTier;
  anonymousRevealUnlocked?: boolean;
  nglPrompt?: string;
  allowAnonymousMessages?: boolean;
  nglBlockedWords?: string[];
  online?: boolean;
  activityStatus?: string;
  lastActiveAt?: Timestamp | null;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface PrivateAccount {
  id: string;
  userId: string;
  email: string;
  blockedUserIds: string[];
  updatedAt?: Timestamp | null;
}

export interface Post {
  id: string;
  authorId: string;
  authorName: string;
  authorUsername: string;
  authorAvatarKey: string;
  postType: PostType;
  category: string;
  title: string;
  body: string;
  quoteBackground: string;
  quoteFontStyle: string;
  mediaType: 'NONE' | 'IMAGE' | 'VIDEO';
  mediaData?: string;
  mediaUri?: string;
  videoDurationSec: number;
  hashtags: string[];
  challengeId?: string;
  bookId?: string;
  bookTitle?: string;
  repostedFromPostId?: string;
  repostedFromAuthorId?: string;
  repostedFromAuthorName?: string;
  repostedFromAuthorUsername?: string;
  repostedFromTitle?: string;
  repostedFromBody?: string;
  aiAssisted: boolean;
  visibility: 'PUBLIC' | 'PRIVATE' | 'FOLLOWERS' | 'HIDDEN';
  featured: boolean;
  likesCount: number;
  commentsCount: number;
  sharesCount: number;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface PostComment {
  id: string;
  postId: string;
  authorId: string;
  authorName: string;
  authorUsername: string;
  parentCommentId?: string;
  body: string;
  createdAt?: Timestamp | null;
}

export interface BookmarkItem {
  id: string;
  userId: string;
  postId: string;
  postTitle: string;
  authorName: string;
  category: string;
  createdAt?: Timestamp | null;
}

export interface LikedPostItem {
  id: string;
  userId: string;
  postId: string;
  reactionType: ReactionType;
  createdAt?: Timestamp | null;
}

export interface FollowRecord {
  id: string;
  followerId: string;
  targetUserId: string;
  followerName: string;
  targetName: string;
  createdAt?: Timestamp | null;
}

export interface Book {
  id: string;
  authorId: string;
  authorName: string;
  authorUsername: string;
  title: string;
  synopsis: string;
  category: string;
  coverKey: string;
  coverData?: string;
  language?: string;
  genre?: string;
  publicationDate?: string;
  readingCategory?: string;
  fileType?: 'CHAPTERS' | 'PDF' | 'EPUB';
  fileName?: string;
  fileData?: string;
  previewText?: string;
  copyrightConfirmed?: boolean;
  chapterCount: number;
  averageRating: number;
  reviewsCount: number;
  featured: boolean;
  visibility: 'PUBLIC' | 'HIDDEN';
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface Chapter {
  id: string;
  bookId: string;
  authorId: string;
  chapterNumber: number;
  title: string;
  content: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface BookReview {
  id: string;
  bookId: string;
  userId: string;
  reviewerName: string;
  rating: number;
  comment: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface ReadingProgress {
  id: string;
  userId: string;
  bookId: string;
  bookTitle: string;
  authorName: string;
  listName: string;
  currentChapterIndex: number;
  progressPercent: number;
  updatedAt?: Timestamp | null;
}

export interface Challenge {
  id: string;
  title: string;
  promptText: string;
  challengeType: 'DAILY' | 'WEEKLY';
  requiredWords: string[];
  status: 'ACTIVE' | 'CLOSED';
  entriesCount: number;
  createdBy: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface NotificationItem {
  id: string;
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
  readStatus: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface Conversation {
  id: string;
  conversationType?: 'DIRECT' | 'GROUP';
  participantIds: string[];
  participantNames: Record<string, string>;
  lastMessageText: string;
  lastSenderId: string;
  blockedBy: string[];
  unreadBy?: string[];
  typingBy?: string[];
  pinnedBy?: string[];
  archivedBy?: string[];
  mutedBy?: string[];
  groupName?: string;
  groupDescription?: string;
  groupAnnouncement?: string;
  groupAvatarData?: string;
  inviteCode?: string;
  createdBy?: string;
  adminIds?: string[];
  moderatorIds?: string[];
  featuredGroup?: boolean;
  pinnedMessageId?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface DirectMessage {
  id: string;
  conversationId: string;
  senderId: string;
  senderName: string;
  senderUsername?: string;
  senderAvatarKey?: string;
  senderAvatarData?: string;
  participantIds: string[];
  text: string;
  messageType?: 'TEXT' | 'IMAGE' | 'VIDEO' | 'DOCUMENT' | 'VOICE' | 'VOICE_POETRY' | 'SYSTEM';
  mediaData?: string;
  mediaUri?: string;
  documentName?: string;
  documentMimeType?: string;
  documentData?: string;
  audioData?: string;
  audioDurationSec?: number;
  voiceTitle?: string;
  replyToMessageId?: string;
  replyToText?: string;
  replyToSenderName?: string;
  reactions?: Record<string, string[]>;
  mentionUserIds?: string[];
  readBy?: string[];
  pinned?: boolean;
  edited?: boolean;
  sharedPostId?: string;
  sharedPostTitle?: string;
  sharedPostExcerpt?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface GroupPoll {
  id: string;
  conversationId: string;
  creatorId: string;
  creatorName: string;
  question: string;
  options: string[];
  allowMultiple: boolean;
  isAnonymous: boolean;
  closesAtMs: number;
  closed: boolean;
  votesByUser: Record<string, number[]>;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface FriendRequest {
  id: string;
  fromUserId: string;
  fromName: string;
  fromUsername: string;
  fromAvatarKey: string;
  toUserId: string;
  toName: string;
  toUsername: string;
  toAvatarKey: string;
  status: 'PENDING' | 'ACCEPTED' | 'DECLINED';
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface Friendship {
  id: string;
  userIds: string[];
  userNames: Record<string, string>;
  createdAt?: Timestamp | null;
}

export interface AnonymousMessage {
  id: string;
  recipientId: string;
  recipientUsername?: string;
  recipientName?: string;
  promptQuestion?: string;
  messageText: string;
  blocked: boolean;
  repliedText?: string;
  repliedAt?: Timestamp | null;
  isSharedAsPost: boolean;
  senderConsentedReveal: boolean;
  identityRevealed: boolean;
  revealedSenderId?: string;
  revealedSenderName?: string;
  revealedSenderUsername?: string;
  revealedSenderAvatarKey?: string;
  moderationStatus?: 'ACTIVE' | 'UNDER_REVIEW' | 'REMOVED';
  adminSafetyNote?: string;
  safetyDigest?: string;
  needsHelp?: boolean;
  angelVerified?: boolean;
  angelHelpSummary?: string;
  helpTicketId?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface AnonSafetyAudit {
  id: string;
  messageId: string;
  senderId: string;
  senderName: string;
  senderUsername: string;
  senderAvatarKey: string;
  needsHelp: boolean;
  angelVerified: boolean;
  angelSummary: string;
  createdAt?: Timestamp | null;
}

export interface HelpTicket {
  id: string;
  requesterId: string;
  requesterName: string;
  requesterUsername: string;
  requesterAvatarKey: string;
  sourceType: 'SETTINGS_HELP' | 'ANONYMOUS_HELP';
  relatedAnonMessageId?: string;
  subject: string;
  initialConcern: string;
  category: string;
  urgency: 'NORMAL' | 'HIGH' | 'URGENT';
  angelVerified: boolean;
  angelReply: string;
  angelSummary: string;
  status: 'VERIFIED_FOR_FOUNDER' | 'IN_PROGRESS' | 'RESOLVED';
  lastMessageText: string;
  lastSenderId: string;
  unreadByFounder: boolean;
  unreadByUser: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface HelpChatMessage {
  id: string;
  ticketId: string;
  requesterId: string;
  senderId: string;
  senderName: string;
  senderRole: 'USER' | 'ANGEL_AI' | 'FOUNDER';
  text: string;
  createdAt?: Timestamp | null;
}

export interface VerificationRequest {
  id: string;
  userId: string;
  username?: string;
  displayName?: string;
  featureType: 'BLUE_BADGE' | 'ANON_IDENTITY_REVEAL';
  amountPhp: number;
  paymentMethod: 'GCASH' | 'STAPAY';
  transactionReference: string;
  proofImageData: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  adminNote?: string;
  reviewedBy?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
  reviewedAt?: Timestamp | null;
}

export interface PaymentConfig {
  id: string;
  gcashQrData?: string;
  gcashAccountName?: string;
  stapayQrData?: string;
  stapayAccountName?: string;
  instructions: string;
  feeAmountPhp: number;
  updatedAt?: Timestamp | null;
}

export interface AnnouncementItem {
  id: string;
  title: string;
  body: string;
  active: boolean;
  authorName: string;
  createdAt?: Timestamp | null;
}

export interface ReportItem {
  id: string;
  reporterId: string;
  targetType: 'POST' | 'USER' | 'COMMENT' | 'MESSAGE' | 'ANON_MESSAGE' | 'GROUP';
  targetId: string;
  targetOwnerId: string;
  reason: string;
  status: 'OPEN' | 'RESOLVED' | 'DISMISSED';
  adminNote?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface LiveRoom {
  id: string;
  title: string;
  category: string;
  roomType: 'SOLO' | 'PK_BATTLE';
  status: 'WAITING_OPPONENT' | 'LIVE' | 'ENDED';
  hostId: string;
  hostName: string;
  hostUsername: string;
  hostAvatarKey: string;
  hostVerse: string;
  hostScore: number;
  opponentId: string;
  opponentName: string;
  opponentUsername: string;
  opponentAvatarKey: string;
  opponentVerse: string;
  opponentScore: number;
  roundDurationSec: number;
  battleStartedAtMs: number;
  battleEndsAtMs: number;
  viewerCount: number;
  likesCount: number;
  winnerSide: '' | 'HOST' | 'OPPONENT' | 'DRAW';
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface LiveChatMessage {
  id: string;
  roomId: string;
  senderId: string;
  senderName: string;
  senderAvatarKey: string;
  messageType: 'CHAT' | 'GIFT' | 'SYSTEM';
  targetSide: '' | 'HOST' | 'OPPONENT';
  text: string;
  createdAt?: Timestamp | null;
}

export interface AiQuizQuestion {
  question: string;
  options: string[];
  correctIndex: number;
  explanation: string;
}

export interface AiQuizGame {
  title: string;
  topic: string;
  difficulty: string;
  questions: AiQuizQuestion[];
}

export function isUserOnline(user?: UserProfile | null): boolean {
  if (!user || !user.online) return false;
  if (!user.lastActiveAt) return true;
  const ms = user.lastActiveAt.toDate().getTime();
  return Date.now() - ms <= 5 * 60 * 1000;
}

export function formatRelativeTime(ts?: Timestamp | null): string {
  if (!ts) return 'Just now';
  const sec = Math.max(0, Math.floor((Date.now() - ts.toDate().getTime()) / 1000));
  if (sec < 60) return 'Just now';
  if (sec < 3600) return `${Math.floor(sec / 60)}m ago`;
  if (sec < 86400) return `${Math.floor(sec / 3600)}h ago`;
  if (sec < 604800) return `${Math.floor(sec / 86400)}d ago`;
  return `${Math.floor(sec / 604800)}w ago`;
}

export function formatDateTime(ts?: Timestamp | null): string {
  if (!ts) return 'Just now';
  return ts.toDate().toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

export function getBookCoverSrc(coverKey?: string, coverData?: string): string {
  if (coverData && coverData.startsWith('data:image/')) return coverData;
  return BOOK_COVER_KEYS.find((k) => k.key === coverKey)?.src ?? '/images/img_book_cover_moonlight.jpg';
}

export function getAvatarGradient(avatarKey?: string): string {
  return AVATAR_PRESETS.find((a) => a.key === avatarKey)?.gradient ?? AVATAR_PRESETS[0].gradient;
}

export function getCoverGradient(coverTheme?: string): string {
  return COVER_THEMES.find((c) => c.key === coverTheme)?.gradient ?? COVER_THEMES[0].gradient;
}

export function buildConversationTitle(
  conv: Conversation,
  currentUserId: string,
  writersById: Record<string, UserProfile>
): string {
  if (conv.conversationType === 'GROUP') return conv.groupName?.trim() || 'Literary Circle';
  const otherUid = conv.participantIds.find((id) => id !== currentUserId) ?? '';
  return writersById[otherUid]?.displayName || conv.participantNames[otherUid] || 'Writer';
}
