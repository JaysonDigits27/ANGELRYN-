import React, { useEffect, useRef, useState } from 'react';
import {
  Bookmark,
  Edit3,
  Eye,
  EyeOff,
  Film,
  Flag,
  Image as ImageIcon,
  Link as LinkIcon,
  MessageCircle,
  Repeat2,
  Send,
  Share2,
  SmilePlus,
  Sparkles,
  Trash2,
  UserCheck,
  UserPlus,
  X,
} from 'lucide-react';
import {
  askAngelAi,
  fileToCompressedImageDataUrl,
  readPostVideoAttachment,
} from '../lib/firebase';
import {
  addPostComment,
  createPost,
  deletePost,
  incrementPostShare,
  repostPost,
  subscribePostComments,
  toggleBookmark,
  toggleFollowWriter,
  togglePostReaction,
  updatePostDetails,
} from '../services/socialAndBooksService';
import { submitReport } from '../services/messengerAndAdminService';
import {
  DEFAULT_POETRY_CATEGORIES,
  POST_TYPE_LABELS,
  QUOTE_BACKGROUNDS,
  QUOTE_FONT_STYLES,
  REACTION_OPTIONS,
  formatRelativeTime,
  type Post,
  type PostComment,
  type PostType,
  type ReactionType,
  type UserProfile,
} from '../types/models';
import { VerifiedBadge, WriterAvatar } from './SharedUi';

