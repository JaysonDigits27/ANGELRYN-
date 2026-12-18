import {
  addDoc,
  collection,
  collectionGroup,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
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
  type AnonSafetyAudit,
  type AnonymousMessage,
  type Conversation,
  type DirectMessage,
  type GroupPoll,
  type HelpChatMessage,
  type HelpTicket,
  type PaymentConfig,
  type ReportItem,
  type UserProfile,
  type VerifiedBadgeTier,
  type VerificationRequest,
} from '../types/models';
import { cleanObj, deterministicPairId, emitNotification } from './socialAndBooksService';

export function subscribeConversations(uid: string, cb: (convs: Conversation[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'conversations'), where('participantIds', 'array-contains', uid), limit(80));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<Conversation, 'id'>), id: d.id }));
      list.sort((a, b) => (b.updatedAt?.toDate().getTime() ?? 0) - (a.updatedAt?.toDate().getTime() ?? 0));
      cb(list);
    },
    (err) => console.warn('[ANGELRYN] subscribeConversations error:', err)
  );
}

export function subscribeFeaturedGroups(cb: (groups: Conversation[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'conversations'), where('featuredGroup', '==', true), limit(25));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<Conversation, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeFeaturedGroups error:', err)
  );
}

export function subscribePublicCommunities(cb: (groups: Conversation[]) => void): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(
    collection(db, 'conversations'),
    where('inviteCode', '!=', ''),
    limit(40)
  );
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs
        .map((d) => ({ ...(d.data() as Omit<Conversation, 'id'>), id: d.id }))
        .filter((c) => c.conversationType === 'GROUP' && Boolean(c.inviteCode));
      list.sort((a, b) => {
        if (Boolean(a.featuredGroup) !== Boolean(b.featuredGroup)) return a.featuredGroup ? -1 : 1;
        return b.participantIds.length - a.participantIds.length;
      });
      cb(list);
    },
    () => cb([])
  );
}

export async function fetchCommunityByInviteCode(code: string): Promise<Conversation | null> {
  if (!db || !code.trim()) return null;
  const cleanCode = code.trim().toUpperCase();
  const q = query(collection(db, 'conversations'), where('inviteCode', '==', cleanCode), limit(1));
  const snap = await getDocs(q);
  if (snap.empty) return null;
  const d = snap.docs[0];
  return { ...(d.data() as Omit<Conversation, 'id'>), id: d.id };
}

export async function fetchConversationById(conversationId: string): Promise<Conversation | null> {
  if (!db || !conversationId) return null;
  const snap = await getDoc(doc(db, 'conversations', conversationId)).catch(() => null);
  return snap && snap.exists()
    ? { ...(snap.data() as Omit<Conversation, 'id'>), id: snap.id }
    : null;
}

export async function inviteWriterToCommunity(
  sender: UserProfile,
  conv: Conversation,
  target: UserProfile
): Promise<void> {
  if (!db || target.userId === sender.userId) return;
  await emitNotification({
    recipientId: target.userId,
    actorId: sender.userId,
    actorName: sender.displayName,
    actorUsername: sender.username,
    actorAvatarKey: sender.avatarKey,
    actorAvatarData: sender.avatarData,
    type: 'GROUP_INVITE',
    message: `invited you to join "${conv.groupName || 'ANGELRYN Community'}"`,
    targetId: conv.id,
    secondaryTargetId: conv.inviteCode,
  });
}

