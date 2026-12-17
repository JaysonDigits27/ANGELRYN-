import React, { useState } from 'react';
import {
  Bell,
  BookMarked,
  CheckCheck,
  Edit3,
  HelpCircle,
  LogOut,
  MessageCircle,
  Settings,
  Shield,
  Sparkles,
  UserCheck,
  UserPlus,
  X,
} from 'lucide-react';
import { fileToCompressedImageDataUrl, signOutUser } from '../lib/firebase';
import {
  markAllNotificationsRead,
  markNotificationRead,
  sendFriendRequest,
  toggleFollowWriter,
  updateOwnProfile,
} from '../services/socialAndBooksService';
import {
  ACTIVITY_MOOD_PRESETS,
  COVER_THEMES,
  DEFAULT_POETRY_CATEGORIES,
  formatDateTime,
  getCoverGradient,
  isUserOnline,
  type BookmarkItem,
  type FriendRequest,
  type Friendship,
  type NotificationItem,
  type Post,
  type UserProfile,
} from '../types/models';
import { PostCard } from '../components/PostCardAndComments';
import { VerifiedBadge, WriterAvatar } from '../components/SharedUi';
import type { NavRoute } from '../components/Layout';

export const NotificationsPage: React.FC<{
  currentUser: UserProfile | null;
  notifications: NotificationItem[];
  onNotificationClick: (n: NotificationItem) => void;
  onToast: (msg: string) => void;
}> = ({ currentUser, notifications, onNotificationClick, onToast }) => {
  if (!currentUser) {
    return (
      <div className="card" style={{ textAlign: 'center', padding: 32 }}>
        <Bell size={34} color="var(--lavender)" />
        <h3 className="font-serif">Interactive Notifications</h3>
        <p style={{ color: 'var(--text-muted)' }}>Sign in to view real-time likes, comments, follows, messages, and whispers.</p>
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
        <div>
          <h2 className="font-serif" style={{ margin: 0 }}>Notifications</h2>
          <p style={{ margin: '4px 0 0', fontSize: '0.86rem', color: 'var(--text-secondary)' }}>
            Click any notification to jump directly to the post, highlighted comment, writer profile, conversation, or whisper.
          </p>
        </div>
        <button
          type="button"
          className="btn btn-outline"
          onClick={async () => {
            await markAllNotificationsRead(currentUser.userId, notifications);
            onToast('All notifications marked read.');
          }}
        >
          <CheckCheck size={16} /> Mark All Read
        </button>
      </div>

      {notifications.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 30, color: 'var(--text-muted)' }}>
          All caught up! New reactions, comments, follows, and whispers appear here.
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {notifications.map((n) => (
            <button
              key={n.id}
              type="button"
              onClick={async () => {
                if (!n.readStatus) {
                  await markNotificationRead(currentUser.userId, n.id).catch(() => undefined);
                }
                onNotificationClick(n);
              }}
              className="card-compact"
              style={{
                textAlign: 'left',
                display: 'flex',
                alignItems: 'center',
                gap: 12,
                cursor: 'pointer',
                borderColor: !n.readStatus ? 'var(--lavender)' : undefined,
                background: !n.readStatus ? 'rgba(203,180,246,0.12)' : undefined,
              }}
            >
              <WriterAvatar
                name={n.actorName}
                avatarKey={n.actorAvatarKey}
                avatarData={n.actorAvatarData}
                size={44}
                showOnline={false}
              />
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <strong>{n.actorName}</strong>
                    {n.actorUsername && (
                      <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>@{n.actorUsername}</span>
                    )}
                    <span className="badge-tag badge-blue">{n.type.replace(/_/g, ' ')}</span>
                  </div>
                  <span style={{ fontSize: '0.74rem', color: 'var(--text-muted)' }}>
                    {formatDateTime(n.createdAt)}
                  </span>
                </div>
                <p style={{ margin: '4px 0 0', fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
                  {n.message}
                </p>
              </div>
              {!n.readStatus && (
                <span style={{ width: 9, height: 9, borderRadius: 99, background: 'var(--gold)', flexShrink: 0 }} />
              )}
            </button>
          ))}
        </div>
      )}
    </div>
  );
};

