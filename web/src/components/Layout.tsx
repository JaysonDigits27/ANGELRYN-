import React, { useState } from 'react';
import {
  Award,
  Bell,
  BookOpen,
  ChevronDown,
  ChevronUp,
  Compass,
  Download,
  Feather,
  Flame,
  HelpCircle,
  Home,
  LogIn,
  Menu,
  Palette,
  PenSquare,
  Search,
  Shield,
  Sparkles,
  Trophy,
  User,
  Users,
  Video,
  X,
} from 'lucide-react';
import { APP_TAGLINE, type UserProfile } from '../types/models';
import { CircularMessengerIcon } from './CircularMessengerIcon';
import { SiteFooter, WriterAvatar } from './SharedUi';

export type NavRoute =
  | 'home'
  | 'discover'
  | 'poetry'
  | 'books'
  | 'videos'
  | 'challenges'
  | 'messenger'
  | 'notifications'
  | 'profile'
  | 'live'
  | 'quote_studio'
  | 'angel_ai'
  | 'friends'
  | 'ngl'
  | 'verify'
  | 'help'
  | 'founder_panel';

interface LayoutProps {
  route: NavRoute;
  onNavigate: (r: NavRoute) => void;
  currentUser: UserProfile | null;
  isAdmin: boolean;
  unreadMessagesCount: number;
  unreadNotificationsCount: number;
  founderHelpUnreadCount: number;
  searchQuery: string;
  onSearchChange: (q: string) => void;
  onOpenSignInModal: () => void;
  onOpenGetAppModal: () => void;
  onOpenFounderCard: () => void;
  onOpenCompose: () => void;
  onOpenProfileSelf: () => void;
  children: React.ReactNode;
}

