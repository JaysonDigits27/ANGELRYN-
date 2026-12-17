import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Archive,
  ArrowLeft,
  BarChart2,
  Ban,
  BellOff,
  CheckCheck,
  Copy,
  Edit3,
  FileText,
  Image as ImageIcon,
  Info,
  Mic,
  Paperclip,
  Pin,
  Plus,
  Reply,
  Search,
  Send,
  Square,
  Trash2,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { fileToCompressedImageDataUrl, fileToGenericDataUrl } from '../lib/firebase';
import {
  createGroupConversation,
  createGroupPoll,
  editMessengerMessage,
  inviteWriterToCommunity,
  joinGroupByInviteCode,
  markConversationReadAndTyping,
  openOrCreateDirectConversation,
  sendMessengerMessage,
  subscribeConversationMessages,
  subscribeConversationPolls,
  toggleConversationFlag,
  toggleMessagePin,
  toggleMessageReaction,
  unsendMessengerMessage,
  voteGroupPoll,
} from '../services/messengerAndAdminService';
import {
  MESSAGE_REACTION_EMOJIS,
  buildConversationTitle,
  formatDateTime,
  formatRelativeTime,
  isUserOnline,
  type Conversation,
  type DirectMessage,
  type GroupPoll,
  type UserProfile,
} from '../types/models';
import { CircularMessengerIcon } from '../components/CircularMessengerIcon';
import { VerifiedBadge, WriterAvatar } from '../components/SharedUi';