export const ProfilePage: React.FC<{
  profileUser: UserProfile | null;
  currentUser: UserProfile | null;
  isAdmin: boolean;
  posts: Post[];
  bookmarks: BookmarkItem[];
  followingSet: Set<string>;
  friendships: Friendship[];
  outgoingRequests: FriendRequest[];
  incomingRequests: FriendRequest[];
  onNavigate: (r: NavRoute) => void;
  onMessageWriter: (u: UserProfile) => void;
  onOpenComments: (p: Post) => void;
  onAuthorClick: (uid: string) => void;
  onFounderBadgeClick: () => void;
  onToast: (msg: string) => void;
}> = ({
  profileUser,
  currentUser,
  isAdmin,
  posts,
  bookmarks,
  followingSet,
  friendships,
  outgoingRequests,
  onNavigate,
  onMessageWriter,
  onOpenComments,
  onAuthorClick,
  onFounderBadgeClick,
  onToast,
}) => {
  const [editOpen, setEditOpen] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [profileTab, setProfileTab] = useState<'POSTS' | 'BOOKMARKS'>('POSTS');

  if (!profileUser) {
    return (
      <div className="card" style={{ textAlign: 'center', padding: 34 }}>
        <h3 className="font-serif">Writer Profile</h3>
        <p style={{ color: 'var(--text-muted)' }}>Sign in with Google or select a writer to inspect their literary profile.</p>
      </div>
    );
  }

  const isMe = currentUser?.userId === profileUser.userId;
  const userPosts = posts.filter((p) => p.authorId === profileUser.userId);
  const isFollowing = followingSet.has(profileUser.userId);
  const isFriend = friendships.some((f) => f.userIds.includes(profileUser.userId));
  const requestPending = outgoingRequests.some((r) => r.toUserId === profileUser.userId);

  const handleAvatarUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !isMe) return;
    try {
      const dataUrl = await fileToCompressedImageDataUrl(file, 420, 180_000);
      await updateOwnProfile(profileUser.userId, { avatarData: dataUrl });
      onToast('Profile picture updated!');
    } catch (err: unknown) {
      onToast((err as Error).message);
    }
  };

  const handleCoverUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !isMe) return;
    try {
      const dataUrl = await fileToCompressedImageDataUrl(file, 900, 260_000);
      await updateOwnProfile(profileUser.userId, { coverData: dataUrl });
      onToast('Cover photo updated!');
    } catch (err: unknown) {
      onToast((err as Error).message);
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card" style={{ padding: 0, overflow: 'hidden' }}>
        {/* Cover */}
        <div
          style={{
            height: 180,
            background: profileUser.coverData
              ? `url(${profileUser.coverData}) center/cover`
              : getCoverGradient(profileUser.coverTheme),
            position: 'relative',
            padding: 16,
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'flex-start',
          }}
        >
          <span className="badge-tag badge-blue">
            {profileUser.publicAccount ? 'Public Profile' : 'Private Profile'}
          </span>
          {isMe && (
            <label className="btn btn-outline" style={{ background: 'rgba(9,19,38,0.75)', cursor: 'pointer' }}>
              Edit Cover
              <input type="file" accept="image/*" hidden onChange={handleCoverUpload} />
            </label>
          )}
        </div>

        {/* Profile Info */}
        <div style={{ padding: '0 22px 22px', marginTop: -42 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', flexWrap: 'wrap', gap: 12 }}>
            <div style={{ position: 'relative' }}>
              <WriterAvatar user={profileUser} size={86} />
              {isMe && (
                <label
                  style={{
                    position: 'absolute',
                    bottom: 0,
                    right: 0,
                    background: 'var(--lavender)',
                    color: '#111',
                    borderRadius: 99,
                    padding: 6,
                    cursor: 'pointer',
                    display: 'flex',
                  }}
                  title="Change profile photo"
                >
                  <Edit3 size={13} />
                  <input type="file" accept="image/*" hidden onChange={handleAvatarUpload} />
                </label>
              )}
            </div>

            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              {isMe ? (
                <>
                  <button type="button" className="btn btn-primary" onClick={() => setEditOpen(true)}>
                    <Edit3 size={15} /> Edit Profile & Intro
                  </button>
                  <button type="button" className="btn btn-outline" onClick={() => setSettingsOpen(true)}>
                    <Settings size={15} /> Settings
                  </button>
                </>
              ) : currentUser ? (
                <>
                  <button
                    type="button"
                    className={`btn ${isFollowing ? 'btn-outline' : 'btn-primary'}`}
                    onClick={() => toggleFollowWriter(currentUser, profileUser, isFollowing)}
                  >
                    {isFollowing ? <UserCheck size={15} /> : <UserPlus size={15} />}
                    {isFollowing ? 'Following' : 'Follow'}
                  </button>
                  <button type="button" className="btn btn-outline" onClick={() => onMessageWriter(profileUser)}>
                    <MessageCircle size={15} /> Message
                  </button>
                  {!isFriend && !requestPending && (
                    <button
                      type="button"
                      className="btn btn-outline"
                      onClick={async () => {
                        await sendFriendRequest(currentUser, profileUser);
                        onToast('Friend request sent!');
                      }}
                    >
                      Add Friend
                    </button>
                  )}
                  <button type="button" className="btn btn-gold" onClick={() => onNavigate('ngl')}>
                    <Sparkles size={15} /> Send NGL Whisper
                  </button>
                </>
              ) : null}
            </div>
          </div>

          <div style={{ marginTop: 12 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              <h2 className="font-serif" style={{ margin: 0 }}>{profileUser.displayName}</h2>
              <VerifiedBadge tier={profileUser.verifiedBadgeTier} onGoldClick={onFounderBadgeClick} />
              {profileUser.nominatedTitle && (
                <span className="badge-tag badge-gold">🏆 {profileUser.nominatedTitle}</span>
              )}
            </div>
            <div style={{ fontSize: '0.86rem', color: 'var(--lavender)', marginTop: 2 }}>
              @{profileUser.username} • {profileUser.favoriteCategory}
              {isUserOnline(profileUser) ? ' • ● Online now' : ''}
              {profileUser.activityStatus ? ` • ${profileUser.activityStatus}` : ''}
            </div>
            <p style={{ margin: '10px 0 0', color: 'var(--text-secondary)', lineHeight: 1.55 }}>
              {profileUser.bio}
            </p>
          </div>

          {/* Stats */}
          <div style={{ display: 'flex', gap: 20, flexWrap: 'wrap', marginTop: 16, paddingTop: 14, borderTop: '1px solid var(--border-subtle)' }}>
            <span><strong>{profileUser.poemsCount}</strong> Poems</span>
            <span><strong>{profileUser.booksCount}</strong> Books</span>
            <span><strong>{profileUser.followersCount}</strong> Followers</span>
            <span><strong>{profileUser.followingCount}</strong> Following</span>
            <span><strong>{profileUser.likesReceivedCount}</strong> Likes</span>
          </div>
        </div>
      </div>

      {/* Intro Card */}
      <div className="card-compact">
        <strong style={{ color: 'var(--gold)' }}>Intro & Details</strong>
        <div className="grid-2" style={{ marginTop: 8, fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
          <div>Nickname: {profileUser.nickname || 'Not set'}</div>
          <div>Location: {profileUser.location || 'Not set'}</div>
          <div>Gender: {profileUser.gender || 'Not set'}</div>
          <div>Favorite Genre: {profileUser.favoriteCategory}</div>
        </div>
      </div>

      {/* Posts / Bookmarks Tabs */}
      {isMe && (
        <div style={{ display: 'flex', gap: 8 }}>
          <button type="button" className={`pill ${profileTab === 'POSTS' ? 'active' : ''}`} onClick={() => setProfileTab('POSTS')}>
            Published Works ({userPosts.length})
          </button>
          <button type="button" className={`pill ${profileTab === 'BOOKMARKS' ? 'active' : ''}`} onClick={() => setProfileTab('BOOKMARKS')}>
            <BookMarked size={13} /> Saved Bookmarks ({bookmarks.length})
          </button>
        </div>
      )}

      {profileTab === 'POSTS' ? (
        userPosts.length === 0 ? (
          <div className="card" style={{ textAlign: 'center', color: 'var(--text-muted)' }}>
            No published works visible yet.
          </div>
        ) : (
          userPosts.map((p) => (
            <PostCard
              key={p.id}
              post={p}
              author={profileUser}
              currentUser={currentUser}
              isBookmarked={bookmarks.some((b) => b.postId === p.id)}
              isFollowing={isFollowing}
              friendStatus={isFriend ? 'FRIENDS' : requestPending ? 'PENDING' : 'NONE'}
              onAddFriend={async (target) => {
                if (!currentUser) return;
                await sendFriendRequest(currentUser, target);
                onToast('Friend request sent!');
              }}
              onOpenComments={onOpenComments}
              onAuthorClick={onAuthorClick}
              onFounderBadgeClick={onFounderBadgeClick}
              onToast={onToast}
            />
          ))
        )
      ) : (
        <div className="grid-2">
          {bookmarks.map((b) => (
            <div key={b.id} className="card-compact">
              <strong>{b.postTitle}</strong>
              <div style={{ fontSize: '0.8rem', color: 'var(--lavender)' }}>
                {b.authorName} • {b.category}
              </div>
            </div>
          ))}
        </div>
      )}

      {editOpen && isMe && (
        <EditProfileModal
          user={profileUser}
          onClose={() => setEditOpen(false)}
          onToast={onToast}
        />
      )}

      {settingsOpen && isMe && (
        <div className="modal-backdrop" onClick={() => setSettingsOpen(false)}>
          <div className="modal-panel" style={{ maxWidth: 460 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
              <h3 className="font-serif" style={{ margin: 0 }}>Account & Settings Hub</h3>
              <button type="button" className="btn btn-ghost" onClick={() => setSettingsOpen(false)}><X size={18} /></button>
            </div>
            <div style={{ display: 'grid', gap: 10 }}>
              <button type="button" className="btn btn-outline" onClick={() => { setSettingsOpen(false); onNavigate('friends'); }}>
                Friends & Requests
              </button>
              <button type="button" className="btn btn-outline" onClick={() => { setSettingsOpen(false); onNavigate('ngl'); }}>
                Anonymous NGL Inbox & Link
              </button>
              <button type="button" className="btn btn-outline" onClick={() => { setSettingsOpen(false); onNavigate('verify'); }}>
                ₱49 Blue Verified Badge (GCash / StaPay)
              </button>
              <button type="button" className="btn btn-outline" onClick={() => { setSettingsOpen(false); onNavigate('help'); }}>
                <HelpCircle size={16} /> Need Help (AI Assistant Angel)
              </button>
              {isAdmin && (
                <button type="button" className="btn btn-gold" onClick={() => { setSettingsOpen(false); onNavigate('founder_panel'); }}>
                  <Shield size={16} /> Founder Control Panel
                </button>
              )}
              <button
                type="button"
                className="btn btn-danger"
                onClick={async () => {
                  await signOutUser();
                  setSettingsOpen(false);
                  onToast('Signed out cleanly.');
                }}
              >
                <LogOut size={16} /> Log Out
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

const EditProfileModal: React.FC<{
  user: UserProfile;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({ user, onClose, onToast }) => {
  const [displayName, setDisplayName] = useState(user.displayName);
  const [username, setUsername] = useState(user.username);
  const [nickname, setNickname] = useState(user.nickname || '');
  const [gender, setGender] = useState(user.gender || '');
  const [location, setLocation] = useState(user.location || '');
  const [bio, setBio] = useState(user.bio);
  const [favoriteCategory, setFavoriteCategory] = useState(user.favoriteCategory);
  const [coverTheme, setCoverTheme] = useState(user.coverTheme);
  const [publicAccount, setPublicAccount] = useState(user.publicAccount);
  const [activityStatus, setActivityStatus] = useState(user.activityStatus || '');

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    await updateOwnProfile(user.userId, {
      displayName: displayName.trim(),
      username: username.trim().toLowerCase().replace(/[^a-z0-9_]/g, ''),
      nickname: nickname.trim(),
      gender: gender.trim(),
      location: location.trim(),
      bio: bio.trim(),
      favoriteCategory,
      coverTheme,
      publicAccount,
    });
    if (activityStatus !== (user.activityStatus || '')) {
      await updateOwnProfile(user.userId, {});
    }
    onToast('Profile saved & synced!');
    onClose();
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 className="font-serif" style={{ margin: 0 }}>Edit Profile & Intro</h3>
          <button type="button" className="btn btn-ghost" onClick={onClose}><X size={18} /></button>
        </div>
        <form onSubmit={handleSave} style={{ display: 'grid', gap: 10 }}>
          <div className="grid-2">
            <input className="input" value={displayName} onChange={(e) => setDisplayName(e.target.value)} placeholder="Display Name" required />
            <input className="input" value={username} onChange={(e) => setUsername(e.target.value)} placeholder="Username" required />
            <input className="input" value={nickname} onChange={(e) => setNickname(e.target.value)} placeholder="Nickname" />
            <input className="input" value={gender} onChange={(e) => setGender(e.target.value)} placeholder="Gender" />
            <input className="input" value={location} onChange={(e) => setLocation(e.target.value)} placeholder="Location (e.g. Philippines)" />
            <select className="select" value={favoriteCategory} onChange={(e) => setFavoriteCategory(e.target.value)}>
              {DEFAULT_POETRY_CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>
          <textarea className="textarea" rows={3} value={bio} onChange={(e) => setBio(e.target.value)} placeholder="Short bio..." />
          <div className="grid-2">
            <select className="select" value={coverTheme} onChange={(e) => setCoverTheme(e.target.value)}>
              {COVER_THEMES.map((c) => <option key={c.key} value={c.key}>{c.label}</option>)}
            </select>
            <select className="select" value={activityStatus} onChange={(e) => setActivityStatus(e.target.value)}>
              {ACTIVITY_MOOD_PRESETS.map((m) => (
                <option key={m || 'none'} value={m}>{m || 'No writing mood'}</option>
              ))}
            </select>
          </div>
          <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: '0.88rem' }}>
            <input type="checkbox" checked={publicAccount} onChange={(e) => setPublicAccount(e.target.checked)} />
            Make profile public & discoverable in ANGELRYN
          </label>
          <button type="submit" className="btn btn-primary">Save Changes</button>
        </form>
      </div>
    </div>
  );
};