export async function openOrCreateDirectConversation(
  me: UserProfile,
  target: UserProfile
): Promise<string> {
  if (!db) throw new Error('Database not configured');
  const convId = deterministicPairId(me.userId, target.userId);
  const convRef = doc(db, 'conversations', convId);
  const snap = await getDoc(convRef);
  if (!snap.exists()) {
    await setDoc(convRef, {
      conversationType: 'DIRECT',
      participantIds: [me.userId, target.userId],
      participantNames: {
        [me.userId]: me.displayName,
        [target.userId]: target.displayName,
      },
      lastMessageText: '',
      lastSenderId: '',
      blockedBy: [],
      unreadBy: [],
      typingBy: [],
      pinnedBy: [],
      archivedBy: [],
      mutedBy: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
  return convId;
}

export async function createGroupConversation(
  creator: UserProfile,
  groupName: string,
  groupDescription: string,
  memberUsers: UserProfile[]
): Promise<string> {
  if (!db) throw new Error('Database not configured');
  const participantMap = new Map<string, string>();
  participantMap.set(creator.userId, creator.displayName);
  for (const m of memberUsers) {
    participantMap.set(m.userId, m.displayName);
  }
  const inviteCode = `ANG-${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
  const ref = await addDoc(collection(db, 'conversations'), {
    conversationType: 'GROUP',
    participantIds: Array.from(participantMap.keys()),
    participantNames: Object.fromEntries(participantMap),
    lastMessageText: `${creator.displayName} created the circle "${groupName.trim()}"`,
    lastSenderId: creator.userId,
    blockedBy: [],
    unreadBy: [],
    typingBy: [],
    pinnedBy: [],
    archivedBy: [],
    mutedBy: [],
    groupName: groupName.trim().slice(0, 80),
    groupDescription: groupDescription.trim().slice(0, 400),
    groupAnnouncement: '',
    inviteCode,
    createdBy: creator.userId,
    adminIds: [creator.userId],
    moderatorIds: [],
    featuredGroup: false,
    pinnedMessageId: '',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await Promise.all(
    memberUsers
      .filter((m) => m.userId !== creator.userId)
      .map((m) =>
        emitNotification({
          recipientId: m.userId,
          actorId: creator.userId,
          actorName: creator.displayName,
          actorUsername: creator.username,
          actorAvatarKey: creator.avatarKey,
          actorAvatarData: creator.avatarData,
          type: 'GROUP_INVITE',
          message: `added you to the community "${groupName.trim()}"`,
          targetId: ref.id,
          secondaryTargetId: inviteCode,
        }).catch(() => undefined)
      )
  );
  return ref.id;
}

export async function joinGroupByInviteCode(me: UserProfile, code: string): Promise<string> {
  if (!db) throw new Error('Database not configured');
  const cleanCode = code.trim().toUpperCase();
  const q = query(collection(db, 'conversations'), where('inviteCode', '==', cleanCode), limit(1));
  const snap = await getDocs(q);
  if (snap.empty) throw new Error('No literary circle found with that invite code.');
  const docSnap = snap.docs[0];
  const conv = docSnap.data() as Conversation;
  if (!conv.participantIds.includes(me.userId)) {
    await updateDoc(docSnap.ref, {
      participantIds: [...conv.participantIds, me.userId],
      participantNames: { ...conv.participantNames, [me.userId]: me.displayName },
      updatedAt: serverTimestamp(),
    });
  }
  return docSnap.id;
}

export function subscribeConversationMessages(
  conversationId: string,
  cb: (msgs: DirectMessage[]) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(
    collection(db, 'conversations', conversationId, 'messages'),
    orderBy('createdAt', 'asc'),
    limit(150)
  );
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<DirectMessage, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeConversationMessages error:', err)
  );
}

export function subscribeConversationPolls(
  conversationId: string,
  cb: (polls: GroupPoll[]) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(
    collection(db, 'conversations', conversationId, 'polls'),
    orderBy('createdAt', 'desc'),
    limit(20)
  );
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<GroupPoll, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeConversationPolls error:', err)
  );
}

export async function sendMessengerMessage(
  sender: UserProfile,
  conv: Conversation,
  params: {
    text: string;
    messageType?: DirectMessage['messageType'];
    mediaData?: string;
    documentName?: string;
    documentMimeType?: string;
    documentData?: string;
    audioData?: string;
    audioDurationSec?: number;
    voiceTitle?: string;
    replyTo?: DirectMessage | null;
    mentionUserIds?: string[];
  }
): Promise<void> {
  if (!db) return;
  const msgType = params.messageType || 'TEXT';
  const safeText = params.text.trim() || (msgType === 'IMAGE' ? 'Shared a photo' : msgType === 'DOCUMENT' ? params.documentName || 'Shared a file' : msgType === 'VOICE' ? 'Voice message' : 'Message');
  await addDoc(
    collection(db, 'conversations', conv.id, 'messages'),
    cleanObj({
      conversationId: conv.id,
      senderId: sender.userId,
      senderName: sender.displayName.slice(0, 80),
      senderUsername: sender.username.slice(0, 40),
      senderAvatarKey: sender.avatarKey || 'quill_navy',
      senderAvatarData:
        sender.avatarData && sender.avatarData.length <= 190_000 ? sender.avatarData : undefined,
      participantIds: conv.participantIds,
      text: safeText.slice(0, 3000),
      messageType: msgType,
      mediaData: params.mediaData,
      documentName: params.documentName?.slice(0, 160),
      documentMimeType: params.documentMimeType?.slice(0, 120),
      documentData: params.documentData,
      audioData: params.audioData,
      audioDurationSec: params.audioDurationSec ?? 0,
      voiceTitle: params.voiceTitle?.slice(0, 120),
      replyToMessageId: params.replyTo?.id,
      replyToText: params.replyTo?.text.slice(0, 280),
      replyToSenderName: params.replyTo?.senderName.slice(0, 80),
      reactions: {},
      mentionUserIds: (params.mentionUserIds ?? []).slice(0, 50),
      readBy: [sender.userId],
      pinned: false,
      edited: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  const others = conv.participantIds.filter((id) => id !== sender.userId);
  await updateDoc(doc(db, 'conversations', conv.id), {
    lastMessageText: `${sender.displayName.split(' ')[0]}: ${safeText}`.slice(0, 450),
    lastSenderId: sender.userId,
    unreadBy: others,
    typingBy: (conv.typingBy || []).filter((id) => id !== sender.userId),
    updatedAt: serverTimestamp(),
  });

  if (conv.conversationType !== 'GROUP') {
    await Promise.all(
      others.map((recipientId) =>
        emitNotification({
          recipientId,
          actorId: sender.userId,
          actorName: sender.displayName,
          actorUsername: sender.username,
          actorAvatarKey: sender.avatarKey,
          actorAvatarData: sender.avatarData,
          type: 'MESSAGE',
          message: safeText.slice(0, 140),
          targetId: conv.id,
        }).catch(() => undefined)
      )
    );
  }
}

export async function editMessengerMessage(
  conversationId: string,
  messageId: string,
  newText: string
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'conversations', conversationId, 'messages', messageId), {
    text: newText.trim().slice(0, 3000),
    edited: true,
    updatedAt: serverTimestamp(),
  });
}

export async function unsendMessengerMessage(conversationId: string, messageId: string): Promise<void> {
  if (!db) return;
  await deleteDoc(doc(db, 'conversations', conversationId, 'messages', messageId));
}

export async function toggleMessageReaction(
  conversationId: string,
  msg: DirectMessage,
  emoji: string,
  uid: string
): Promise<void> {
  if (!db) return;
  const reactions = { ...(msg.reactions || {}) };
  const currentList = [...(reactions[emoji] || [])];
  if (currentList.includes(uid)) {
    const next = currentList.filter((id) => id !== uid);
    if (next.length === 0) delete reactions[emoji];
    else reactions[emoji] = next;
  } else {
    reactions[emoji] = [...currentList, uid];
  }
  await updateDoc(doc(db, 'conversations', conversationId, 'messages', msg.id), {
    reactions,
    updatedAt: serverTimestamp(),
  });
}

export async function toggleMessagePin(
  conversationId: string,
  msg: DirectMessage
): Promise<void> {
  if (!db) return;
  const nextPinned = !msg.pinned;
  await updateDoc(doc(db, 'conversations', conversationId, 'messages', msg.id), {
    pinned: nextPinned,
    updatedAt: serverTimestamp(),
  });
  await updateDoc(doc(db, 'conversations', conversationId), {
    pinnedMessageId: nextPinned ? msg.id : '',
    updatedAt: serverTimestamp(),
  });
}

export async function markConversationReadAndTyping(
  conv: Conversation,
  uid: string,
  isTyping?: boolean
): Promise<void> {
  if (!db) return;
  const needsUnreadClear = (conv.unreadBy || []).includes(uid);
  const currentTyping = conv.typingBy || [];
  const typingChanged = isTyping !== undefined && currentTyping.includes(uid) !== isTyping;
  if (!needsUnreadClear && !typingChanged) return;

  const updates: Record<string, unknown> = { updatedAt: serverTimestamp() };
  if (needsUnreadClear) {
    updates.unreadBy = (conv.unreadBy || []).filter((id) => id !== uid);
  }
  if (typingChanged) {
    updates.typingBy = isTyping
      ? Array.from(new Set([...currentTyping, uid]))
      : currentTyping.filter((id) => id !== uid);
  }
  await updateDoc(doc(db, 'conversations', conv.id), updates).catch(() => undefined);
}

export async function toggleConversationFlag(
  conv: Conversation,
  field: 'pinnedBy' | 'archivedBy' | 'mutedBy' | 'blockedBy',
  uid: string
): Promise<void> {
  if (!db) return;
  const arr = [...(conv[field] || [])];
  const next = arr.includes(uid) ? arr.filter((x) => x !== uid) : [...arr, uid];
  await updateDoc(doc(db, 'conversations', conv.id), {
    [field]: next,
    updatedAt: serverTimestamp(),
  });
}

export async function createGroupPoll(
  creator: UserProfile,
  conversationId: string,
  question: string,
  options: string[],
  allowMultiple: boolean,
  isAnonymous: boolean
): Promise<void> {
  if (!db) return;
  await addDoc(collection(db, 'conversations', conversationId, 'polls'), {
    conversationId,
    creatorId: creator.userId,
    creatorName: creator.displayName.slice(0, 80),
    question: question.trim().slice(0, 250),
    options: options.map((o) => o.trim()).filter(Boolean).slice(0, 8),
    allowMultiple,
    isAnonymous,
    closesAtMs: Date.now() + 86_400_000,
    closed: false,
    votesByUser: {},
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function voteGroupPoll(
  conversationId: string,
  poll: GroupPoll,
  uid: string,
  optionIdx: number
): Promise<void> {
  if (!db || poll.closed || (poll.votesByUser && poll.votesByUser[uid])) return;
  const pollRef = doc(db, 'conversations', conversationId, 'polls', poll.id);
  await runTransaction(db, async (tx) => {
    const snap = await tx.get(pollRef);
    if (!snap.exists()) return;
    const votes = { ...(snap.data().votesByUser || {}) } as Record<string, number[]>;
    if (votes[uid]) return;
    votes[uid] = [optionIdx];
    tx.update(pollRef, {
      votesByUser: votes,
      updatedAt: serverTimestamp(),
    });
  });
}

export function subscribeAnonymousInbox(
  recipientId: string,
  cb: (msgs: AnonymousMessage[]) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'anonymous_messages'), where('recipientId', '==', recipientId), limit(80));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<AnonymousMessage, 'id'>), id: d.id }));
      list.sort((a, b) => (b.createdAt?.toDate().getTime() ?? 0) - (a.createdAt?.toDate().getTime() ?? 0));
      cb(list);
    },
    (err) => console.warn('[ANGELRYN] subscribeAnonymousInbox error:', err)
  );
}

export async function sendAnonymousWhisper(
  sender: UserProfile,
  recipient: UserProfile,
  messageText: string,
  senderConsentedReveal: boolean,
  needsHelp: boolean,
  angelSummary = ''
): Promise<void> {
  if (!db) return;
  const msgRef = await addDoc(
    collection(db, 'anonymous_messages'),
    cleanObj({
      recipientId: recipient.userId,
      recipientUsername: recipient.username,
      recipientName: recipient.displayName,
      promptQuestion: recipient.nglPrompt || DEFAULT_NGL_PROMPT,
      messageText: messageText.trim().slice(0, 1500),
      blocked: false,
      repliedText: '',
      isSharedAsPost: false,
      senderConsentedReveal,
      identityRevealed: false,
      revealedSenderId: senderConsentedReveal ? sender.userId : '',
      revealedSenderName: senderConsentedReveal ? sender.displayName : '',
      revealedSenderUsername: senderConsentedReveal ? sender.username : '',
      revealedSenderAvatarKey: senderConsentedReveal ? sender.avatarKey : 'quill_navy',
      moderationStatus: 'ACTIVE',
      adminSafetyNote: '',
      needsHelp,
      angelVerified: needsHelp,
      angelHelpSummary: angelSummary.slice(0, 500),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Encrypted-access Founder-only safety audit
  await setDoc(doc(db, 'anonymous_messages', msgRef.id, 'safety_audit', sender.userId), {
    messageId: msgRef.id,
    senderId: sender.userId,
    senderName: sender.displayName.slice(0, 80),
    senderUsername: sender.username.slice(0, 40),
    senderAvatarKey: sender.avatarKey || 'quill_navy',
    needsHelp,
    angelVerified: needsHelp,
    angelSummary: angelSummary.slice(0, 500),
    createdAt: serverTimestamp(),
  });

  await emitNotification({
    recipientId: recipient.userId,
    actorId: 'anonymous',
    actorName: 'Anonymous Whisper',
    type: 'ANONYMOUS_MESSAGE',
    message: `New whisper: "${messageText.trim().slice(0, 90)}"`,
    targetId: msgRef.id,
  }).catch(() => undefined);

  if (needsHelp) {
    await createAngelHelpTicket(
      sender,
      'Anonymous Whisper Help Request',
      messageText.trim(),
      'ANONYMOUS_HELP',
      angelSummary || 'Angel verified this anonymous sender requested Founder assistance.',
      msgRef.id
    );
  }
}

export async function replyOrUpdateAnonymousWhisper(
  msgId: string,
  updates: Partial<Pick<AnonymousMessage, 'blocked' | 'repliedText' | 'isSharedAsPost' | 'identityRevealed'>>
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'anonymous_messages', msgId), {
    ...cleanObj(updates as Record<string, unknown>),
    ...(updates.repliedText !== undefined ? { repliedAt: serverTimestamp() } : {}),
    updatedAt: serverTimestamp(),
  });
}

export function subscribePaymentConfig(cb: (cfg: PaymentConfig | null) => void): Unsubscribe {
  if (!db) return () => undefined;
  return onSnapshot(
    doc(db, 'payment_config', 'official'),
    (snap) => {
      cb(snap.exists() ? { ...(snap.data() as Omit<PaymentConfig, 'id'>), id: snap.id } : null);
    },
    (err) => console.warn('[ANGELRYN] subscribePaymentConfig error:', err)
  );
}

export function subscribeMyVerificationRequests(
  uid: string,
  cb: (reqs: VerificationRequest[]) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'verification_requests'), where('userId', '==', uid));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<VerificationRequest, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeMyVerificationRequests error:', err)
  );
}

export async function submitVerificationRequest(
  user: UserProfile,
  featureType: 'BLUE_BADGE' | 'ANON_IDENTITY_REVEAL',
  paymentMethod: 'GCASH' | 'STAPAY',
  transactionReference: string,
  proofImageData: string
): Promise<void> {
  if (!db) return;
  const reqId = `${user.userId}_${featureType}`;
  await setDoc(doc(db, 'verification_requests', reqId), {
    userId: user.userId,
    username: user.username.slice(0, 40),
    displayName: user.displayName.slice(0, 80),
    featureType,
    amountPhp: 49,
    paymentMethod,
    transactionReference: transactionReference.trim().slice(0, 80),
    proofImageData,
    status: 'PENDING',
    adminNote: '',
    reviewedBy: '',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export function subscribeHelpTickets(
  uid: string,
  isAdmin: boolean,
  cb: (tickets: HelpTicket[]) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = isAdmin
    ? query(collection(db, 'help_tickets'), orderBy('updatedAt', 'desc'), limit(60))
    : query(collection(db, 'help_tickets'), where('requesterId', '==', uid), limit(40));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs.map((d) => ({ ...(d.data() as Omit<HelpTicket, 'id'>), id: d.id }));
      list.sort((a, b) => (b.updatedAt?.toDate().getTime() ?? 0) - (a.updatedAt?.toDate().getTime() ?? 0));
      cb(list);
    },
    (err) => console.warn('[ANGELRYN] subscribeHelpTickets error:', err)
  );
}

export function subscribeHelpMessages(
  ticketId: string,
  cb: (msgs: HelpChatMessage[]) => void
): Unsubscribe {
  if (!db) return () => undefined;
  const q = query(collection(db, 'help_tickets', ticketId, 'messages'), orderBy('createdAt', 'asc'));
  return onSnapshot(
    q,
    (snap) => {
      cb(snap.docs.map((d) => ({ ...(d.data() as Omit<HelpChatMessage, 'id'>), id: d.id })));
    },
    (err) => console.warn('[ANGELRYN] subscribeHelpMessages error:', err)
  );
}

export async function createAngelHelpTicket(
  requester: UserProfile,
  subject: string,
  concern: string,
  sourceType: 'SETTINGS_HELP' | 'ANONYMOUS_HELP' = 'SETTINGS_HELP',
  angelSummaryInput = '',
  relatedAnonMessageId?: string
): Promise<string> {
  if (!db) throw new Error('Database not configured');
  const angelReply =
    'Hello! I am Angel, your ANGELRYN AI Support Assistant. I have verified your help request and forwarded a clear summary directly to our Founder inbox.';
  const ref = await addDoc(
    collection(db, 'help_tickets'),
    cleanObj({
      requesterId: requester.userId,
      requesterName: requester.displayName.slice(0, 80),
      requesterUsername: requester.username.slice(0, 40),
      requesterAvatarKey: requester.avatarKey || 'quill_navy',
      sourceType,
      relatedAnonMessageId,
      subject: subject.trim().slice(0, 160),
      initialConcern: concern.trim().slice(0, 2000),
      category: sourceType === 'ANONYMOUS_HELP' ? 'ANONYMOUS_CARE' : 'ACCOUNT_SUPPORT',
      urgency: 'HIGH',
      angelVerified: true,
      angelReply,
      angelSummary: (angelSummaryInput || concern).slice(0, 600),
      status: 'VERIFIED_FOR_FOUNDER',
      lastMessageText: concern.trim().slice(0, 2000),
      lastSenderId: requester.userId,
      unreadByFounder: true,
      unreadByUser: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await addDoc(collection(db, 'help_tickets', ref.id, 'messages'), {
    ticketId: ref.id,
    requesterId: requester.userId,
    senderId: requester.userId,
    senderName: requester.displayName.slice(0, 80),
    senderRole: 'USER',
    text: concern.trim().slice(0, 2500),
    createdAt: serverTimestamp(),
  });
  await addDoc(collection(db, 'help_tickets', ref.id, 'messages'), {
    ticketId: ref.id,
    requesterId: requester.userId,
    senderId: 'angel_assistant',
    senderName: 'AI Assistant (Angel)',
    senderRole: 'ANGEL_AI',
    text: angelReply,
    createdAt: serverTimestamp(),
  });
  return ref.id;
}

export async function sendHelpChatMessage(
  ticket: HelpTicket,
  sender: UserProfile,
  senderRole: 'USER' | 'FOUNDER',
  text: string
): Promise<void> {
  if (!db) return;
  await addDoc(collection(db, 'help_tickets', ticket.id, 'messages'), {
    ticketId: ticket.id,
    requesterId: ticket.requesterId,
    senderId: sender.userId,
    senderName: sender.displayName.slice(0, 80),
    senderRole,
    text: text.trim().slice(0, 2500),
    createdAt: serverTimestamp(),
  });
  await updateDoc(doc(db, 'help_tickets', ticket.id), {
    status: 'IN_PROGRESS',
    lastMessageText: text.trim().slice(0, 2000),
    lastSenderId: sender.userId,
    unreadByFounder: senderRole === 'USER',
    unreadByUser: senderRole === 'FOUNDER',
    updatedAt: serverTimestamp(),
  });
}

// Founder Control Panel Queries & Actions (only active when isAdmin === true)
export function subscribeFounderModerationData(
  isAdmin: boolean,
  cb: (data: {
    reports: ReportItem[];
    verifications: VerificationRequest[];
    audits: AnonSafetyAudit[];
    anonMessages: AnonymousMessage[];
  }) => void
): Unsubscribe {
  if (!db || !isAdmin) return () => undefined;
  let reports: ReportItem[] = [];
  let verifications: VerificationRequest[] = [];
  let audits: AnonSafetyAudit[] = [];
  let anonMessages: AnonymousMessage[] = [];
  const emit = () => cb({ reports, verifications, audits, anonMessages });

  const u1 = onSnapshot(
    query(collection(db, 'reports'), limit(80)),
    (snap) => {
      reports = snap.docs.map((d) => ({ ...(d.data() as Omit<ReportItem, 'id'>), id: d.id }));
      emit();
    },
    (err) => console.warn('[ANGELRYN] admin reports error:', err)
  );
  const u2 = onSnapshot(
    query(collection(db, 'verification_requests'), limit(80)),
    (snap) => {
      verifications = snap.docs.map((d) => ({
        ...(d.data() as Omit<VerificationRequest, 'id'>),
        id: d.id,
      }));
      emit();
    },
    (err) => console.warn('[ANGELRYN] admin verifications error:', err)
  );
  const u3 = onSnapshot(
    query(collectionGroup(db, 'safety_audit'), limit(80)),
    (snap) => {
      audits = snap.docs.map((d) => ({ ...(d.data() as Omit<AnonSafetyAudit, 'id'>), id: d.id }));
      emit();
    },
    (err) => console.warn('[ANGELRYN] admin safety_audit error:', err)
  );
  const u4 = onSnapshot(
    query(collection(db, 'anonymous_messages'), limit(80)),
    (snap) => {
      anonMessages = snap.docs.map((d) => ({
        ...(d.data() as Omit<AnonymousMessage, 'id'>),
        id: d.id,
      }));
      emit();
    },
    (err) => console.warn('[ANGELRYN] admin anonymous_messages error:', err)
  );
  return () => {
    u1();
    u2();
    u3();
    u4();
  };
}

export async function founderGrantBadge(userId: string, tier: VerifiedBadgeTier): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'users', userId), {
    verifiedBadgeTier: tier,
    updatedAt: serverTimestamp(),
  });
}

export async function founderNominateFeatureWriter(
  userId: string,
  featured: boolean,
  nominatedTitle: string
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'users', userId), {
    featured,
    nominatedTitle: nominatedTitle.trim().slice(0, 80),
    updatedAt: serverTimestamp(),
  });
}

export async function founderToggleUserRestriction(
  userId: string,
  suspended: boolean,
  restricted: boolean
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'users', userId), {
    suspended,
    restricted,
    updatedAt: serverTimestamp(),
  });
}

export async function founderFeatureContent(
  collectionName: 'posts' | 'books',
  docId: string,
  featured: boolean
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, collectionName, docId), {
    featured,
    updatedAt: serverTimestamp(),
  });
}

export async function founderCreateAnnouncement(title: string, body: string): Promise<void> {
  if (!db) return;
  await addDoc(collection(db, 'announcements'), {
    title: title.trim().slice(0, 140),
    body: body.trim().slice(0, 1500),
    active: true,
    authorName: 'Jayson Angeles AKA JayBenta Digits',
    createdAt: serverTimestamp(),
  });
}

export async function founderReviewVerification(
  reviewerUid: string,
  req: VerificationRequest,
  approve: boolean,
  adminNote: string
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'verification_requests', req.id), {
    status: approve ? 'APPROVED' : 'REJECTED',
    adminNote: adminNote.trim().slice(0, 400),
    reviewedBy: reviewerUid,
    reviewedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  if (approve) {
    if (req.featureType === 'BLUE_BADGE') {
      await updateDoc(doc(db, 'users', req.userId), {
        verifiedBadgeTier: 'BLUE',
        updatedAt: serverTimestamp(),
      });
    } else {
      await updateDoc(doc(db, 'users', req.userId), {
        anonymousRevealUnlocked: true,
        updatedAt: serverTimestamp(),
      });
    }
  }
}

export async function founderResolveReport(
  reportId: string,
  status: 'RESOLVED' | 'DISMISSED',
  adminNote: string
): Promise<void> {
  if (!db) return;
  await updateDoc(doc(db, 'reports', reportId), {
    status,
    adminNote: adminNote.trim().slice(0, 500),
    updatedAt: serverTimestamp(),
  });
}

export async function submitReport(
  reporterId: string,
  targetType: ReportItem['targetType'],
  targetId: string,
  targetOwnerId: string,
  reason: string
): Promise<void> {
  if (!db) return;
  await addDoc(collection(db, 'reports'), {
    reporterId,
    targetType,
    targetId: targetId.slice(0, 128),
    targetOwnerId: targetOwnerId.slice(0, 128),
    reason: reason.trim().slice(0, 500),
    status: 'OPEN',
    adminNote: '',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function blockWriter(
  uid: string,
  currentBlocked: string[],
  targetUserId: string
): Promise<void> {
  if (!db || uid === targetUserId) return;
  const next = currentBlocked.includes(targetUserId)
    ? currentBlocked.filter((id) => id !== targetUserId)
    : [...currentBlocked, targetUserId];
  await updateDoc(doc(db, 'users', uid, 'private', 'account'), {
    blockedUserIds: next,
    updatedAt: serverTimestamp(),
  });
}
