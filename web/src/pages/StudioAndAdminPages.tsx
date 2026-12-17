import React, { useEffect, useRef, useState } from 'react';
import {
  Award,
  CheckCircle2,
  Download,
  Flame,
  HelpCircle,
  Lock,
  Palette,
  Send,
  Shield,
  Sparkles,
  Trophy,
  Video,
} from 'lucide-react';
import {
  askAngelAi,
  fileToCompressedImageDataUrl,
  generateAiQuiz,
} from '../lib/firebase';
import {
  createAngelHelpTicket,
  founderCreateAnnouncement,
  founderFeatureContent,
  founderGrantBadge,
  founderNominateFeatureWriter,
  founderResolveReport,
  founderReviewVerification,
  founderToggleUserRestriction,
  replyOrUpdateAnonymousWhisper,
  sendAnonymousWhisper,
  sendHelpChatMessage,
  submitReport,
  submitVerificationRequest,
  subscribeHelpMessages,
} from '../services/messengerAndAdminService';
import {
  cheerLiveRoom,
  createChallenge,
  createLiveRoom,
  createPost,
  respondFriendRequest,
  sendLiveChatMessage,
  subscribeLiveRoomChat,
} from '../services/socialAndBooksService';
import {
  DEFAULT_POETRY_CATEGORIES,
  QUOTE_BACKGROUNDS,
  QUOTE_FONT_STYLES,
  formatDateTime,
  type AiQuizGame,
  type AnonSafetyAudit,
  type AnonymousMessage,
  type Book,
  type Challenge,
  type FriendRequest,
  type Friendship,
  type HelpChatMessage,
  type HelpTicket,
  type LiveChatMessage,
  type LiveRoom,
  type PaymentConfig,
  type Post,
  type ReportItem,
  type UserProfile,
  type VerificationRequest,
} from '../types/models';
import { WriterAvatar } from '../components/SharedUi';