export const MessengerPage: React.FC<{
  currentUser: UserProfile | null;
  writers: UserProfile[];
  writersById: Record<string, UserProfile>;
  conversations: Conversation[];
  selectedConversationId: string | null;
  onSelectConversation: (id: string | null) => void;
  onOpenFullProfile: (userId: string) => void;
  onFounderBadgeClick: () => void;
  onOpenSignInModal: () => void;
  onToast: (msg: string) => void;
}> = ({
  currentUser,
  writers,
  writersById,
  conversations,
  selectedConversationId,
  onSelectConversation,
  onOpenFullProfile,
  onFounderBadgeClick,
  onOpenSignInModal,
  onToast,
}) => {
  const [tab, setTab] = useState<'ALL' | 'GROUPS' | 'ARCHIVED'>('ALL');
  const [mobileView, setMobileView] = useState<'list' | 'chat'>('list');
  const [msgSearch, setMsgSearch] = useState('');
  const [messages, setMessages] = useState<DirectMessage[]>([]);
  const [polls, setPolls] = useState<GroupPoll[]>([]);
  const [composerText, setComposerText] = useState('');
  const [replyTo, setReplyTo] = useState<DirectMessage | null>(null);
  const [editingMsg, setEditingMsg] = useState<DirectMessage | null>(null);
  const [profilePreview, setProfilePreview] = useState<UserProfile | null>(null);
  const [newDmOpen, setNewDmOpen] = useState(false);
  const [newGroupOpen, setNewGroupOpen] = useState(false);
  const [pollOpen, setPollOpen] = useState(false);
  const [groupInfoOpen, setGroupInfoOpen] = useState(false);
  const [inviteJoinInput, setInviteJoinInput] = useState('');
  const [recording, setRecording] = useState(false);

  const recorderRef = useRef<MediaRecorder | null>(null);
  const audioChunksRef = useRef<Blob[]>([]);
  const recStartRef = useRef<number>(0);
  const endRef = useRef<HTMLDivElement | null>(null);

  const selectedConv = useMemo(
    () => conversations.find((c) => c.id === selectedConversationId) || conversations[0] || null,
    [conversations, selectedConversationId]
  );

  useEffect(() => {
    if (selectedConversationId) setMobileView('chat');
  }, [selectedConversationId]);

  useEffect(() => {
    if (!selectedConv) {
      setMessages([]);
      setPolls([]);
      return;
    }
    const u1 = subscribeConversationMessages(selectedConv.id, setMessages);
    const u2 =
      selectedConv.conversationType === 'GROUP'
        ? subscribeConversationPolls(selectedConv.id, setPolls)
        : () => undefined;
    if (currentUser) {
      markConversationReadAndTyping(selectedConv, currentUser.userId, false);
    }
    return () => {
      u1();
      u2();
    };
  }, [selectedConv?.id, currentUser?.userId]);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.length]);

  const filteredConvs = useMemo(() => {
    if (!currentUser) return [];
    const uid = currentUser.userId;
    return conversations
      .filter((c) => {
        const archived = (c.archivedBy || []).includes(uid);
        if (tab === 'ARCHIVED') return archived;
        if (archived) return false;
        if (tab === 'GROUPS') return c.conversationType === 'GROUP';
        return true;
      })
      .sort((a, b) => {
        const ap = (a.pinnedBy || []).includes(uid);
        const bp = (b.pinnedBy || []).includes(uid);
        if (ap !== bp) return ap ? -1 : 1;
        return (b.updatedAt?.toDate().getTime() ?? 0) - (a.updatedAt?.toDate().getTime() ?? 0);
      });
  }, [conversations, tab, currentUser]);

  const filteredMessages = useMemo(() => {
    const q = msgSearch.trim().toLowerCase();
    if (!q) return messages;
    return messages.filter(
      (m) => m.text.toLowerCase().includes(q) || m.senderName.toLowerCase().includes(q)
    );
  }, [messages, msgSearch]);

  if (!currentUser) {
    return (
      <div className="card" style={{ textAlign: 'center', padding: 36, maxWidth: 560, margin: '0 auto' }}>
        <CircularMessengerIcon size={44} />
        <h2 className="font-serif">ANGELRYN Messenger</h2>
        <p style={{ color: 'var(--text-secondary)', marginBottom: 18 }}>
          Sign in with Google to unlock real-time private messaging, literary circles, voice notes, and polls synced with Android.
        </p>
        <button type="button" className="btn btn-gold" onClick={onOpenSignInModal}>
          Sign in with Google
        </button>
      </div>
    );
  }

  const openSenderPreview = (senderId: string, fallbackName: string, fallbackUsername?: string, fallbackKey?: string, fallbackData?: string) => {
    const found = writersById[senderId];
    if (found) {
      setProfilePreview(found);
      return;
    }
    setProfilePreview({
      id: senderId,
      userId: senderId,
      username: fallbackUsername || 'writer',
      displayName: fallbackName,
      bio: 'ANGELRYN literary member',
      favoriteCategory: 'Poetry',
      avatarKey: fallbackKey || 'quill_navy',
      avatarData: fallbackData,
      coverTheme: 'midnight_lavender',
      publicAccount: true,
      followersCount: 0,
      followingCount: 0,
      likesReceivedCount: 0,
      poemsCount: 0,
      booksCount: 0,
      points: 0,
      badges: [],
      suspended: false,
    });
  };

  const handleSendText = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedConv || !composerText.trim()) return;
    const txt = composerText.trim();
    setComposerText('');
    if (editingMsg) {
      await editMessengerMessage(selectedConv.id, editingMsg.id, txt);
      setEditingMsg(null);
      onToast('Message edited.');
    } else {
      await sendMessengerMessage(currentUser, selectedConv, { text: txt, replyTo });
      setReplyTo(null);
    }
  };

  const handleImageAttach = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !selectedConv) return;
    try {
      const dataUrl = await fileToCompressedImageDataUrl(file, 640, 220_000);
      await sendMessengerMessage(currentUser, selectedConv, {
        text: 'Shared an image',
        messageType: 'IMAGE',
        mediaData: dataUrl,
        replyTo,
      });
      setReplyTo(null);
    } catch (err: unknown) {
      onToast((err as Error).message);
    }
  };

  const handleDocAttach = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !selectedConv) return;
    try {
      const dataUrl = await fileToGenericDataUrl(file, 180_000, 250_000);
      await sendMessengerMessage(currentUser, selectedConv, {
        text: `Shared file: ${file.name}`,
        messageType: 'DOCUMENT',
        documentName: file.name,
        documentMimeType: file.type || 'application/octet-stream',
        documentData: dataUrl,
        replyTo,
      });
      setReplyTo(null);
    } catch (err: unknown) {
      onToast((err as Error).message);
    }
  };

  const toggleVoiceRecord = async () => {
    if (!selectedConv) return;
    if (recording && recorderRef.current) {
      recorderRef.current.stop();
      setRecording(false);
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const mr = new MediaRecorder(stream);
      audioChunksRef.current = [];
      recStartRef.current = Date.now();
      mr.ondataavailable = (ev) => {
        if (ev.data.size > 0) audioChunksRef.current.push(ev.data);
      };
      mr.onstop = async () => {
        stream.getTracks().forEach((t) => t.stop());
        const blob = new Blob(audioChunksRef.current, { type: mr.mimeType || 'audio/webm' });
        if (blob.size > 180_000) {
          onToast('Voice note exceeded 180 KB sync limit; please record a shorter clip.');
          return;
        }
        const reader = new FileReader();
        reader.onload = async () => {
          const dataUrl = String(reader.result ?? '');
          const dur = Math.max(1, Math.round((Date.now() - recStartRef.current) / 1000));
          await sendMessengerMessage(currentUser, selectedConv, {
            text: `Voice message (${dur}s)`,
            messageType: 'VOICE',
            audioData: dataUrl,
            audioDurationSec: dur,
            voiceTitle: 'Voice Note',
          });
        };
        reader.readAsDataURL(blob);
      };
      recorderRef.current = mr;
      mr.start();
      setRecording(true);
    } catch {
      onToast('Microphone permission denied or unavailable.');
    }
  };

  const otherParticipant =
    selectedConv && selectedConv.conversationType !== 'GROUP'
      ? writersById[selectedConv.participantIds.find((id) => id !== currentUser.userId) || '']
      : undefined;

  const typingNames = (selectedConv?.typingBy || [])
    .filter((id) => id !== currentUser.userId)
    .map((id) => writersById[id]?.displayName.split(' ')[0] || 'Someone');

  const isBlocked = (selectedConv?.blockedBy || []).length > 0;
  const pinnedMessage = messages.find((m) => m.id === selectedConv?.pinnedMessageId || m.pinned);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <div className="messenger-grid">
        {/* Left Thread List */}
        <aside
          className={`card ${mobileView === 'chat' ? 'messenger-hidden-mobile' : ''}`}
          style={{ display: 'flex', flexDirection: 'column', gap: 12, padding: 14 }}
        >
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <CircularMessengerIcon size={24} />
              <h3 className="font-serif" style={{ margin: 0 }}>Messenger</h3>
            </div>
            <div style={{ display: 'flex', gap: 6 }}>
              <button type="button" className="btn btn-outline" style={{ minHeight: 34, padding: '4px 10px' }} onClick={() => setNewDmOpen(true)} title="New Direct Chat">
                <UserPlus size={15} />
              </button>
              <button type="button" className="btn btn-primary" style={{ minHeight: 34, padding: '4px 10px' }} onClick={() => setNewGroupOpen(true)} title="Create Group Circle">
                <Users size={15} />
              </button>
            </div>
          </div>

          <div style={{ display: 'flex', gap: 6 }}>
            {(['ALL', 'GROUPS', 'ARCHIVED'] as const).map((t) => (
              <button key={t} type="button" className={`pill ${tab === t ? 'active' : ''}`} onClick={() => setTab(t)}>
                {t === 'ALL' ? 'Chats' : t === 'GROUPS' ? 'Groups' : 'Archived'}
              </button>
            ))}
          </div>

          <form
            onSubmit={async (e) => {
              e.preventDefault();
              if (!inviteJoinInput.trim()) return;
              try {
                const cid = await joinGroupByInviteCode(currentUser, inviteJoinInput);
                setInviteJoinInput('');
                onSelectConversation(cid);
                setMobileView('chat');
                onToast('Joined literary circle!');
              } catch (err: unknown) {
                onToast((err as Error).message);
              }
            }}
            style={{ display: 'flex', gap: 6 }}
          >
            <input
              className="input"
              style={{ padding: '7px 10px', fontSize: '0.8rem' }}
              value={inviteJoinInput}
              onChange={(e) => setInviteJoinInput(e.target.value)}
              placeholder="Invite code (e.g. ANG-...)"
            />
            <button type="submit" className="btn btn-outline" style={{ minHeight: 34, padding: '4px 10px' }}>
              Join
            </button>
          </form>

          <div className="messenger-list">
            {filteredConvs.length === 0 ? (
              <p style={{ fontSize: '0.84rem', color: 'var(--text-muted)' }}>No conversations here yet.</p>
            ) : (
              filteredConvs.map((conv) => {
                const active = selectedConv?.id === conv.id;
                const unread = (conv.unreadBy || []).includes(currentUser.userId);
                const pinned = (conv.pinnedBy || []).includes(currentUser.userId);
                const otherUid = conv.participantIds.find((id) => id !== currentUser.userId) || '';
                const otherUser = conv.conversationType !== 'GROUP' ? writersById[otherUid] : undefined;
                const title = buildConversationTitle(conv, currentUser.userId, writersById);

                return (
                  <button
                    key={conv.id}
                    type="button"
                    onClick={() => {
                      onSelectConversation(conv.id);
                      setMobileView('chat');
                    }}
                    className="card-compact"
                    style={{
                      textAlign: 'left',
                      display: 'flex',
                      alignItems: 'center',
                      gap: 10,
                      cursor: 'pointer',
                      borderColor: active ? 'var(--lavender)' : undefined,
                      background: active ? 'rgba(203,180,246,0.16)' : undefined,
                    }}
                  >
                    <WriterAvatar
                      user={otherUser}
                      name={title}
                      avatarData={conv.groupAvatarData}
                      size={40}
                      showOnline={conv.conversationType !== 'GROUP'}
                    />
                    <div style={{ minWidth: 0, flex: 1 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 4 }}>
                        <strong style={{ fontSize: '0.9rem', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                          {pinned ? '📌 ' : ''}
                          {title}
                        </strong>
                        <span style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>
                          {formatRelativeTime(conv.updatedAt)}
                        </span>
                      </div>
                      <div style={{ fontSize: '0.78rem', color: unread ? 'var(--gold)' : 'var(--text-muted)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', fontWeight: unread ? 700 : 400 }}>
                        {conv.lastMessageText || 'Start writing a message...'}
                      </div>
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </aside>

        {/* Right Chat Window */}
        <section
          className={`card messenger-chat ${mobileView === 'list' ? 'messenger-hidden-mobile' : ''}`}
          style={{ padding: 0 }}
        >
          {selectedConv ? (
            <>
              {/* Chat Header */}
              <div
                style={{
                  padding: '12px 16px',
                  borderBottom: '1px solid var(--border-subtle)',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  gap: 10,
                  flexWrap: 'wrap',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <button
                    type="button"
                    className="btn btn-ghost mobile-only-btn"
                    onClick={() => setMobileView('list')}
                    aria-label="Back to conversations"
                    style={{ padding: '4px 6px' }}
                  >
                    <ArrowLeft size={18} />
                  </button>
                  <div
                    style={{ display: 'flex', alignItems: 'center', gap: 10, cursor: otherParticipant ? 'pointer' : 'default' }}
                    onClick={() => otherParticipant && setProfilePreview(otherParticipant)}
                  >
                    <WriterAvatar
                      user={otherParticipant}
                      name={buildConversationTitle(selectedConv, currentUser.userId, writersById)}
                      avatarData={selectedConv.groupAvatarData}
                      size={42}
                      showOnline={selectedConv.conversationType !== 'GROUP'}
                    />
                  <div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                      <strong>{buildConversationTitle(selectedConv, currentUser.userId, writersById)}</strong>
                      {otherParticipant && (
                        <VerifiedBadge tier={otherParticipant.verifiedBadgeTier} onGoldClick={onFounderBadgeClick} />
                      )}
                    </div>
                    <div style={{ fontSize: '0.76rem', color: typingNames.length ? 'var(--emerald)' : 'var(--text-muted)' }}>
                      {typingNames.length > 0
                        ? `${typingNames.join(', ')} typing...`
                        : selectedConv.conversationType === 'GROUP'
                        ? `${selectedConv.participantIds.length} members • Code: ${selectedConv.inviteCode || 'Circle'}`
                        : otherParticipant && isUserOnline(otherParticipant)
                        ? 'Active now'
                        : 'Private conversation'}
                    </div>
                  </div>
                </div>
                </div>

                <div style={{ display: 'flex', alignItems: 'center', gap: 4, flexWrap: 'wrap' }}>
                  <div className="search-box" style={{ maxWidth: 180, padding: '5px 10px' }}>
                    <Search size={13} color="var(--text-muted)" />
                    <input
                      value={msgSearch}
                      onChange={(e) => setMsgSearch(e.target.value)}
                      placeholder="Search chat"
                      style={{ fontSize: '0.78rem' }}
                    />
                  </div>
                  {selectedConv.conversationType === 'GROUP' && (
                    <>
                      <button type="button" className="btn btn-ghost" onClick={() => setPollOpen(true)} title="Create Group Poll">
                        <BarChart2 size={16} />
                      </button>
                      <button type="button" className="btn btn-ghost" onClick={() => setGroupInfoOpen(true)} title="Group Details">
                        <Info size={16} />
                      </button>
                    </>
                  )}
                  <button
                    type="button"
                    className="btn btn-ghost"
                    onClick={() => toggleConversationFlag(selectedConv, 'pinnedBy', currentUser.userId)}
                    title="Pin chat"
                  >
                    <Pin size={16} />
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost"
                    onClick={() => toggleConversationFlag(selectedConv, 'mutedBy', currentUser.userId)}
                    title="Mute notifications"
                  >
                    <BellOff size={16} />
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost"
                    onClick={() => toggleConversationFlag(selectedConv, 'archivedBy', currentUser.userId)}
                    title="Archive chat"
                  >
                    <Archive size={16} />
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost"
                    onClick={() => toggleConversationFlag(selectedConv, 'blockedBy', currentUser.userId)}
                    title="Block / Unblock chat"
                    style={{ color: isBlocked ? 'var(--danger)' : undefined }}
                  >
                    <Ban size={16} />
                  </button>
                </div>
              </div>

              {/* Pinned Message Banner */}
              {pinnedMessage && (
                <div style={{ padding: '7px 14px', background: 'rgba(242,201,110,0.1)', borderBottom: '1px solid rgba(242,201,110,0.28)', fontSize: '0.8rem' }}>
                  <strong style={{ color: 'var(--gold)' }}>📌 Pinned: </strong>
                  {pinnedMessage.senderName}: {pinnedMessage.text.slice(0, 90)}
                </div>
              )}

              {/* Messages + Active Group Polls */}
              <div className="chat-messages">
                {polls.map((poll) => {
                  const totalVotes = Object.keys(poll.votesByUser || {}).length;
                  const myVote = poll.votesByUser?.[currentUser.userId];
                  return (
                    <div key={poll.id} className="card-compact" style={{ borderColor: 'var(--lavender)' }}>
                      <div style={{ fontSize: '0.76rem', color: 'var(--gold)' }}>Group Poll by {poll.creatorName}</div>
                      <strong style={{ display: 'block', margin: '4px 0 8px' }}>{poll.question}</strong>
                      <div style={{ display: 'grid', gap: 6 }}>
                        {poll.options.map((opt, idx) => {
                          const count = Object.values(poll.votesByUser || {}).filter((arr) => arr.includes(idx)).length;
                          const voted = myVote?.includes(idx);
                          return (
                            <button
                              key={idx}
                              type="button"
                              className={`btn ${voted ? 'btn-primary' : 'btn-outline'}`}
                              style={{ justifyContent: 'space-between', width: '100%' }}
                              disabled={Boolean(myVote) || poll.closed}
                              onClick={() => voteGroupPoll(selectedConv.id, poll, currentUser.userId, idx)}
                            >
                              <span>{opt}</span>
                              <span>{count} votes</span>
                            </button>
                          );
                        })}
                      </div>
                      <div style={{ fontSize: '0.72rem', color: 'var(--text-muted)', marginTop: 6 }}>
                        {totalVotes} total participants
                      </div>
                    </div>
                  );
                })}

                {filteredMessages.map((msg) => {
                  const isMine = msg.senderId === currentUser.userId;
                  const senderProfile = writersById[msg.senderId];
                  const readCount = (msg.readBy || []).length;

                  return (
                    <div key={msg.id} className={`msg-row ${isMine ? 'mine' : 'theirs'}`}>
                      {/* ALWAYS show Sender Profile Picture, Username/Display Name, and Timestamp on EVERY message */}
                      <div
                        style={{
                          display: 'flex',
                          alignItems: 'center',
                          gap: 8,
                          marginBottom: 4,
                          flexDirection: isMine ? 'row-reverse' : 'row',
                        }}
                      >
                        <WriterAvatar
                          user={senderProfile}
                          name={msg.senderName}
                          avatarKey={msg.senderAvatarKey}
                          avatarData={msg.senderAvatarData}
                          size={28}
                          onClick={() =>
                            openSenderPreview(
                              msg.senderId,
                              msg.senderName,
                              msg.senderUsername,
                              msg.senderAvatarKey,
                              msg.senderAvatarData
                            )
                          }
                        />
                        <button
                          type="button"
                          onClick={() =>
                            openSenderPreview(
                              msg.senderId,
                              msg.senderName,
                              msg.senderUsername,
                              msg.senderAvatarKey,
                              msg.senderAvatarData
                            )
                          }
                          style={{
                            background: 'none',
                            border: 'none',
                            padding: 0,
                            color: 'var(--lavender)',
                            fontWeight: 700,
                            fontSize: '0.79rem',
                            cursor: 'pointer',
                          }}
                        >
                          {msg.senderName}
                          {msg.senderUsername ? ` (@${msg.senderUsername})` : ''}
                        </button>
                        <span style={{ fontSize: '0.71rem', color: 'var(--text-muted)' }}>
                          {formatDateTime(msg.createdAt)}
                        </span>
                      </div>

                      <div className="msg-bubble">
                        {msg.replyToText && (
                          <div style={{ fontSize: '0.75rem', padding: '4px 8px', borderLeft: '2px solid var(--gold)', background: 'rgba(0,0,0,0.2)', borderRadius: 6, marginBottom: 6 }}>
                            <strong>{msg.replyToSenderName}: </strong>
                            {msg.replyToText}
                          </div>
                        )}

                        {msg.messageType === 'IMAGE' && (msg.mediaData || msg.mediaUri) && (
                          <img
                            src={msg.mediaData || msg.mediaUri}
                            alt="Chat attachment"
                            style={{ maxWidth: 260, borderRadius: 10, display: 'block', marginBottom: 6 }}
                          />
                        )}

                        {msg.messageType === 'DOCUMENT' && msg.documentData && (
                          <a
                            href={msg.documentData}
                            download={msg.documentName || 'attachment'}
                            className="btn btn-outline"
                            style={{ marginBottom: 6, textDecoration: 'none' }}
                          >
                            <FileText size={15} /> {msg.documentName || 'Download Document'}
                          </a>
                        )}

                        {(msg.messageType === 'VOICE' || msg.messageType === 'VOICE_POETRY') && msg.audioData && (
                          <audio controls src={msg.audioData} style={{ maxWidth: '100%', marginBottom: 6 }} />
                        )}

                        <div style={{ whiteSpace: 'pre-line' }}>
                          {msg.text}
                          {msg.edited && (
                            <span style={{ fontSize: '0.7rem', color: 'var(--text-muted)', marginLeft: 6 }}>
                              (edited)
                            </span>
                          )}
                        </div>
                      </div>

                      {/* Reactions + Quick Message Controls */}
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 4, flexWrap: 'wrap' }}>
                        {Object.entries(msg.reactions || {}).map(([emoji, uids]) => (
                          <button
                            key={emoji}
                            type="button"
                            className="pill"
                            style={{ padding: '2px 7px', fontSize: '0.73rem' }}
                            onClick={() => toggleMessageReaction(selectedConv.id, msg, emoji, currentUser.userId)}
                          >
                            {emoji} {uids.length}
                          </button>
                        ))}
                        <div style={{ display: 'flex', gap: 2, opacity: 0.85 }}>
                          {MESSAGE_REACTION_EMOJIS.slice(0, 3).map((em) => (
                            <button
                              key={em}
                              type="button"
                              className="btn btn-ghost"
                              style={{ padding: '2px 4px', minHeight: 24, fontSize: '0.78rem' }}
                              onClick={() => toggleMessageReaction(selectedConv.id, msg, em, currentUser.userId)}
                            >
                              {em}
                            </button>
                          ))}
                          <button type="button" className="btn btn-ghost" style={{ padding: '2px 5px', minHeight: 24 }} onClick={() => setReplyTo(msg)} title="Reply">
                            <Reply size={13} />
                          </button>
                          <button type="button" className="btn btn-ghost" style={{ padding: '2px 5px', minHeight: 24 }} onClick={() => toggleMessagePin(selectedConv.id, msg)} title="Pin">
                            <Pin size={13} />
                          </button>
                          {isMine && (
                            <>
                              <button
                                type="button"
                                className="btn btn-ghost"
                                style={{ padding: '2px 5px', minHeight: 24 }}
                                onClick={() => {
                                  setEditingMsg(msg);
                                  setComposerText(msg.text);
                                }}
                                title="Edit"
                              >
                                <Edit3 size={13} />
                              </button>
                              <button
                                type="button"
                                className="btn btn-ghost"
                                style={{ padding: '2px 5px', minHeight: 24, color: 'var(--danger)' }}
                                onClick={() => unsendMessengerMessage(selectedConv.id, msg.id)}
                                title="Unsend"
                              >
                                <Trash2 size={13} />
                              </button>
                            </>
                          )}
                        </div>
                        {isMine && (
                          <span style={{ fontSize: '0.68rem', color: 'var(--text-muted)', display: 'inline-flex', alignItems: 'center', gap: 2 }}>
                            <CheckCheck size={12} color={readCount > 1 ? 'var(--emerald)' : undefined} />
                          </span>
                        )}
                      </div>
                    </div>
                  );
                })}
                <div ref={endRef} />
              </div>

              {/* Composer */}
              <div style={{ padding: 12, borderTop: '1px solid var(--border-subtle)' }}>
                {(replyTo || editingMsg) && (
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: '0.78rem', color: 'var(--gold)', marginBottom: 6 }}>
                    <span>
                      {editingMsg
                        ? `Editing message...`
                        : `Replying to ${replyTo?.senderName}: ${replyTo?.text.slice(0, 60)}`}
                    </span>
                    <button
                      type="button"
                      className="btn btn-ghost"
                      onClick={() => {
                        setReplyTo(null);
                        setEditingMsg(null);
                        setComposerText('');
                      }}
                    >
                      Cancel
                    </button>
                  </div>
                )}

                {isBlocked ? (
                  <div style={{ fontSize: '0.84rem', color: 'var(--danger)', textAlign: 'center', padding: 6 }}>
                    This conversation is currently blocked. Click the Ban icon in the header to unblock.
                  </div>
                ) : (
                  <form onSubmit={handleSendText} style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    <label className="btn btn-ghost" style={{ cursor: 'pointer' }} title="Send Photo">
                      <ImageIcon size={18} />
                      <input type="file" accept="image/*" hidden onChange={handleImageAttach} />
                    </label>
                    <label className="btn btn-ghost" style={{ cursor: 'pointer' }} title="Send Document / Audio / Video">
                      <Paperclip size={18} />
                      <input type="file" hidden onChange={handleDocAttach} />
                    </label>
                    <button
                      type="button"
                      className="btn btn-ghost"
                      onClick={toggleVoiceRecord}
                      style={{ color: recording ? 'var(--danger)' : undefined }}
                      title={recording ? 'Stop & Send Voice' : 'Record Voice Note'}
                    >
                      {recording ? <Square size={17} /> : <Mic size={18} />}
                    </button>
                    <input
                      className="input"
                      value={composerText}
                      onChange={(e) => {
                        setComposerText(e.target.value);
                        markConversationReadAndTyping(selectedConv, currentUser.userId, e.target.value.trim().length > 0);
                      }}
                      placeholder="Write a message, stanza, or voice note..."
                    />
                    <button type="submit" className="btn btn-primary" disabled={!composerText.trim()}>
                      <Send size={16} />
                    </button>
                  </form>
                )}
              </div>
            </>
          ) : (
            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', padding: 32, textAlign: 'center' }}>
              <CircularMessengerIcon size={44} />
              <h3 className="font-serif">Select a Conversation</h3>
              <p style={{ color: 'var(--text-muted)' }}>
                Start a direct message with another writer or create a group poetry circle.
              </p>
            </div>
          )}
        </section>
      </div>

      {/* Sender Profile Preview Card Modal */}
      {profilePreview && (
        <div className="modal-backdrop" onClick={() => setProfilePreview(null)}>
          <div className="modal-panel" style={{ maxWidth: 440 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
              <span className="badge-tag badge-blue">Writer Profile Preview</span>
              <button type="button" className="btn btn-ghost" onClick={() => setProfilePreview(null)}>
                <X size={18} />
              </button>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 12 }}>
              <WriterAvatar user={profilePreview} size={62} />
              <div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                  <h3 className="font-serif" style={{ margin: 0 }}>{profilePreview.displayName}</h3>
                  <VerifiedBadge tier={profilePreview.verifiedBadgeTier} onGoldClick={onFounderBadgeClick} />
                </div>
                <div style={{ fontSize: '0.82rem', color: 'var(--lavender)' }}>@{profilePreview.username}</div>
                <div style={{ fontSize: '0.78rem', color: isUserOnline(profilePreview) ? 'var(--emerald)' : 'var(--text-muted)' }}>
                  {isUserOnline(profilePreview) ? '● Online now' : 'Offline'}
                  {profilePreview.location ? ` • ${profilePreview.location}` : ''}
                </div>
              </div>
            </div>

            <div className="card-compact" style={{ marginBottom: 12 }}>
              <p style={{ margin: 0, fontSize: '0.88rem', color: 'var(--text-secondary)', lineHeight: 1.5 }}>
                {profilePreview.bio || 'No biography added yet.'}
              </p>
            </div>

            <div style={{ display: 'flex', justifyContent: 'space-around', fontSize: '0.82rem', color: 'var(--text-muted)', marginBottom: 16 }}>
              <span><strong style={{ color: 'var(--text-primary)' }}>{profilePreview.poemsCount}</strong> Poems</span>
              <span><strong style={{ color: 'var(--text-primary)' }}>{profilePreview.booksCount}</strong> Books</span>
              <span><strong style={{ color: 'var(--text-primary)' }}>{profilePreview.followersCount}</strong> Followers</span>
            </div>

            <button
              type="button"
              className="btn btn-primary"
              style={{ width: '100%' }}
              onClick={() => {
                const uid = profilePreview.userId;
                setProfilePreview(null);
                onOpenFullProfile(uid);
              }}
            >
              VIEW FULL PROFILE
            </button>
          </div>
        </div>
      )}

      {/* New Direct Message Modal */}
      {newDmOpen && (
        <div className="modal-backdrop" onClick={() => setNewDmOpen(false)}>
          <div className="modal-panel" style={{ maxWidth: 460 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
              <h3 className="font-serif" style={{ margin: 0 }}>Start Private Conversation</h3>
              <button type="button" className="btn btn-ghost" onClick={() => setNewDmOpen(false)}><X size={18} /></button>
            </div>
            <div style={{ display: 'grid', gap: 8, maxHeight: 360, overflowY: 'auto' }}>
              {writers
                .filter((w) => w.userId !== currentUser.userId)
                .map((w) => (
                  <button
                    key={w.userId}
                    type="button"
                    className="card-compact"
                    style={{ display: 'flex', alignItems: 'center', gap: 10, cursor: 'pointer', textAlign: 'left' }}
                    onClick={async () => {
                      const cid = await openOrCreateDirectConversation(currentUser, w);
                      setNewDmOpen(false);
                      onSelectConversation(cid);
                      setMobileView('chat');
                    }}
                  >
                    <WriterAvatar user={w} size={38} />
                    <div>
                      <strong>{w.displayName}</strong>
                      <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>@{w.username}</div>
                    </div>
                  </button>
                ))}
            </div>
          </div>
        </div>
      )}

      {/* New Group Modal */}
      {newGroupOpen && (
        <NewGroupModal
          currentUser={currentUser}
          writers={writers}
          onClose={() => setNewGroupOpen(false)}
          onCreated={(cid) => {
            setNewGroupOpen(false);
            onSelectConversation(cid);
            setMobileView('chat');
            onToast('Group circle created!');
          }}
        />
      )}

      {/* Create Poll Modal */}
      {pollOpen && selectedConv && (
        <CreatePollModal
          currentUser={currentUser}
          conv={selectedConv}
          onClose={() => setPollOpen(false)}
          onToast={onToast}
        />
      )}

      {/* Group Info Modal */}
      {groupInfoOpen && selectedConv && (
        <div className="modal-backdrop" onClick={() => setGroupInfoOpen(false)}>
          <div className="modal-panel" style={{ maxWidth: 480 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
              <h3 className="font-serif" style={{ margin: 0 }}>{selectedConv.groupName || 'Literary Circle'}</h3>
              <button type="button" className="btn btn-ghost" onClick={() => setGroupInfoOpen(false)}><X size={18} /></button>
            </div>
            <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
              {selectedConv.groupDescription || 'A collaborative space for poets and readers.'}
            </p>
            {selectedConv.inviteCode && (
              <div className="card-compact" style={{ marginBottom: 12, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                <div>
                  <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Shareable Community Invite Code</div>
                  <strong style={{ color: 'var(--gold)', letterSpacing: '0.08em' }}>{selectedConv.inviteCode}</strong>
                </div>
                <button
                  type="button"
                  className="btn btn-outline"
                  style={{ minHeight: 34, fontSize: '0.8rem' }}
                  onClick={() => {
                    const link = `${window.location.origin}/?join=${selectedConv.inviteCode}`;
                    navigator.clipboard?.writeText(link);
                    onToast('Community invite link copied!');
                  }}
                >
                  <Copy size={14} /> Copy Invite Link
                </button>
              </div>
            )}
            <strong style={{ display: 'block', marginBottom: 8 }}>Members ({selectedConv.participantIds.length})</strong>
            <div style={{ display: 'grid', gap: 6, maxHeight: 190, overflowY: 'auto', marginBottom: 14 }}>
              {selectedConv.participantIds.map((pid) => {
                const u = writersById[pid];
                const isGroupAdmin = selectedConv.createdBy === pid || (selectedConv.adminIds || []).includes(pid);
                return (
                  <div key={pid} className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <span
                      style={{ cursor: 'pointer' }}
                      onClick={() => openSenderPreview(pid, u?.displayName || selectedConv.participantNames[pid] || 'Member')}
                    >
                      {u?.displayName || selectedConv.participantNames[pid] || 'Member'}
                    </span>
                    {isGroupAdmin && <span className="badge-tag badge-gold">Admin</span>}
                  </div>
                );
              })}
            </div>
            {writers.some((w) => !selectedConv.participantIds.includes(w.userId)) && (
              <>
                <strong style={{ display: 'block', marginBottom: 8, color: 'var(--lavender)' }}>
                  Invite Friends & Writers
                </strong>
                <div style={{ display: 'grid', gap: 6, maxHeight: 160, overflowY: 'auto' }}>
                  {writers
                    .filter((w) => !selectedConv.participantIds.includes(w.userId))
                    .slice(0, 12)
                    .map((w) => (
                      <div key={w.userId} className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                        <span style={{ fontSize: '0.86rem' }}>
                          {w.displayName} <span style={{ color: 'var(--text-muted)' }}>@{w.username}</span>
                        </span>
                        <button
                          type="button"
                          className="pill"
                          onClick={async () => {
                            await inviteWriterToCommunity(currentUser, selectedConv, w);
                            onToast(`Invitation sent to ${w.displayName}!`);
                          }}
                        >
                          <UserPlus size={12} /> Invite
                        </button>
                      </div>
                    ))}
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
};

const NewGroupModal: React.FC<{
  currentUser: UserProfile;
  writers: UserProfile[];
  onClose: () => void;
  onCreated: (cid: string) => void;
}> = ({ currentUser, writers, onClose, onCreated }) => {
  const [name, setName] = useState('');
  const [desc, setDesc] = useState('');
  const [selectedIds, setSelectedIds] = useState<string[]>([]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    const members = writers.filter((w) => selectedIds.includes(w.userId));
    const cid = await createGroupConversation(currentUser, name, desc, members);
    onCreated(cid);
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" style={{ maxWidth: 480 }} onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 className="font-serif" style={{ margin: 0 }}>Create Literary Group Chat</h3>
          <button type="button" className="btn btn-ghost" onClick={onClose}><X size={18} /></button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 10 }}>
          <input className="input" value={name} onChange={(e) => setName(e.target.value)} placeholder="Group Circle Name" required />
          <textarea className="textarea" rows={2} value={desc} onChange={(e) => setDesc(e.target.value)} placeholder="Group theme & description..." />
          <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>Invite Members</div>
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
                    <span>{picked ? '✓ Added' : '+ Invite'}</span>
                  </button>
                );
              })}
          </div>
          <button type="submit" className="btn btn-primary">
            <Plus size={16} /> Create Group Circle
          </button>
        </form>
      </div>
    </div>
  );
};

const CreatePollModal: React.FC<{
  currentUser: UserProfile;
  conv: Conversation;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({ currentUser, conv, onClose, onToast }) => {
  const [question, setQuestion] = useState('');
  const [opt1, setOpt1] = useState('');
  const [opt2, setOpt2] = useState('');
  const [opt3, setOpt3] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const opts = [opt1, opt2, opt3].filter((x) => x.trim().length > 0);
    if (!question.trim() || opts.length < 2) return;
    await createGroupPoll(currentUser, conv.id, question, opts, false, false);
    onToast('Group poll created!');
    onClose();
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" style={{ maxWidth: 440 }} onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 className="font-serif" style={{ margin: 0 }}>Create Group Poll</h3>
          <button type="button" className="btn btn-ghost" onClick={onClose}><X size={18} /></button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 10 }}>
          <input className="input" value={question} onChange={(e) => setQuestion(e.target.value)} placeholder="Ask the circle..." required />
          <input className="input" value={opt1} onChange={(e) => setOpt1(e.target.value)} placeholder="Option 1" required />
          <input className="input" value={opt2} onChange={(e) => setOpt2(e.target.value)} placeholder="Option 2" required />
          <input className="input" value={opt3} onChange={(e) => setOpt3(e.target.value)} placeholder="Option 3 (optional)" />
          <button type="submit" className="btn btn-primary">Launch Poll</button>
        </form>
      </div>
    </div>
  );
};