export const Layout: React.FC<LayoutProps> = ({
  route,
  onNavigate,
  currentUser,
  isAdmin,
  unreadMessagesCount,
  unreadNotificationsCount,
  founderHelpUnreadCount,
  searchQuery,
  onSearchChange,
  onOpenSignInModal,
  onOpenGetAppModal,
  onOpenFounderCard,
  onOpenCompose,
  onOpenProfileSelf,
  children,
}) => {
  const [hubOpen, setHubOpen] = useState(false);
  const [toolsExpanded, setToolsExpanded] = useState(false);

  const primaryNav: { id: NavRoute; label: string; icon: React.ReactNode; badge?: number }[] = [
    { id: 'home', label: 'Home', icon: <Home size={19} /> },
    { id: 'discover', label: 'Discover', icon: <Compass size={19} /> },
    { id: 'poetry', label: 'Poetry', icon: <Feather size={19} /> },
    { id: 'books', label: 'Books', icon: <BookOpen size={19} /> },
    { id: 'videos', label: 'Videos', icon: <Video size={19} /> },
    { id: 'challenges', label: 'Challenges', icon: <Trophy size={19} /> },
    {
      id: 'messenger',
      label: 'Messenger',
      icon: <CircularMessengerIcon size={20} />,
      badge: unreadMessagesCount,
    },
    {
      id: 'notifications',
      label: 'Notifications',
      icon: <Bell size={19} />,
      badge: unreadNotificationsCount,
    },
    { id: 'profile', label: 'Profile', icon: <User size={19} /> },
  ];

  const secondaryNav: { id: NavRoute; label: string; icon: React.ReactNode; badge?: number }[] = [
    { id: 'quote_studio', label: 'Quote Studio', icon: <Palette size={18} /> },
    { id: 'angel_ai', label: 'AI Angel & Quiz', icon: <Sparkles size={18} /> },
    { id: 'live', label: 'Live PK Stage', icon: <Flame size={18} /> },
    { id: 'friends', label: 'Friends Circle', icon: <Users size={18} /> },
    { id: 'ngl', label: 'NGL Whispers', icon: <Sparkles size={18} color="var(--rose)" /> },
    { id: 'verify', label: '₱49 Verify Badge', icon: <Award size={18} color="var(--blue-verify)" /> },
    { id: 'help', label: 'Need Help (Angel)', icon: <HelpCircle size={18} /> },
    ...(isAdmin
      ? [
          {
            id: 'founder_panel' as NavRoute,
            label: 'Founder Control Panel',
            icon: <Shield size={18} color="var(--gold)" />,
            badge: founderHelpUnreadCount,
          },
        ]
      : []),
  ];

  const mobileNavIds: NavRoute[] = ['home', 'discover', 'books', 'messenger', 'notifications', 'profile'];

  return (
    <div className="app-shell">
      {/* Clean Desktop Left Sidebar */}
      <aside className="sidebar" aria-label="Primary Sidebar Navigation">
        <div
          className="brand-lockup"
          style={{ cursor: 'pointer' }}
          onClick={() => onNavigate('home')}
        >
          <img src="/images/img_angelryn_icon_fg.jpg" alt="ANGELRYN logo" className="brand-logo" />
          <div>
            <h1 className="brand-title">ANGELRYN</h1>
            <p className="brand-sub">{APP_TAGLINE}</p>
          </div>
        </div>

        {primaryNav.map((item) => (
          <button
            key={item.id}
            type="button"
            className={`nav-item ${route === item.id ? 'active' : ''}`}
            onClick={() => {
              if (item.id === 'profile') onOpenProfileSelf();
              else onNavigate(item.id);
            }}
          >
            {item.icon}
            <span>{item.label}</span>
            {Boolean(item.badge && item.badge > 0) && (
              <span className="nav-badge">{item.badge}</span>
            )}
          </button>
        ))}

        {/* Collapsible More Tools drawer so sidebar never feels cluttered */}
        <button
          type="button"
          className="nav-item"
          onClick={() => setToolsExpanded(!toolsExpanded)}
          style={{ marginTop: 6, color: 'var(--gold)', justifyContent: 'space-between' }}
        >
          <span style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <Sparkles size={17} /> Studio & Tools
          </span>
          {toolsExpanded ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
        </button>

        {(toolsExpanded || secondaryNav.some((s) => s.id === route)) &&
          secondaryNav.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`nav-item ${route === item.id ? 'active' : ''}`}
              onClick={() => onNavigate(item.id)}
              style={{ paddingLeft: 20, fontSize: '0.88rem' }}
            >
              {item.icon}
              <span>{item.label}</span>
              {Boolean(item.badge && item.badge > 0) && (
                <span className="nav-badge">{item.badge}</span>
              )}
            </button>
          ))}

        <div style={{ marginTop: 'auto', paddingTop: 12, borderTop: '1px solid var(--border-subtle)', display: 'grid', gap: 8 }}>
          <button type="button" className="btn btn-outline" style={{ width: '100%', fontSize: '0.82rem' }} onClick={onOpenGetAppModal}>
            <Download size={15} /> Get Desktop / Mobile App
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <div className="main-area">
        <header className="topbar">
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flex: 1, minWidth: 0 }}>
            <button
              type="button"
              className="btn btn-ghost mobile-only-btn"
              onClick={() => setHubOpen(true)}
              aria-label="Open Navigation Menu"
            >
              <Menu size={20} />
            </button>
            <div className="search-box">
              <Search size={16} color="var(--text-muted)" style={{ flexShrink: 0 }} />
              <input
                value={searchQuery}
                onChange={(e) => {
                  onSearchChange(e.target.value);
                  if (route !== 'discover' && e.target.value.trim().length > 0) {
                    onNavigate('discover');
                  }
                }}
                placeholder="Search poems, writers, books..."
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => onSearchChange('')}
                  style={{ background: 'none', border: 'none', color: 'var(--text-muted)', cursor: 'pointer', padding: 0 }}
                  aria-label="Clear search"
                >
                  <X size={15} />
                </button>
              )}
            </div>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexShrink: 0 }}>
            {currentUser ? (
              <>
                <button type="button" className="btn btn-primary" onClick={onOpenCompose}>
                  <PenSquare size={16} />
                  <span className="hide-mobile">Write</span>
                </button>
                <button
                  type="button"
                  className={`btn btn-ghost ${route === 'messenger' ? 'active' : ''}`}
                  onClick={() => onNavigate('messenger')}
                  aria-label="Messenger"
                  style={{ position: 'relative' }}
                >
                  <CircularMessengerIcon size={22} />
                  {unreadMessagesCount > 0 && (
                    <span className="nav-badge" style={{ position: 'absolute', top: 0, right: 0 }}>
                      {unreadMessagesCount}
                    </span>
                  )}
                </button>
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={() => onNavigate('notifications')}
                  aria-label="Notifications"
                  style={{ position: 'relative' }}
                >
                  <Bell size={20} />
                  {unreadNotificationsCount > 0 && (
                    <span className="nav-badge" style={{ position: 'absolute', top: 0, right: 0 }}>
                      {unreadNotificationsCount}
                    </span>
                  )}
                </button>
                <WriterAvatar
                  user={currentUser}
                  size={36}
                  onClick={onOpenProfileSelf}
                />
              </>
            ) : (
              <>
                <button
                  type="button"
                  className="btn btn-ghost hide-mobile"
                  onClick={onOpenGetAppModal}
                >
                  <Download size={16} /> App
                </button>
                <button
                  type="button"
                  className="btn btn-gold"
                  onClick={onOpenSignInModal}
                >
                  <LogIn size={16} />
                  <span>Sign in</span>
                </button>
              </>
            )}
          </div>
        </header>

        <main className="content-wrap">
          {children}
          <SiteFooter onOpenGetApp={onOpenGetAppModal} onOpenFounder={onOpenFounderCard} />
        </main>
      </div>

      {/* Mobile Bottom Nav */}
      <nav className="mobile-nav" aria-label="Mobile Bottom Navigation">
        {mobileNavIds.map((id) => {
          const item = primaryNav.find((n) => n.id === id)!;
          const active = route === id;
          return (
            <button
              key={id}
              type="button"
              className={`mobile-nav-btn ${active ? 'active' : ''}`}
              onClick={() => {
                if (id === 'profile') onOpenProfileSelf();
                else onNavigate(id);
              }}
            >
              {item.icon}
              <span>{item.label}</span>
              {Boolean(item.badge && item.badge > 0) && (
                <span className="nav-badge" style={{ position: 'absolute', top: 2, right: 4, fontSize: '0.62rem', padding: '1px 5px' }}>
                  {item.badge}
                </span>
              )}
            </button>
          );
        })}
      </nav>

      {/* Mobile & Quick Menu Drawer */}
      {hubOpen && (
        <div className="modal-backdrop" onClick={() => setHubOpen(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <img src="/images/img_angelryn_icon_fg.jpg" alt="ANGELRYN" className="brand-logo" />
                <div>
                  <h3 className="font-serif" style={{ margin: 0 }}>ANGELRYN Menu</h3>
                  <p style={{ margin: 0, fontSize: '0.78rem', color: 'var(--gold)' }}>{APP_TAGLINE}</p>
                </div>
              </div>
              <button type="button" className="btn btn-ghost" onClick={() => setHubOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <div className="grid-2">
              {[...primaryNav, ...secondaryNav].map((item) => (
                <button
                  key={item.id}
                  type="button"
                  className={`nav-item ${route === item.id ? 'active' : ''}`}
                  style={{ border: '1px solid var(--border-subtle)' }}
                  onClick={() => {
                    if (item.id === 'profile') onOpenProfileSelf();
                    else onNavigate(item.id);
                    setHubOpen(false);
                  }}
                >
                  {item.icon}
                  <span>{item.label}</span>
                  {Boolean(item.badge && item.badge > 0) && (
                    <span className="nav-badge">{item.badge}</span>
                  )}
                </button>
              ))}
            </div>
            <button
              type="button"
              className="btn btn-outline"
              style={{ width: '100%', marginTop: 14 }}
              onClick={() => {
                setHubOpen(false);
                onOpenGetAppModal();
              }}
            >
              <Download size={16} /> Download / Install App
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