export const VideoHubPage: React.FC<{
  posts: Post[];
  onOpenComposeVideo: () => void;
  onAuthorClick: (uid: string) => void;
}> = ({ posts, onOpenComposeVideo, onAuthorClick }) => {
  const videos = posts.filter((p) => p.postType === 'VIDEO' || p.mediaType === 'VIDEO');
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 className="font-serif" style={{ margin: 0 }}>Spoken Word & Poetry Reels</h2>
          <p style={{ margin: '4px 0 0', fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
            Watch live poetry recitations and spoken-word performances shared by the community.
          </p>
        </div>
        <button type="button" className="btn btn-primary" onClick={onOpenComposeVideo}>
          <Video size={16} /> Share Video / Spoken Word
        </button>
      </div>
      {videos.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 32, color: 'var(--text-muted)' }}>
          No spoken-word videos published yet.
        </div>
      ) : (
        <div className="grid-2">
          {videos.map((v) => (
            <div key={v.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {v.mediaData || v.mediaUri ? (
                <video src={v.mediaData || v.mediaUri} controls style={{ width: '100%', borderRadius: 12, maxHeight: 320, background: '#000' }} />
              ) : (
                <div style={{ padding: 24, borderRadius: 12, background: 'rgba(15,30,61,0.9)', textAlign: 'center' }}>
                  <p className="font-literary" style={{ fontSize: '1.05rem', margin: 0 }}>{v.body}</p>
                </div>
              )}
              <strong>{v.title || 'Spoken Word Performance'}</strong>
              <button
                type="button"
                onClick={() => onAuthorClick(v.authorId)}
                style={{ background: 'none', border: 'none', padding: 0, textAlign: 'left', color: 'var(--lavender)', cursor: 'pointer', fontSize: '0.82rem' }}
              >
                @{v.authorUsername} • {v.likesCount} likes
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export const ChallengesPage: React.FC<{
  currentUser: UserProfile | null;
  challenges: Challenge[];
  onSubmitChallengeEntry: (challengeId: string) => void;
  onToast: (msg: string) => void;
}> = ({ currentUser, challenges, onSubmitChallengeEntry, onToast }) => {
  const [title, setTitle] = useState('');
  const [promptText, setPromptText] = useState('');
  const [words, setWords] = useState('');

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card">
        <h2 className="font-serif" style={{ margin: 0 }}>Poetry Prompts & Weekly Challenges</h2>
        <p style={{ margin: '4px 0 0', fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
          Craft verses inspired by daily and weekly themes crafted by ANGELRYN poets and Founder curation.
        </p>
      </div>

      {currentUser && (
        <form
          className="card-compact"
          style={{ display: 'grid', gap: 10 }}
          onSubmit={async (e) => {
            e.preventDefault();
            if (!title.trim() || !promptText.trim()) return;
            await createChallenge(
              currentUser.userId,
              title,
              promptText,
              'WEEKLY',
              words.split(',').map((w) => w.trim()).filter(Boolean)
            );
            setTitle('');
            setPromptText('');
            setWords('');
            onToast('New writing challenge launched!');
          }}
        >
          <strong style={{ color: 'var(--gold)' }}>Launch a Community Prompt</strong>
          <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Challenge Title" required />
          <textarea className="textarea" rows={2} value={promptText} onChange={(e) => setPromptText(e.target.value)} placeholder="Prompt description..." required />
          <input className="input" value={words} onChange={(e) => setWords(e.target.value)} placeholder="Optional required words (comma-separated)" />
          <button type="submit" className="btn btn-primary">Create Challenge</button>
        </form>
      )}

      <div className="grid-2">
        {challenges.map((ch) => (
          <div key={ch.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span className="badge-tag badge-gold"><Trophy size={12} /> {ch.challengeType}</span>
              <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{ch.entriesCount} entries</span>
            </div>
            <h3 className="font-serif" style={{ margin: 0 }}>{ch.title}</h3>
            <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: '0.9rem' }}>{ch.promptText}</p>
            {ch.requiredWords.length > 0 && (
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                {ch.requiredWords.map((w) => (
                  <span key={w} className="pill">{w}</span>
                ))}
              </div>
            )}
            <button type="button" className="btn btn-outline" onClick={() => onSubmitChallengeEntry(ch.id)}>
              Submit Poem Entry
            </button>
          </div>
        ))}
      </div>
    </div>
  );
};

export const QuoteStudioPage: React.FC<{
  currentUser: UserProfile | null;
  onToast: (msg: string) => void;
}> = ({ currentUser, onToast }) => {
  const [quoteText, setQuoteText] = useState('Sometimes the words we cannot say become the stories we write.');
  const [authorLabel, setAuthorLabel] = useState(currentUser?.displayName || 'ANGELRYN Poet');
  const [bgKey, setBgKey] = useState<string>('midnight_navy');
  const [fontKey, setFontKey] = useState<string>('SERIF');
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  const bg = QUOTE_BACKGROUNDS.find((b) => b.key === bgKey) || QUOTE_BACKGROUNDS[0];
  const font = QUOTE_FONT_STYLES.find((f) => f.key === fontKey) || QUOTE_FONT_STYLES[0];

  const handleDownloadPng = () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    canvas.width = 1080;
    canvas.height = 1080;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const grad = ctx.createLinearGradient(0, 0, 1080, 1080);
    grad.addColorStop(0, bgKey === 'warm_parchment' ? '#f6eedf' : '#0c1730');
    grad.addColorStop(1, bgKey === 'warm_parchment' ? '#e7d9bf' : '#4a2e72');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 1080, 1080);

    ctx.fillStyle = bg.textColor;
    ctx.textAlign = 'center';
    ctx.font = 'bold 46px Georgia, serif';
    const words = quoteText.split(' ');
    const lines: string[] = [];
    let current = '';
    for (const w of words) {
      if ((current + ' ' + w).length > 28) {
        lines.push(current.trim());
        current = w;
      } else {
        current += ' ' + w;
      }
    }
    if (current.trim()) lines.push(current.trim());

    let y = 540 - (lines.length * 64) / 2;
    for (const l of lines) {
      ctx.fillText(l, 540, y);
      y += 66;
    }
    ctx.font = '28px sans-serif';
    ctx.fillText(`— ${authorLabel} • ANGELRYN`, 540, y + 60);

    const a = document.createElement('a');
    a.href = canvas.toDataURL('image/png');
    a.download = 'angelryn-quote-card.png';
    a.click();
    onToast('Quote card downloaded as PNG!');
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card">
        <h2 className="font-serif" style={{ margin: 0 }}><Palette size={22} style={{ verticalAlign: 'middle' }} /> Quote Studio</h2>
        <p style={{ margin: '4px 0 0', color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
          Design literary quote cards, download PNG posters, or publish straight to the ANGELRYN feed.
        </p>
      </div>

      <div className="grid-2">
        <div
          style={{
            background: bg.style,
            color: bg.textColor,
            borderRadius: 20,
            padding: 36,
            minHeight: 300,
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'center',
            alignItems: 'center',
            textAlign: 'center',
            border: '1px solid var(--border-strong)',
          }}
        >
          <blockquote style={{ margin: 0, fontFamily: font.fontFamily, fontSize: '1.5rem', lineHeight: 1.55 }}>
            “{quoteText}”
          </blockquote>
          <div style={{ marginTop: 18, fontSize: '0.9rem', fontWeight: 600 }}>
            — {authorLabel} • ANGELRYN
          </div>
        </div>

        <div className="card-compact" style={{ display: 'grid', gap: 10 }}>
          <textarea className="textarea" rows={4} value={quoteText} onChange={(e) => setQuoteText(e.target.value)} />
          <input className="input" value={authorLabel} onChange={(e) => setAuthorLabel(e.target.value)} placeholder="Author signature" />
          <select className="select" value={bgKey} onChange={(e) => setBgKey(e.target.value)}>
            {QUOTE_BACKGROUNDS.map((b) => <option key={b.key} value={b.key}>{b.label}</option>)}
          </select>
          <select className="select" value={fontKey} onChange={(e) => setFontKey(e.target.value)}>
            {QUOTE_FONT_STYLES.map((f) => <option key={f.key} value={f.key}>{f.label}</option>)}
          </select>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <button type="button" className="btn btn-outline" onClick={handleDownloadPng}>
              <Download size={16} /> Export PNG
            </button>
            {currentUser && (
              <button
                type="button"
                className="btn btn-primary"
                onClick={async () => {
                  await createPost(currentUser, {
                    postType: 'QUOTE_CARD',
                    category: DEFAULT_POETRY_CATEGORIES[4],
                    title: 'Quote Studio Card',
                    body: quoteText,
                    quoteBackground: bgKey,
                    quoteFontStyle: fontKey,
                    hashtags: ['#QuoteStudio', '#ANGELRYN'],
                  });
                  onToast('Quote card published to feed!');
                }}
              >
                <Send size={16} /> Publish to Feed
              </button>
            )}
          </div>
          <canvas ref={canvasRef} style={{ display: 'none' }} />
        </div>
      </div>
    </div>
  );
};

export const AngelAiAndQuizPage: React.FC<{ onToast: (msg: string) => void }> = ({ onToast }) => {
  const [prompt, setPrompt] = useState('');
  const [draft, setDraft] = useState('');
  const [reply, setReply] = useState('');
  const [busy, setBusy] = useState(false);

  const [quizTopic, setQuizTopic] = useState('Filipino Poetry & Jose Rizal');
  const [quizDiff, setQuizDiff] = useState('Medium');
  const [quiz, setQuiz] = useState<AiQuizGame | null>(null);
  const [answers, setAnswers] = useState<Record<number, number>>({});
  const [quizBusy, setQuizBusy] = useState(false);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <Sparkles size={22} color="var(--gold)" />
          <h2 className="font-serif" style={{ margin: 0 }}>AI Assistant (Angel) & Literary Quiz Game</h2>
        </div>
        <p style={{ margin: '6px 0 0', color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
          Brainstorm Tagalog or English stanzas with Angel, or generate an interactive AI literary quiz.
        </p>
      </div>

      <div className="grid-2">
        {/* Angel Writing Assistant */}
        <div className="card-compact" style={{ display: 'grid', gap: 10 }}>
          <h3 className="font-serif" style={{ margin: 0 }}>Ask AI Assistant (Angel)</h3>
          <input
            className="input"
            value={prompt}
            onChange={(e) => setPrompt(e.target.value)}
            placeholder="e.g., Suggest 3 Tagalog metaphors about longing..."
          />
          <textarea
            className="textarea"
            rows={4}
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            placeholder="Optional: Paste your draft stanza here for gentle critique..."
          />
          <button
            type="button"
            className="btn btn-primary"
            disabled={busy || !prompt.trim()}
            onClick={async () => {
              setBusy(true);
              try {
                const res = await askAngelAi(prompt, draft);
                setReply(res);
              } catch (err: unknown) {
                onToast((err as Error).message);
              } finally {
                setBusy(false);
              }
            }}
          >
            <Sparkles size={16} /> {busy ? 'Angel is writing...' : 'Ask Angel'}
          </button>
          {reply && (
            <div className="card-compact" style={{ whiteSpace: 'pre-line', lineHeight: 1.6, fontSize: '0.9rem' }}>
              {reply}
            </div>
          )}
        </div>

        {/* Interactive Quiz Game */}
        <div className="card-compact" style={{ display: 'grid', gap: 10 }}>
          <h3 className="font-serif" style={{ margin: 0 }}>Interactive AI Literary Quiz</h3>
          <input className="input" value={quizTopic} onChange={(e) => setQuizTopic(e.target.value)} placeholder="Quiz topic" />
          <select className="select" value={quizDiff} onChange={(e) => setQuizDiff(e.target.value)}>
            <option value="Easy">Easy</option>
            <option value="Medium">Medium</option>
            <option value="Hard">Hard</option>
          </select>
          <button
            type="button"
            className="btn btn-gold"
            disabled={quizBusy}
            onClick={async () => {
              setQuizBusy(true);
              setAnswers({});
              try {
                const game = await generateAiQuiz(quizTopic, quizDiff);
                setQuiz(game);
              } catch (err: unknown) {
                onToast((err as Error).message);
              } finally {
                setQuizBusy(false);
              }
            }}
          >
            {quizBusy ? 'Generating Quiz...' : 'Generate 5-Question Quiz'}
          </button>

          {quiz && (
            <div style={{ display: 'grid', gap: 12, marginTop: 8 }}>
              <strong style={{ color: 'var(--gold)' }}>{quiz.title}</strong>
              {quiz.questions.map((q, qi) => {
                const picked = answers[qi];
                return (
                  <div key={qi} className="card-compact" style={{ display: 'grid', gap: 6 }}>
                    <div style={{ fontWeight: 600 }}>{qi + 1}. {q.question}</div>
                    {q.options.map((opt, oi) => {
                      const isCorrect = picked !== undefined && oi === q.correctIndex;
                      const isWrong = picked === oi && oi !== q.correctIndex;
                      return (
                        <button
                          key={oi}
                          type="button"
                          className={`pill ${picked === oi ? 'active' : ''}`}
                          style={{
                            justifyContent: 'flex-start',
                            borderColor: isCorrect ? 'var(--emerald)' : isWrong ? 'var(--danger)' : undefined,
                          }}
                          onClick={() => setAnswers((p) => ({ ...p, [qi]: oi }))}
                        >
                          {opt}
                        </button>
                      );
                    })}
                    {picked !== undefined && (
                      <div style={{ fontSize: '0.8rem', color: 'var(--lavender)' }}>{q.explanation}</div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export const LivePkPage: React.FC<{
  currentUser: UserProfile | null;
  rooms: LiveRoom[];
  onToast: (msg: string) => void;
}> = ({ currentUser, rooms, onToast }) => {
  const [activeRoom, setActiveRoom] = useState<LiveRoom | null>(null);
  const [chatMsgs, setChatMsgs] = useState<LiveChatMessage[]>([]);
  const [chatInput, setChatInput] = useState('');
  const [newTitle, setNewTitle] = useState('');
  const [newVerse, setNewVerse] = useState('');

  useEffect(() => {
    if (!activeRoom) return;
    return subscribeLiveRoomChat(activeRoom.id, setChatMsgs);
  }, [activeRoom?.id]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card">
        <h2 className="font-serif" style={{ margin: 0 }}><Flame size={22} color="var(--rose)" /> Live Poetry Stage & PK Battles</h2>
        <p style={{ margin: '4px 0 0', color: 'var(--text-secondary)', fontSize: '0.88rem' }}>
          Cheer favorite poets, send Sampaguita & Makata Crown gifts, and follow real-time spoken battles.
        </p>
      </div>

      {currentUser && (
        <form
          className="card-compact"
          style={{ display: 'grid', gap: 8 }}
          onSubmit={async (e) => {
            e.preventDefault();
            if (!newTitle.trim()) return;
            await createLiveRoom(currentUser, newTitle, 'Filipino Poetry', 'PK_BATTLE', newVerse);
            setNewTitle('');
            setNewVerse('');
            onToast('Live battle stage opened!');
          }}
        >
          <strong style={{ color: 'var(--gold)' }}>Host a Live PK Stage</strong>
          <input className="input" value={newTitle} onChange={(e) => setNewTitle(e.target.value)} placeholder="Stage title" required />
          <textarea className="textarea" rows={2} value={newVerse} onChange={(e) => setNewVerse(e.target.value)} placeholder="Opening verse..." />
          <button type="submit" className="btn btn-primary">Open Live Room</button>
        </form>
      )}

      <div className="grid-2">
        {rooms.map((r) => (
          <div key={r.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span className="badge-tag badge-gold">{r.status}</span>
              <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{r.category}</span>
            </div>
            <h4 className="font-serif" style={{ margin: 0 }}>{r.title}</h4>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem' }}>
              <span>{r.hostName}: <strong>{r.hostScore}</strong> pts</span>
              {r.opponentName && <span>{r.opponentName}: <strong>{r.opponentScore}</strong> pts</span>}
            </div>
            <button type="button" className="btn btn-outline" onClick={() => setActiveRoom(r)}>
              Enter Live Stage
            </button>
          </div>
        ))}
      </div>

      {activeRoom && currentUser && (
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 10 }}>
            <h3 className="font-serif" style={{ margin: 0 }}>{activeRoom.title}</h3>
            <button type="button" className="btn btn-ghost" onClick={() => setActiveRoom(null)}>Close</button>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
            <button type="button" className="btn btn-outline" onClick={() => cheerLiveRoom(currentUser, activeRoom.id, 'HOST', 5, '🌹 Sampaguita')}>
              🌹 Cheer Host (+5)
            </button>
            <button type="button" className="btn btn-gold" onClick={() => cheerLiveRoom(currentUser, activeRoom.id, 'HOST', 50, '📜 Golden Quill')}>
              📜 Golden Quill (+50)
            </button>
          </div>
          <div style={{ maxHeight: 200, overflowY: 'auto', display: 'grid', gap: 6, marginBottom: 10 }}>
            {chatMsgs.map((m) => (
              <div key={m.id} style={{ fontSize: '0.85rem' }}>
                <strong style={{ color: 'var(--lavender)' }}>{m.senderName}: </strong>{m.text}
              </div>
            ))}
          </div>
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              if (!chatInput.trim()) return;
              await sendLiveChatMessage(currentUser, activeRoom.id, chatInput);
              setChatInput('');
            }}
            style={{ display: 'flex', gap: 8 }}
          >
            <input className="input" value={chatInput} onChange={(e) => setChatInput(e.target.value)} placeholder="Send live comment..." />
            <button type="submit" className="btn btn-primary"><Send size={15} /></button>
          </form>
        </div>
      )}
    </div>
  );
};

export const FriendsPage: React.FC<{
  currentUser: UserProfile | null;
  writersById: Record<string, UserProfile>;
  friendships: Friendship[];
  incoming: FriendRequest[];
  onAuthorClick: (uid: string) => void;
  onToast: (msg: string) => void;
}> = ({ currentUser, writersById, friendships, incoming, onAuthorClick, onToast }) => {
  if (!currentUser) return <div className="card">Sign in to manage friends.</div>;
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="card">
        <h2 className="font-serif" style={{ margin: 0 }}>Friends Circle</h2>
      </div>
      {incoming.length > 0 && (
        <div className="card-compact" style={{ display: 'grid', gap: 8 }}>
          <strong style={{ color: 'var(--gold)' }}>Incoming Friend Requests ({incoming.length})</strong>
          {incoming.map((r) => (
            <div key={r.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
              <span>{r.fromName} (@{r.fromUsername})</span>
              <div style={{ display: 'flex', gap: 6 }}>
                <button type="button" className="btn btn-primary" onClick={async () => { await respondFriendRequest(currentUser, r, true); onToast('Friend request accepted!'); }}>Accept</button>
                <button type="button" className="btn btn-outline" onClick={() => respondFriendRequest(currentUser, r, false)}>Decline</button>
              </div>
            </div>
          ))}
        </div>
      )}
      <div className="grid-2">
        {friendships.map((f) => {
          const otherId = f.userIds.find((id) => id !== currentUser.userId) || '';
          const other = writersById[otherId];
          return (
            <div key={f.id} className="card-compact" style={{ display: 'flex', alignItems: 'center', gap: 10, cursor: 'pointer' }} onClick={() => onAuthorClick(otherId)}>
              <WriterAvatar user={other} name={f.userNames[otherId]} size={42} />
              <div>
                <strong>{other?.displayName || f.userNames[otherId] || 'Writer Friend'}</strong>
                {other && <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>@{other.username}</div>}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

export const NglWhispersPage: React.FC<{
  currentUser: UserProfile | null;
  writers: UserProfile[];
  inbox: AnonymousMessage[];
  highlightWhisperId?: string | null;
  onToast: (msg: string) => void;
}> = ({ currentUser, writers, inbox, highlightWhisperId, onToast }) => {
  const [recipientId, setRecipientId] = useState('');
  const [whisperText, setWhisperText] = useState('');
  const [consentReveal, setConsentReveal] = useState(false);
  const [needsHelp, setNeedsHelp] = useState(false);
  const [replyDrafts, setReplyDrafts] = useState<Record<string, string>>({});

  if (!currentUser) return <div className="card">Sign in to send & receive NGL anonymous whispers.</div>;
  const personalLink = `${window.location.origin}/?ngl=${currentUser.username}`;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card">
        <h2 className="font-serif" style={{ margin: 0 }}>Anonymous NGL Whispers</h2>
        <p style={{ margin: '4px 0 10px', color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
          Messages are strictly anonymous by default. Senders are never secretly exposed to recipients without explicit sender consent.
        </p>
        <div className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
          <code style={{ fontSize: '0.84rem', color: 'var(--gold)' }}>{personalLink}</code>
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => {
              navigator.clipboard?.writeText(personalLink);
              onToast('Personal NGL Whisper link copied!');
            }}
          >
            Copy Personal Link
          </button>
        </div>
      </div>

      {/* Send Anonymous Whisper */}
      <form
        className="card-compact"
        style={{ display: 'grid', gap: 10 }}
        onSubmit={async (e) => {
          e.preventDefault();
          const target = writers.find((w) => w.userId === recipientId);
          if (!target || !whisperText.trim()) return;
          await sendAnonymousWhisper(currentUser, target, whisperText, consentReveal, needsHelp);
          setWhisperText('');
          setNeedsHelp(false);
          onToast('Anonymous whisper sent safely!');
        }}
      >
        <strong style={{ color: 'var(--rose)' }}>Send an Anonymous Whisper</strong>
        <select className="select" value={recipientId} onChange={(e) => setRecipientId(e.target.value)} required>
          <option value="">Select recipient poet...</option>
          {writers
            .filter((w) => w.userId !== currentUser.userId && w.allowAnonymousMessages !== false)
            .map((w) => <option key={w.userId} value={w.userId}>{w.displayName} (@{w.username})</option>)}
        </select>
        <textarea className="textarea" rows={3} value={whisperText} onChange={(e) => setWhisperText(e.target.value)} placeholder="Write an anonymous compliment, poem, or note..." required />
        <label style={{ display: 'flex', gap: 8, fontSize: '0.83rem' }}>
          <input type="checkbox" checked={consentReveal} onChange={(e) => setConsentReveal(e.target.checked)} />
          Consent to let recipient reveal my identity (optional, disabled by default)
        </label>
        <label style={{ display: 'flex', gap: 8, fontSize: '0.83rem', color: 'var(--gold)' }}>
          <input type="checkbox" checked={needsHelp} onChange={(e) => setNeedsHelp(e.target.checked)} />
          I need Founder care/support (verified privately by AI Assistant Angel)
        </label>
        <button type="submit" className="btn btn-primary">Send Whisper</button>
      </form>

      {/* Inbox */}
      <div style={{ display: 'grid', gap: 10 }}>
        {inbox
          .filter((m) => !m.blocked)
          .map((m) => {
            const isHighlighted = highlightWhisperId === m.id;
            return (
            <div
              key={m.id}
              className="card-compact"
              style={{
                display: 'grid',
                gap: 8,
                borderColor: isHighlighted ? 'var(--gold)' : undefined,
                background: isHighlighted ? 'rgba(242,201,110,0.14)' : undefined,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                <span><Lock size={12} /> Anonymous Whisper {isHighlighted ? '• Opened' : ''}</span>
                <span>{formatDateTime(m.createdAt)}</span>
              </div>
              <p className="font-literary" style={{ margin: 0, fontSize: '1rem' }}>“{m.messageText}”</p>
              {m.repliedText && (
                <div style={{ fontSize: '0.85rem', color: 'var(--lavender)' }}>
                  Your reply: {m.repliedText}
                </div>
              )}
              {m.identityRevealed && m.revealedSenderName && (
                <div style={{ fontSize: '0.82rem', color: 'var(--emerald)' }}>
                  Consented sender: {m.revealedSenderName} (@{m.revealedSenderUsername})
                </div>
              )}
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <input
                  className="input"
                  style={{ flex: 1, minWidth: 180 }}
                  value={replyDrafts[m.id] || ''}
                  onChange={(e) => setReplyDrafts((p) => ({ ...p, [m.id]: e.target.value }))}
                  placeholder="Write a reply..."
                />
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={async () => {
                    const txt = replyDrafts[m.id]?.trim();
                    if (!txt) return;
                    await replyOrUpdateAnonymousWhisper(m.id, { repliedText: txt });
                    onToast('Reply saved!');
                  }}
                >
                  Reply
                </button>
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={async () => {
                    await submitReport(currentUser.userId, 'ANON_MESSAGE', m.id, m.recipientId, 'Abusive anonymous whisper');
                    await replyOrUpdateAnonymousWhisper(m.id, { blocked: true });
                    onToast('Message blocked & reported to safety team.');
                  }}
                >
                  Block & Report
                </button>
              </div>
            </div>
            );
          })}
      </div>
    </div>
  );
};

export const VerificationAndHelpPage: React.FC<{
  mode: 'verify' | 'help';
  currentUser: UserProfile | null;
  paymentConfig: PaymentConfig | null;
  myVerifications: VerificationRequest[];
  helpTickets: HelpTicket[];
  onToast: (msg: string) => void;
}> = ({ mode, currentUser, paymentConfig, myVerifications, helpTickets, onToast }) => {
  const [featureType, setFeatureType] = useState<'BLUE_BADGE' | 'ANON_IDENTITY_REVEAL'>('BLUE_BADGE');
  const [paymentMethod, setPaymentMethod] = useState<'GCASH' | 'STAPAY'>('GCASH');
  const [refNo, setRefNo] = useState('');
  const [proofData, setProofData] = useState('');

  const [subject, setSubject] = useState('');
  const [concern, setConcern] = useState('');
  const [activeTicket, setActiveTicket] = useState<HelpTicket | null>(null);
  const [ticketMsgs, setTicketMsgs] = useState<HelpChatMessage[]>([]);
  const [replyText, setReplyText] = useState('');

  useEffect(() => {
    if (!activeTicket) return;
    return subscribeHelpMessages(activeTicket.id, setTicketMsgs);
  }, [activeTicket?.id]);

  if (!currentUser) return <div className="card">Sign in with Google to continue.</div>;

  if (mode === 'verify') {
    const existing = myVerifications.find((v) => v.featureType === featureType);
    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div className="card">
          <h2 className="font-serif" style={{ margin: 0 }}><Award size={22} color="var(--blue-verify)" /> ₱49 Blue Verified Badge Program</h2>
          <p style={{ margin: '6px 0 0', color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
            Scan our official GCash / StaPay QR code, pay ₱49.00, enter your transaction reference number, and upload your receipt screenshot for Founder approval.
          </p>
        </div>

        <div className="grid-2">
          <div className="card-compact" style={{ textAlign: 'center' }}>
            <strong style={{ display: 'block', marginBottom: 8, color: 'var(--gold)' }}>
              Official GCash QR • {paymentConfig?.gcashAccountName || 'JA***N A. (+63 994 110 ••••)'}
            </strong>
            <img
              src={paymentConfig?.gcashQrData || '/images/img_official_gcash_qr.jpg'}
              alt="Official GCash QR"
              style={{ width: '100%', maxWidth: 280, borderRadius: 14, border: '1px solid var(--border-strong)' }}
            />
          </div>

          <form
            className="card-compact"
            style={{ display: 'grid', gap: 10 }}
            onSubmit={async (e) => {
              e.preventDefault();
              if (!refNo.trim() || !proofData) {
                onToast('Enter reference number and upload receipt screenshot.');
                return;
              }
              await submitVerificationRequest(currentUser, featureType, paymentMethod, refNo, proofData);
              onToast('Verification request submitted for Founder review!');
            }}
          >
            {existing && (
              <div className="badge-tag badge-gold">
                Current Status: {existing.status} {existing.adminNote ? `— ${existing.adminNote}` : ''}
              </div>
            )}
            <select className="select" value={featureType} onChange={(e) => setFeatureType(e.target.value as 'BLUE_BADGE' | 'ANON_IDENTITY_REVEAL')}>
              <option value="BLUE_BADGE">Blue Verified Badge (₱49.00)</option>
              <option value="ANON_IDENTITY_REVEAL">Consented Anonymous Reveal (₱49.00)</option>
            </select>
            <select className="select" value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value as 'GCASH' | 'STAPAY')}>
              <option value="GCASH">GCash</option>
              <option value="STAPAY">StaPay</option>
            </select>
            <input className="input" value={refNo} onChange={(e) => setRefNo(e.target.value)} placeholder="Transaction Reference Number" required />
            <label className="btn btn-outline" style={{ cursor: 'pointer' }}>
              <span>{proofData ? 'Receipt Screenshot Attached ✓' : 'Upload Payment Receipt Screenshot'}</span>
              <input
                type="file"
                accept="image/*"
                hidden
                onChange={async (e) => {
                  const f = e.target.files?.[0];
                  if (!f) return;
                  const url = await fileToCompressedImageDataUrl(f, 700, 240_000);
                  setProofData(url);
                }}
              />
            </label>
            <button type="submit" className="btn btn-gold">Submit ₱49 Verification</button>
          </form>
        </div>
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div className="card">
        <h2 className="font-serif" style={{ margin: 0 }}><HelpCircle size={22} color="var(--gold)" /> Need Help Desk (AI Assistant Angel)</h2>
        <p style={{ margin: '6px 0 0', color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
          Submit a concern verified by AI Assistant (Angel). A dedicated Founder Help Thread opens separately from your normal Messenger inbox.
        </p>
      </div>

      <form
        className="card-compact"
        style={{ display: 'grid', gap: 10 }}
        onSubmit={async (e) => {
          e.preventDefault();
          if (!subject.trim() || !concern.trim()) return;
          await createAngelHelpTicket(currentUser, subject, concern);
          setSubject('');
          setConcern('');
          onToast('Help ticket verified by Angel & delivered to Founder!');
        }}
      >
        <input className="input" value={subject} onChange={(e) => setSubject(e.target.value)} placeholder="Help topic / subject" required />
        <textarea className="textarea" rows={3} value={concern} onChange={(e) => setConcern(e.target.value)} placeholder="Describe how Angel & Founder can assist you..." required />
        <button type="submit" className="btn btn-primary">Verify with Angel & Send to Founder</button>
      </form>

      <div className="grid-2">
        {helpTickets.map((t) => (
          <div key={t.id} className="card-compact" style={{ cursor: 'pointer' }} onClick={() => setActiveTicket(t)}>
            <span className="badge-tag badge-gold">{t.status}</span>
            <h4 style={{ margin: '6px 0 4px' }}>{t.subject}</h4>
            <p style={{ margin: 0, fontSize: '0.82rem', color: 'var(--text-secondary)' }}>{t.lastMessageText}</p>
          </div>
        ))}
      </div>

      {activeTicket && (
        <div className="card">
          <strong>Help Conversation: {activeTicket.subject}</strong>
          <div style={{ maxHeight: 220, overflowY: 'auto', display: 'grid', gap: 8, margin: '10px 0' }}>
            {ticketMsgs.map((m) => (
              <div key={m.id} className="card-compact">
                <div style={{ fontSize: '0.76rem', color: m.senderRole === 'FOUNDER' ? 'var(--gold)' : 'var(--lavender)' }}>
                  {m.senderName} ({m.senderRole})
                </div>
                <div>{m.text}</div>
              </div>
            ))}
          </div>
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              if (!replyText.trim()) return;
              await sendHelpChatMessage(activeTicket, currentUser, 'USER', replyText);
              setReplyText('');
            }}
            style={{ display: 'flex', gap: 8 }}
          >
            <input className="input" value={replyText} onChange={(e) => setReplyText(e.target.value)} placeholder="Reply in help thread..." />
            <button type="submit" className="btn btn-primary">Send</button>
          </form>
        </div>
      )}
    </div>
  );
};

export const FounderControlPanelPage: React.FC<{
  currentUser: UserProfile;
  writers: UserProfile[];
  posts: Post[];
  books: Book[];
  reports: ReportItem[];
  verifications: VerificationRequest[];
  audits: AnonSafetyAudit[];
  helpTickets: HelpTicket[];
  onToast: (msg: string) => void;
}> = ({ currentUser, writers, posts, books, reports, verifications, audits, helpTickets, onToast }) => {
  const [annTitle, setAnnTitle] = useState('');
  const [annBody, setAnnBody] = useState('');
  const [founderReply, setFounderReply] = useState<Record<string, string>>({});

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card" style={{ borderColor: 'var(--gold)' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <Shield size={24} color="var(--gold)" />
          <h2 className="font-serif" style={{ margin: 0 }}>Founder Control Panel (Private Super Admin)</h2>
        </div>
        <p style={{ margin: '6px 0 0', color: 'var(--text-secondary)', fontSize: '0.88rem' }}>
          Authorized Founder workspace • {writers.length} Writers • {posts.length} Posts • {books.length} Books • {verifications.filter((v) => v.status === 'PENDING').length} Pending Badges • {helpTickets.filter((h) => h.unreadByFounder).length} Help Tickets
        </p>
      </div>

      {/* Create Announcement */}
      <form
        className="card-compact"
        style={{ display: 'grid', gap: 8 }}
        onSubmit={async (e) => {
          e.preventDefault();
          if (!annTitle.trim() || !annBody.trim()) return;
          await founderCreateAnnouncement(annTitle, annBody);
          setAnnTitle('');
          setAnnBody('');
          onToast('Official Founder announcement published!');
        }}
      >
        <strong style={{ color: 'var(--gold)' }}>Create Official Announcement</strong>
        <input className="input" value={annTitle} onChange={(e) => setAnnTitle(e.target.value)} placeholder="Announcement title" required />
        <textarea className="textarea" rows={2} value={annBody} onChange={(e) => setAnnBody(e.target.value)} placeholder="Announcement message..." required />
        <button type="submit" className="btn btn-gold">Broadcast Announcement</button>
      </form>

      {/* Verification Approvals */}
      <section className="card">
        <h3 className="font-serif" style={{ margin: '0 0 10px' }}>₱49 Verification Approvals ({verifications.length})</h3>
        <div style={{ display: 'grid', gap: 10 }}>
          {verifications.map((req) => (
            <div key={req.id} className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
              <div>
                <strong>{req.displayName || req.userId}</strong> • {req.featureType} • {req.paymentMethod} Ref: {req.transactionReference}
                <div style={{ fontSize: '0.78rem', color: 'var(--gold)' }}>Status: {req.status}</div>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <button type="button" className="btn btn-primary" onClick={async () => { await founderReviewVerification(currentUser.userId, req, true, 'Approved by Founder'); onToast('Verified badge approved!'); }}>
                  <CheckCircle2 size={15} /> Approve
                </button>
                <button type="button" className="btn btn-danger" onClick={async () => { await founderReviewVerification(currentUser.userId, req, false, 'Could not verify receipt'); onToast('Request rejected.'); }}>
                  Reject
                </button>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Help Desk Founder Inbox */}
      <section className="card">
        <h3 className="font-serif" style={{ margin: '0 0 10px' }}>Founder Help Desk Inbox ({helpTickets.length})</h3>
        <div style={{ display: 'grid', gap: 10 }}>
          {helpTickets.map((t) => (
            <div key={t.id} className="card-compact" style={{ display: 'grid', gap: 8 }}>
              <div>
                <span className="badge-tag badge-gold">{t.sourceType}</span> <strong>{t.subject}</strong> — {t.requesterName}
              </div>
              <div style={{ fontSize: '0.84rem', color: 'var(--lavender)' }}>Angel Summary: {t.angelSummary}</div>
              <div style={{ display: 'flex', gap: 8 }}>
                <input
                  className="input"
                  value={founderReply[t.id] || ''}
                  onChange={(e) => setFounderReply((p) => ({ ...p, [t.id]: e.target.value }))}
                  placeholder="Reply as Founder..."
                />
                <button
                  type="button"
                  className="btn btn-gold"
                  onClick={async () => {
                    const txt = founderReply[t.id]?.trim();
                    if (!txt) return;
                    await sendHelpChatMessage(t, currentUser, 'FOUNDER', txt);
                    setFounderReply((p) => ({ ...p, [t.id]: '' }));
                    onToast('Founder reply sent!');
                  }}
                >
                  Reply
                </button>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Writer Badges, Nominations & Moderation */}
      <section className="card">
        <h3 className="font-serif" style={{ margin: '0 0 10px' }}>Manage Writers, Free Blue Badges & Nominations</h3>
        <div style={{ display: 'grid', gap: 8, maxHeight: 360, overflowY: 'auto' }}>
          {writers.map((w) => (
            <div key={w.userId} className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
              <div>
                <strong>{w.displayName}</strong> (@{w.username}) • Badge: {w.verifiedBadgeTier || 'NONE'}
                {w.nominatedTitle && <span style={{ color: 'var(--gold)' }}> • {w.nominatedTitle}</span>}
              </div>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={async () => {
                    const next = w.verifiedBadgeTier === 'BLUE' ? 'NONE' : 'BLUE';
                    await founderGrantBadge(w.userId, next);
                    onToast(`Set badge to ${next}`);
                  }}
                >
                  {w.verifiedBadgeTier === 'BLUE' ? 'Revoke Blue' : 'Grant Free Blue'}
                </button>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={async () => {
                    const title = w.featured ? '' : 'Featured ANGELRYN Poet';
                    await founderNominateFeatureWriter(w.userId, !w.featured, title);
                    onToast(w.featured ? 'Unfeatured writer' : 'Featured & Nominated!');
                  }}
                >
                  {w.featured ? 'Unfeature' : 'Feature'}
                </button>
                <button
                  type="button"
                  className="btn btn-danger"
                  onClick={async () => {
                    await founderToggleUserRestriction(w.userId, !w.suspended, !w.restricted);
                    onToast(w.suspended ? 'User restored' : 'User suspended');
                  }}
                >
                  {w.suspended ? 'Restore' : 'Suspend'}
                </button>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Feature Content + Reports + Anon Safety Audits */}
      <div className="grid-2">
        <section className="card">
          <h3 className="font-serif" style={{ margin: '0 0 10px' }}>Feature Poems & Books</h3>
          <div style={{ display: 'grid', gap: 8, maxHeight: 240, overflowY: 'auto' }}>
            {posts.slice(0, 12).map((p) => (
              <div key={p.id} className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span style={{ fontSize: '0.84rem' }}>{p.title || p.body.slice(0, 40)}</span>
                <button type="button" className="pill" onClick={() => founderFeatureContent('posts', p.id, !p.featured)}>
                  {p.featured ? 'Unfeature' : 'Feature'}
                </button>
              </div>
            ))}
            {books.slice(0, 8).map((b) => (
              <div key={b.id} className="card-compact" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span style={{ fontSize: '0.84rem' }}>📚 {b.title}</span>
                <button type="button" className="pill" onClick={() => founderFeatureContent('books', b.id, !b.featured)}>
                  {b.featured ? 'Unfeature' : 'Feature'}
                </button>
              </div>
            ))}
          </div>
        </section>

        <section className="card">
          <h3 className="font-serif" style={{ margin: '0 0 10px' }}>Reports ({reports.length}) & Anon Safety Audits ({audits.length})</h3>
          <div style={{ display: 'grid', gap: 8, maxHeight: 240, overflowY: 'auto' }}>
            {reports.map((r) => (
              <div key={r.id} className="card-compact">
                <div style={{ fontSize: '0.82rem' }}>{r.targetType}: {r.reason} ({r.status})</div>
                {r.status === 'OPEN' && (
                  <button type="button" className="btn btn-outline" style={{ marginTop: 4 }} onClick={() => founderResolveReport(r.id, 'RESOLVED', 'Reviewed by Founder')}>
                    Resolve
                  </button>
                )}
              </div>
            ))}
            {audits.map((a) => (
              <div key={a.id} className="card-compact">
                <div style={{ fontSize: '0.8rem', color: 'var(--gold)' }}>
                  Anon Audit • Msg {a.messageId} • Sender: {a.senderName} (@{a.senderUsername})
                </div>
                {a.angelSummary && <div style={{ fontSize: '0.78rem' }}>{a.angelSummary}</div>}
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  );
};