export const PostCard: React.FC<{
  post: Post;
  author?: UserProfile;
  currentUser: UserProfile | null;
  myReaction?: ReactionType;
  isBookmarked: boolean;
  isFollowing: boolean;
  friendStatus?: 'NONE' | 'PENDING' | 'FRIENDS';
  onAddFriend?: (author: UserProfile) => void;
  onOpenComments: (post: Post) => void;
  onAuthorClick: (userId: string) => void;
  onFounderBadgeClick: () => void;
  onRequireSignIn?: () => void;
  onToast: (msg: string) => void;
}> = ({
  post,
  author,
  currentUser,
  myReaction,
  isBookmarked,
  isFollowing,
  friendStatus = 'NONE',
  onAddFriend,
  onOpenComments,
  onAuthorClick,
  onFounderBadgeClick,
  onRequireSignIn,
  onToast,
}) => {
  const [editing, setEditing] = useState(false);
  const [editTitle, setEditTitle] = useState(post.title);
  const [editBody, setEditBody] = useState(post.body);
  const [editCategory, setEditCategory] = useState(post.category);
  const [pickerOpen, setPickerOpen] = useState(false);
  const [repostOpen, setRepostOpen] = useState(false);
  const [busy, setBusy] = useState(false);

  const isMine = currentUser?.userId === post.authorId;
  const quoteBg = QUOTE_BACKGROUNDS.find((q) => q.key === post.quoteBackground);
  const quoteFont = QUOTE_FONT_STYLES.find((f) => f.key === post.quoteFontStyle);
  const activeRx = REACTION_OPTIONS.find((r) => r.type === myReaction);

  const mediaSrc = post.mediaData || post.mediaUri || '';
  const hasImage = post.mediaType === 'IMAGE' && Boolean(mediaSrc);
  const hasVideo = post.mediaType === 'VIDEO' && Boolean(mediaSrc);

  const handleSaveEdit = async () => {
    if (!editBody.trim()) return;
    setBusy(true);
    try {
      await updatePostDetails(post.id, {
        title: editTitle.trim(),
        body: editBody.trim(),
        category: editCategory,
      });
      setEditing(false);
      onToast('Post updated.');
    } finally {
      setBusy(false);
    }
  };

  const handleVisibilityToggle = async () => {
    const next = post.visibility === 'PUBLIC' ? 'PRIVATE' : 'PUBLIC';
    await updatePostDetails(post.id, { visibility: next });
    onToast(`Post visibility set to ${next}.`);
  };

  const handleDelete = async () => {
    if (!window.confirm('Delete this post permanently?')) return;
    await deletePost(
      post.id,
      post.authorId,
      post.postType === 'POEM' || post.postType === 'CHALLENGE_ENTRY'
    );
    onToast('Post deleted.');
  };

  const handleShare = async () => {
    await incrementPostShare(post.id);
    const shareText = `${post.title ? post.title + '\n\n' : ''}${post.body}\n— ${post.authorName} on ANGELRYN`;
    if (navigator.share) {
      await navigator.share({ title: post.title || 'ANGELRYN', text: shareText }).catch(() => undefined);
    } else if (navigator.clipboard) {
      await navigator.clipboard.writeText(shareText);
    }
    onToast('Link & work copied to share!');
  };

  const handleReport = async () => {
    if (!currentUser) return;
    const reason = window.prompt('Why are you reporting this post?');
    if (!reason || reason.trim().length < 3) return;
    await submitReport(currentUser.userId, 'POST', post.id, post.authorId, reason);
    onToast('Report submitted to Founder moderation.');
  };

  const triggerReaction = (rxType: ReactionType) => {
    if (!currentUser) {
      if (onRequireSignIn) onRequireSignIn();
      else onToast('Sign in with Google to react to posts.');
      return;
    }
    setPickerOpen(false);
    togglePostReaction(currentUser, post, rxType);
  };

  const isDefaultRepostCopy =
    Boolean(post.repostedFromPostId) &&
    post.repostedFromAuthorName &&
    post.body === `Reposted from ${post.repostedFromAuthorName}`;

  return (
    <article className="card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
      {/* Repost attribution strip */}
      {post.repostedFromPostId && (
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 6,
            fontSize: '0.78rem',
            color: 'var(--gold)',
            fontWeight: 600,
          }}
        >
          <Repeat2 size={14} />
          <span>
            {author?.displayName || post.authorName} reposted from{' '}
            <button
              type="button"
              onClick={() =>
                post.repostedFromAuthorId && onAuthorClick(post.repostedFromAuthorId)
              }
              style={{
                background: 'none',
                border: 'none',
                padding: 0,
                color: 'var(--lavender)',
                fontWeight: 700,
                cursor: post.repostedFromAuthorId ? 'pointer' : 'default',
              }}
            >
              @{post.repostedFromAuthorUsername || post.repostedFromAuthorName || 'writer'}
            </button>
          </span>
        </div>
      )}

      {/* Author Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 11, minWidth: 0 }}>
          <WriterAvatar
            user={author}
            name={post.authorName}
            avatarKey={post.authorAvatarKey}
            size={44}
            onClick={() => onAuthorClick(post.authorId)}
          />
          <div style={{ minWidth: 0 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
              <button
                type="button"
                onClick={() => onAuthorClick(post.authorId)}
                style={{
                  background: 'none',
                  border: 'none',
                  padding: 0,
                  color: 'var(--text-primary)',
                  fontWeight: 700,
                  fontSize: '0.96rem',
                  cursor: 'pointer',
                }}
              >
                {author?.displayName || post.authorName}
              </button>
              <VerifiedBadge tier={author?.verifiedBadgeTier} onGoldClick={onFounderBadgeClick} />
              {post.featured && <span className="badge-tag badge-gold">★ Featured</span>}
              {post.aiAssisted && <span className="badge-tag badge-blue">✨ AI-Assisted</span>}
            </div>
            <div style={{ fontSize: '0.77rem', color: 'var(--text-muted)', display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <span>@{author?.username || post.authorUsername}</span>
              <span>• {POST_TYPE_LABELS[post.postType] || post.postType}</span>
              <span>• {post.category}</span>
              <span>• {formatRelativeTime(post.createdAt)}</span>
              {post.visibility !== 'PUBLIC' && (
                <span style={{ color: 'var(--gold)' }}>• {post.visibility}</span>
              )}
            </div>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
          {currentUser && !isMine && author && (
            <>
              <button
                type="button"
                className={`pill ${isFollowing ? 'active' : ''}`}
                onClick={() => toggleFollowWriter(currentUser, author, isFollowing)}
              >
                {isFollowing ? <UserCheck size={13} /> : <UserPlus size={13} />}
                {isFollowing ? 'Following' : 'Follow'}
              </button>
              {onAddFriend && friendStatus !== 'FRIENDS' && (
                <button
                  type="button"
                  className="pill"
                  disabled={friendStatus === 'PENDING'}
                  onClick={() => onAddFriend(author)}
                  style={{
                    borderColor: friendStatus === 'PENDING' ? 'var(--gold)' : 'var(--border-strong)',
                    color: friendStatus === 'PENDING' ? 'var(--gold)' : 'var(--lavender)',
                  }}
                >
                  <UserPlus size={12} />
                  {friendStatus === 'PENDING' ? 'Requested' : 'Add Friend'}
                </button>
              )}
            </>
          )}
          {isMine && (
            <>
              <button
                type="button"
                className="btn btn-ghost"
                onClick={handleVisibilityToggle}
                title={`Switch visibility (currently ${post.visibility})`}
              >
                {post.visibility === 'PUBLIC' ? <Eye size={16} /> : <EyeOff size={16} />}
              </button>
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => setEditing(!editing)}
                title="Edit post"
              >
                <Edit3 size={16} />
              </button>
              <button
                type="button"
                className="btn btn-ghost"
                onClick={handleDelete}
                title="Delete post"
                style={{ color: 'var(--danger)' }}
              >
                <Trash2 size={16} />
              </button>
            </>
          )}
          {currentUser && !isMine && (
            <button type="button" className="btn btn-ghost" onClick={handleReport} title="Report post">
              <Flag size={15} />
            </button>
          )}
        </div>
      </div>

      {/* Body / Edit Form / Quoted Repost */}
      {editing ? (
        <div style={{ display: 'grid', gap: 10 }}>
          <input
            className="input"
            value={editTitle}
            onChange={(e) => setEditTitle(e.target.value)}
            placeholder="Title (optional)"
          />
          <select
            className="select"
            value={editCategory}
            onChange={(e) => setEditCategory(e.target.value)}
          >
            {DEFAULT_POETRY_CATEGORIES.map((c) => (
              <option key={c} value={c}>{c}</option>
            ))}
          </select>
          <textarea
            className="textarea"
            value={editBody}
            onChange={(e) => setEditBody(e.target.value)}
            rows={5}
          />
          <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
            <button type="button" className="btn btn-outline" onClick={() => setEditing(false)}>
              Cancel
            </button>
            <button type="button" className="btn btn-primary" disabled={busy} onClick={handleSaveEdit}>
              Save Changes
            </button>
          </div>
        </div>
      ) : post.postType === 'QUOTE_CARD' && !post.repostedFromPostId ? (
        <div
          style={{
            background: quoteBg?.style || 'linear-gradient(135deg, #0c1730 0%, #1d366b 100%)',
            color: quoteBg?.textColor || '#F7F3EB',
            padding: '28px 24px',
            borderRadius: 18,
            textAlign: 'center',
            border: '1px solid var(--border-strong)',
          }}
        >
          {post.title && (
            <div style={{ fontSize: '0.82rem', letterSpacing: '0.1em', textTransform: 'uppercase', opacity: 0.78, marginBottom: 10 }}>
              {post.title}
            </div>
          )}
          <blockquote
            style={{
              margin: 0,
              fontFamily: quoteFont?.fontFamily || "'Playfair Display', Georgia, serif",
              fontSize: '1.35rem',
              lineHeight: 1.55,
              whiteSpace: 'pre-line',
            }}
          >
            “{post.body}”
          </blockquote>
          <div style={{ marginTop: 14, fontSize: '0.85rem', opacity: 0.85, fontWeight: 600 }}>
            — {post.authorName} • ANGELRYN
          </div>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {!post.repostedFromPostId && post.title && (
            <h3 className="font-serif" style={{ margin: 0, fontSize: '1.18rem' }}>
              {post.title}
            </h3>
          )}
          {!isDefaultRepostCopy && (
            <p
              className={post.postType === 'POEM' && !post.repostedFromPostId ? 'font-literary' : undefined}
              style={{
                margin: 0,
                whiteSpace: 'pre-line',
                lineHeight: 1.65,
                fontSize: post.postType === 'POEM' ? '1.01rem' : '0.94rem',
                color: 'var(--text-primary)',
              }}
            >
              {post.body}
            </p>
          )}

          {post.repostedFromPostId && (
            <div className="repost-quote">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                <button
                  type="button"
                  onClick={() =>
                    post.repostedFromAuthorId && onAuthorClick(post.repostedFromAuthorId)
                  }
                  style={{
                    background: 'none',
                    border: 'none',
                    padding: 0,
                    color: 'var(--lavender)',
                    fontWeight: 700,
                    fontSize: '0.86rem',
                    cursor: post.repostedFromAuthorId ? 'pointer' : 'default',
                  }}
                >
                  {post.repostedFromAuthorName || 'Original Writer'}{' '}
                  {post.repostedFromAuthorUsername ? `(@${post.repostedFromAuthorUsername})` : ''}
                </button>
                <span style={{ fontSize: '0.74rem', color: 'var(--text-muted)' }}>Original Piece</span>
              </div>
              {post.repostedFromTitle && (
                <strong className="font-serif" style={{ fontSize: '1.02rem' }}>
                  {post.repostedFromTitle}
                </strong>
              )}
              {post.repostedFromBody && (
                <p
                  className="font-literary"
                  style={{
                    margin: 0,
                    whiteSpace: 'pre-line',
                    lineHeight: 1.55,
                    fontSize: '0.92rem',
                    color: 'var(--text-secondary)',
                  }}
                >
                  {post.repostedFromBody}
                </p>
              )}
            </div>
          )}
        </div>
      )}

      {/* Photo & Video Media */}
      {hasImage && (
        <div className="media-frame">
          <img
            src={mediaSrc}
            alt={post.title || 'Post photo'}
            loading="lazy"
          />
        </div>
      )}
      {hasVideo && (
        <div className="media-frame">
          <video
            src={mediaSrc}
            controls
            playsInline
            preload="metadata"
          />
          {post.videoDurationSec > 0 && (
            <span
              className="badge-tag"
              style={{
                position: 'absolute',
                top: 10,
                right: 10,
                background: 'rgba(9,19,38,0.82)',
                color: 'var(--text-primary)',
                border: '1px solid var(--border-subtle)',
              }}
            >
              {Math.floor(post.videoDurationSec / 60)}:
              {String(post.videoDurationSec % 60).padStart(2, '0')}
            </span>
          )}
        </div>
      )}

      {/* Hashtags */}
      {post.hashtags && post.hashtags.length > 0 && (
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {post.hashtags.map((tag) => (
            <span key={tag} style={{ fontSize: '0.78rem', color: 'var(--lavender)' }}>
              {tag.startsWith('#') ? tag : `#${tag}`}
            </span>
          ))}
        </div>
      )}

      {/* Single Clean Emoji Reaction Control + Actions */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          flexWrap: 'wrap',
          gap: 8,
          paddingTop: 10,
          borderTop: '1px solid var(--border-subtle)',
        }}
      >
        <div
          className="reaction-wrap"
          onMouseLeave={() => setPickerOpen(false)}
        >
          {pickerOpen && (
            <div className="reaction-popover" role="menu" aria-label="Choose reaction emoji">
              {REACTION_OPTIONS.map((rx) => (
                <button
                  key={rx.type}
                  type="button"
                  title={rx.label}
                  className={`reaction-emoji-btn ${myReaction === rx.type ? 'active' : ''}`}
                  onClick={() => triggerReaction(rx.type)}
                >
                  {rx.emoji}
                </button>
              ))}
            </div>
          )}

          <button
            type="button"
            className={`pill ${activeRx ? 'active' : ''}`}
            onClick={() => triggerReaction(activeRx ? activeRx.type : 'HEART')}
          >
            <span>{activeRx ? activeRx.emoji : '❤️'}</span>
            <span>{activeRx ? activeRx.label : 'Like'}</span>
            {post.likesCount > 0 && <span>· {post.likesCount}</span>}
          </button>

          <button
            type="button"
            className="pill"
            aria-label="Pick reaction emoji"
            title="Choose reaction emoji"
            onClick={() => setPickerOpen((prev) => !prev)}
            style={{ padding: '5px 8px' }}
          >
            <SmilePlus size={14} />
          </button>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <button
            type="button"
            className="btn btn-ghost"
            onClick={() => onOpenComments(post)}
            title="Comments"
          >
            <MessageCircle size={16} />
            <span>{post.commentsCount}</span>
          </button>

          <button
            type="button"
            className="btn btn-ghost"
            onClick={() => {
              if (!currentUser) {
                if (onRequireSignIn) onRequireSignIn();
                else onToast('Sign in to repost works.');
                return;
              }
              setRepostOpen(true);
            }}
            title="Repost to your feed"
          >
            <Repeat2 size={16} />
            <span>Repost</span>
          </button>

          <button
            type="button"
            className="btn btn-ghost"
            onClick={() => {
              if (!currentUser) {
                if (onRequireSignIn) onRequireSignIn();
                else onToast('Sign in to bookmark works.');
                return;
              }
              toggleBookmark(currentUser.userId, post, isBookmarked);
              onToast(isBookmarked ? 'Removed bookmark' : 'Saved to bookmarks');
            }}
            style={{ color: isBookmarked ? 'var(--gold)' : undefined }}
            title="Save bookmark"
          >
            <Bookmark size={16} fill={isBookmarked ? 'currentColor' : 'none'} />
          </button>

          <button type="button" className="btn btn-ghost" onClick={handleShare} title="Copy & share">
            <Share2 size={16} />
            {post.sharesCount > 0 && <span>{post.sharesCount}</span>}
          </button>
        </div>
      </div>

      {repostOpen && currentUser && (
        <RepostModal
          post={post}
          currentUser={currentUser}
          onClose={() => setRepostOpen(false)}
          onToast={onToast}
        />
      )}
    </article>
  );
};

const RepostModal: React.FC<{
  post: Post;
  currentUser: UserProfile;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({ post, currentUser, onClose, onToast }) => {
  const [commentary, setCommentary] = useState('');
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      await repostPost(currentUser, post, commentary);
      onToast('Reposted to your feed!');
      onClose();
    } catch (err: unknown) {
      onToast((err as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" style={{ maxWidth: 500 }} onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 className="font-serif" style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Repeat2 size={18} color="var(--gold)" /> Repost to Feed
          </h3>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 12 }}>
          <textarea
            className="textarea"
            rows={3}
            value={commentary}
            onChange={(e) => setCommentary(e.target.value)}
            placeholder="Add your own note or thoughts (optional)..."
          />

          <div className="repost-quote">
            <strong style={{ fontSize: '0.84rem', color: 'var(--lavender)' }}>
              {post.repostedFromAuthorName || post.authorName}
            </strong>
            {(post.repostedFromTitle || post.title) && (
              <strong className="font-serif">{post.repostedFromTitle || post.title}</strong>
            )}
            <p style={{ margin: 0, fontSize: '0.84rem', color: 'var(--text-secondary)', maxHeight: 110, overflow: 'hidden' }}>
              {post.repostedFromBody || post.body}
            </p>
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
            <button type="button" className="btn btn-outline" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={busy}>
              {busy ? 'Reposting...' : 'Repost Now'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export const CommentsModal: React.FC<{
  post: Post;
  currentUser: UserProfile | null;
  highlightCommentId?: string | null;
  onClose: () => void;
  onAuthorClick: (uid: string) => void;
}> = ({ post, currentUser, highlightCommentId, onClose, onAuthorClick }) => {
  const [comments, setComments] = useState<PostComment[]>([]);
  const [text, setText] = useState('');
  const [replyTo, setReplyTo] = useState<PostComment | null>(null);
  const [sending, setSending] = useState(false);
  const highlightRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    return subscribePostComments(post.id, setComments);
  }, [post.id]);

  useEffect(() => {
    if (highlightCommentId && highlightRef.current) {
      highlightRef.current.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }, [comments, highlightCommentId]);

  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!currentUser || !text.trim()) return;
    setSending(true);
    try {
      await addPostComment(currentUser, post, text, replyTo?.id);
      setText('');
      setReplyTo(null);
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <div>
            <h3 className="font-serif" style={{ margin: 0 }}>{post.title || 'Discussion & Comments'}</h3>
            <p style={{ margin: '2px 0 0', fontSize: '0.8rem', color: 'var(--text-muted)' }}>
              by {post.authorName}
            </p>
          </div>
          <button type="button" className="btn btn-ghost" onClick={onClose}><X size={18} /></button>
        </div>

        <div className="card-compact" style={{ marginBottom: 14, maxHeight: 150, overflowY: 'auto' }}>
          <p style={{ margin: 0, whiteSpace: 'pre-line', fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
            {post.body}
          </p>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 10, maxHeight: 280, overflowY: 'auto', marginBottom: 14 }}>
          {comments.length === 0 ? (
            <p style={{ color: 'var(--text-muted)', fontSize: '0.88rem' }}>
              No comments yet. Leave the first encouraging literary critique!
            </p>
          ) : (
            comments.map((c) => {
              const highlighted = highlightCommentId === c.id;
              return (
                <div
                  key={c.id}
                  ref={highlighted ? highlightRef : null}
                  className="card-compact"
                  style={{
                    borderColor: highlighted ? 'var(--gold)' : undefined,
                    background: highlighted ? 'rgba(242, 201, 110, 0.16)' : undefined,
                    marginLeft: c.parentCommentId ? 20 : 0,
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.8rem', marginBottom: 4 }}>
                    <button
                      type="button"
                      onClick={() => onAuthorClick(c.authorId)}
                      style={{ background: 'none', border: 'none', color: 'var(--lavender)', fontWeight: 700, padding: 0, cursor: 'pointer' }}
                    >
                      {c.authorName} (@{c.authorUsername})
                    </button>
                    <span style={{ color: 'var(--text-muted)' }}>{formatRelativeTime(c.createdAt)}</span>
                  </div>
                  <p style={{ margin: 0, fontSize: '0.9rem', lineHeight: 1.45 }}>{c.body}</p>
                  {currentUser && (
                    <button
                      type="button"
                      className="btn btn-ghost"
                      style={{ fontSize: '0.75rem', padding: '2px 6px', marginTop: 4 }}
                      onClick={() => setReplyTo(c)}
                    >
                      Reply
                    </button>
                  )}
                </div>
              );
            })
          )}
        </div>

        {currentUser ? (
          <form onSubmit={handleSend} style={{ display: 'grid', gap: 8 }}>
            {replyTo && (
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.8rem', color: 'var(--gold)' }}>
                <span>Replying to {replyTo.authorName}</span>
                <button type="button" className="btn btn-ghost" onClick={() => setReplyTo(null)}>Cancel</button>
              </div>
            )}
            <div style={{ display: 'flex', gap: 8 }}>
              <input
                className="input"
                value={text}
                onChange={(e) => setText(e.target.value)}
                placeholder="Write a thoughtful comment..."
              />
              <button type="submit" className="btn btn-primary" disabled={sending || !text.trim()}>
                <Send size={16} />
              </button>
            </div>
          </form>
        ) : (
          <p style={{ margin: 0, fontSize: '0.85rem', color: 'var(--text-muted)' }}>Sign in to comment.</p>
        )}
      </div>
    </div>
  );
};

export const ComposePostModal: React.FC<{
  currentUser: UserProfile;
  defaultType?: PostType;
  challengeId?: string;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({ currentUser, defaultType = 'POEM', challengeId, onClose, onToast }) => {
  const [postType, setPostType] = useState<PostType>(defaultType);
  const [category, setCategory] = useState<string>(DEFAULT_POETRY_CATEGORIES[0]);
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [hashtagsRaw, setHashtagsRaw] = useState('#ANGELRYN #Poetry');
  const [visibility, setVisibility] = useState<'PUBLIC' | 'PRIVATE'>('PUBLIC');
  const [quoteBackground, setQuoteBackground] = useState('midnight_navy');
  const [quoteFontStyle, setQuoteFontStyle] = useState('SERIF');
  const [mediaKind, setMediaKind] = useState<'NONE' | 'IMAGE' | 'VIDEO'>('NONE');
  const [mediaData, setMediaData] = useState<string | undefined>(undefined);
  const [mediaUri, setMediaUri] = useState('');
  const [videoDurationSec, setVideoDurationSec] = useState(0);
  const [showUrlInput, setShowUrlInput] = useState(defaultType === 'VIDEO');
  const [aiAssisted, setAiAssisted] = useState(false);
  const [aiBusy, setAiBusy] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const handleImagePick = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await fileToCompressedImageDataUrl(file);
      setMediaKind('IMAGE');
      setMediaData(dataUrl);
      setMediaUri('');
      setVideoDurationSec(0);
      setShowUrlInput(false);
      onToast('Photo compressed & ready!');
    } catch (err: unknown) {
      onToast((err as Error).message);
    }
  };

  const handleVideoPick = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const { mediaData: videoData, durationSec } = await readPostVideoAttachment(file);
      setMediaKind('VIDEO');
      setMediaData(videoData);
      setMediaUri('');
      setVideoDurationSec(durationSec);
      if (postType === 'POEM') setPostType('VIDEO');
      onToast('Video clip attached cleanly!');
    } catch (err: unknown) {
      onToast((err as Error).message);
    }
  };

  const handleAskAngelPolish = async () => {
    if (!body.trim()) {
      onToast('Write a draft line or theme first so Angel can help polish it.');
      return;
    }
    setAiBusy(true);
    try {
      const result = await askAngelAi(
        `Refine and suggest an evocative title and polished literary lines for this ${postType} in ${category}. Keep the author's heart intact:`,
        `${title ? title + '\n' : ''}${body}`
      );
      setBody(result);
      setAiAssisted(true);
      onToast('Angel AI refined your draft!');
    } catch (err: unknown) {
      onToast((err as Error).message);
    } finally {
      setAiBusy(false);
    }
  };

  const resolvedMediaUri = mediaUri.trim();
  const effectiveMediaType: 'NONE' | 'IMAGE' | 'VIDEO' = mediaData
    ? mediaKind
    : resolvedMediaUri
    ? postType === 'VIDEO' || /\.(mp4|webm|mov)(\?|$)/i.test(resolvedMediaUri)
      ? 'VIDEO'
      : 'IMAGE'
    : 'NONE';

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!body.trim() && effectiveMediaType === 'NONE') {
      onToast('Write your verse/thoughts or attach a photo or video first.');
      return;
    }
    setSubmitting(true);
    try {
      const tags = hashtagsRaw
        .split(/[\s,]+/)
        .map((t) => t.trim())
        .filter(Boolean)
        .map((t) => (t.startsWith('#') ? t : `#${t}`))
        .slice(0, 10);

      const finalBody =
        body.trim() ||
        (effectiveMediaType === 'VIDEO' ? 'Shared a video story' : 'Shared a photo moment');

      await createPost(currentUser, {
        postType,
        category,
        title,
        body: finalBody,
        quoteBackground,
        quoteFontStyle,
        mediaType: effectiveMediaType,
        mediaData,
        mediaUri: resolvedMediaUri || undefined,
        videoDurationSec,
        hashtags: tags,
        challengeId,
        aiAssisted,
        visibility,
      });
      onToast('Published cleanly to ANGELRYN!');
      onClose();
    } catch (err: unknown) {
      onToast((err as Error).message);
    } finally {
      setSubmitting(false);
    }
  };

  const clearMedia = () => {
    setMediaKind('NONE');
    setMediaData(undefined);
    setMediaUri('');
    setVideoDurationSec(0);
  };

  const previewSrc = mediaData || resolvedMediaUri;

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <h3 className="font-serif" style={{ margin: 0 }}>Create Literary Work or Media Post</h3>
          <button type="button" className="btn btn-ghost" onClick={onClose}><X size={18} /></button>
        </div>

        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 12 }}>
          <div className="grid-2">
            <div>
              <label style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>Format</label>
              <select
                className="select"
                value={postType}
                onChange={(e) => setPostType(e.target.value as PostType)}
              >
                {Object.entries(POST_TYPE_LABELS).map(([k, lbl]) => (
                  <option key={k} value={k}>{lbl}</option>
                ))}
              </select>
            </div>
            <div>
              <label style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>Category</label>
              <select
                className="select"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
              >
                {DEFAULT_POETRY_CATEGORIES.map((c) => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
            </div>
          </div>

          <input
            className="input"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Title or headline (optional)"
          />

          <textarea
            className="textarea"
            rows={5}
            value={body}
            onChange={(e) => setBody(e.target.value)}
            placeholder="Pour your verses, caption your photo/video, or share a reflection..."
          />

          {postType === 'QUOTE_CARD' && (
            <div className="grid-2">
              <select
                className="select"
                value={quoteBackground}
                onChange={(e) => setQuoteBackground(e.target.value)}
              >
                {QUOTE_BACKGROUNDS.map((b) => (
                  <option key={b.key} value={b.key}>{b.label}</option>
                ))}
              </select>
              <select
                className="select"
                value={quoteFontStyle}
                onChange={(e) => setQuoteFontStyle(e.target.value)}
              >
                {QUOTE_FONT_STYLES.map((f) => (
                  <option key={f.key} value={f.key}>{f.label}</option>
                ))}
              </select>
            </div>
          )}

          <div className="grid-2">
            <input
              className="input"
              value={hashtagsRaw}
              onChange={(e) => setHashtagsRaw(e.target.value)}
              placeholder="#Tags"
            />
            <select
              className="select"
              value={visibility}
              onChange={(e) => setVisibility(e.target.value as 'PUBLIC' | 'PRIVATE')}
            >
              <option value="PUBLIC">Public (Visible to everyone)</option>
              <option value="PRIVATE">Private (Personal notebook)</option>
            </select>
          </div>

          <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
            <label className="btn btn-outline" style={{ cursor: 'pointer' }}>
              <ImageIcon size={16} />
              <span>{mediaKind === 'IMAGE' && mediaData ? 'Change Photo' : 'Photo'}</span>
              <input type="file" accept="image/*" hidden onChange={handleImagePick} />
            </label>
            <label className="btn btn-outline" style={{ cursor: 'pointer' }}>
              <Film size={16} color="var(--lavender)" />
              <span>{mediaKind === 'VIDEO' && mediaData ? 'Change Video' : 'Video Clip'}</span>
              <input type="file" accept="video/mp4,video/webm,video/*" hidden onChange={handleVideoPick} />
            </label>
            <button
              type="button"
              className="btn btn-outline"
              onClick={() => setShowUrlInput((v) => !v)}
            >
              <LinkIcon size={15} />
              <span>Media URL</span>
            </button>
            <button
              type="button"
              className="btn btn-outline"
              disabled={aiBusy}
              onClick={handleAskAngelPolish}
            >
              <Sparkles size={16} color="var(--gold)" />
              <span>{aiBusy ? 'Angel thinking...' : 'Polish with AI'}</span>
            </button>
            {(mediaData || resolvedMediaUri) && (
              <button type="button" className="btn btn-ghost" onClick={clearMedia}>
                Clear Media
              </button>
            )}
          </div>

          {showUrlInput && (
            <input
              className="input"
              value={mediaUri}
              onChange={(e) => {
                setMediaUri(e.target.value);
                if (e.target.value.trim()) {
                  setMediaData(undefined);
                }
              }}
              placeholder="Paste direct HTTPS photo or .mp4/.webm video link (optional)"
            />
          )}

          {previewSrc && effectiveMediaType === 'IMAGE' && (
            <div className="media-frame">
              <img src={previewSrc} alt="Attachment preview" style={{ maxHeight: 210 }} />
            </div>
          )}

          {previewSrc && effectiveMediaType === 'VIDEO' && (
            <div className="media-frame">
              <video src={previewSrc} controls playsInline style={{ maxHeight: 220 }} />
            </div>
          )}

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 6 }}>
            <button type="button" className="btn btn-outline" onClick={onClose}>Cancel</button>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Publishing...' : 'Publish Work'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
