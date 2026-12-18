import React, { useEffect, useState } from 'react';
import {
  Award,
  CheckCircle2,
  Download,
  ExternalLink,
  Globe,
  ShieldCheck,
  Sparkles,
  Users,
  X,
} from 'lucide-react';
import {
  POETRY_WEB_RESOURCES,
  WRITER_DIRECTORY_ENTRIES,
} from '../lib/curatedDirectories';
import { isEmbeddedIframe, isSafeExternalUrl } from '../lib/firebase';
import {
  BRAND_IDENTITY,
  FOUNDER_DISPLAY_CREDIT,
  FOUNDER_EDUCATION_BACKGROUND,
  FOUNDER_NAME,
  FOUNDER_PERSONAL_INTRODUCTION,
  FOUNDER_ROLE,
  FOUNDER_USERNAME,
  getAvatarGradient,
  isUserOnline,
  type UserProfile,
  type VerifiedBadgeTier,
} from '../types/models';

export const WriterAvatar: React.FC<{
  user?: Partial<UserProfile> | null;
  name?: string;
  avatarKey?: string;
  avatarData?: string;
  size?: number;
  showOnline?: boolean;
  onClick?: () => void;
}> = ({ user, name, avatarKey, avatarData, size = 40, showOnline = true, onClick }) => {
  const displayName = user?.displayName || name || 'Writer';
  const imgSrc = user?.avatarData || avatarData;
  const gradient = getAvatarGradient(user?.avatarKey || avatarKey);
  const online = showOnline && user ? isUserOnline(user as UserProfile) : false;

  return (
    <span
      className="avatar"
      onClick={onClick}
      role={onClick ? 'button' : undefined}
      tabIndex={onClick ? 0 : undefined}
      onKeyDown={onClick ? (e) => e.key === 'Enter' && onClick() : undefined}
      style={{
        width: size,
        height: size,
        background: gradient,
        fontSize: Math.max(13, Math.round(size * 0.4)),
        cursor: onClick ? 'pointer' : 'default',
      }}
      aria-label={`${displayName} avatar`}
    >
      {imgSrc ? (
        <img src={imgSrc} alt={displayName} />
      ) : (
        <span>{displayName.trim().slice(0, 1).toUpperCase() || 'A'}</span>
      )}
      {online && <span className="online-dot" title="Online now" />}
    </span>
  );
};

export const VerifiedBadge: React.FC<{
  tier?: VerifiedBadgeTier | string;
  onGoldClick?: () => void;
}> = ({ tier, onGoldClick }) => {
  if (tier === 'GOLD') {
    return (
      <button
        type="button"
        className="badge-tag badge-gold"
        onClick={onGoldClick}
        style={{ cursor: onGoldClick ? 'pointer' : 'default' }}
        title="Official ANGELRYN Founder Gold Seal"
      >
        <Award size={13} />
        Founder Gold
      </button>
    );
  }
  if (tier === 'BLUE') {
    return (
      <span className="badge-tag badge-blue" title="Verified ANGELRYN Account">
        <CheckCircle2 size={13} />
        Verified
      </span>
    );
  }
  return null;
};

export const FounderProfileModal: React.FC<{ onClose: () => void }> = ({ onClose }) => {
  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <span className="badge-tag badge-gold">
            <Award size={14} /> Official Founder Profile Card
          </span>
          <button type="button" className="btn btn-ghost" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 18 }}>
          <img
            src="/images/img_angelryn_icon_fg.jpg"
            alt="ANGELRYN Official Seal"
            style={{ width: 72, height: 72, borderRadius: 18, objectFit: 'cover', border: '2px solid var(--gold)' }}
          />
          <div>
            <h2 className="font-serif" style={{ margin: 0, fontSize: '1.35rem' }}>
              {FOUNDER_NAME}
            </h2>
            <p style={{ margin: '2px 0', color: 'var(--gold)', fontWeight: 600 }}>
              @{FOUNDER_USERNAME} • {FOUNDER_ROLE}
            </p>
            <span className="badge-tag badge-external" style={{ marginTop: 4 }}>
              🇵🇭 {BRAND_IDENTITY} • Official Identity Verified
            </span>
          </div>
        </div>

        <div className="card-compact" style={{ marginBottom: 14 }}>
          <h4 style={{ margin: '0 0 8px', color: 'var(--lavender)' }}>Developer & Story</h4>
          <p style={{ margin: 0, whiteSpace: 'pre-line', lineHeight: 1.6, fontSize: '0.9rem', color: 'var(--text-secondary)' }}>
            {FOUNDER_PERSONAL_INTRODUCTION}
          </p>
        </div>

        <div className="card-compact" style={{ marginBottom: 14 }}>
          <h4 style={{ margin: '0 0 8px', color: 'var(--gold)' }}>Educational Background</h4>
          <ul style={{ margin: 0, paddingLeft: 18, color: 'var(--text-secondary)', fontSize: '0.88rem', lineHeight: 1.6 }}>
            {FOUNDER_EDUCATION_BACKGROUND.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
        </div>

        <p style={{ margin: 0, fontSize: '0.78rem', color: 'var(--text-muted)' }}>
          Identity: {FOUNDER_DISPLAY_CREDIT}. Private administrator credentials remain strictly protected.
        </p>
      </div>
    </div>
  );
};

export const PoetryAroundWebSection: React.FC<{ compact?: boolean }> = ({ compact = false }) => {
  const items = compact ? POETRY_WEB_RESOURCES.slice(0, 4) : POETRY_WEB_RESOURCES;
  return (
    <section className="card" style={{ marginTop: 20 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap', marginBottom: 14 }}>
        <div>
          <span className="badge-tag badge-external" style={{ marginBottom: 6 }}>
            <Globe size={13} /> Curated Literary Links • Zero Scraping
          </span>
          <h3 className="font-serif" style={{ margin: 0, fontSize: '1.25rem', letterSpacing: '0.03em' }}>
            POETRY AROUND THE WEB
          </h3>
          <p style={{ margin: '4px 0 0', fontSize: '0.86rem', color: 'var(--text-secondary)' }}>
            Read original poems directly on respected literary websites — supporting original authors and public archives.
          </p>
        </div>
      </div>

      <div className={compact ? 'grid-2' : 'grid-3'}>
        {items.map((item) => {
          const safe = isSafeExternalUrl(item.sourceUrl);
          return (
            <div key={item.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
                <span className="badge-tag badge-blue">{item.websiteName}</span>
                <span style={{ fontSize: '0.74rem', color: 'var(--gold)', fontWeight: 600 }}>
                  {item.language}
                </span>
              </div>
              <h4 className="font-serif" style={{ margin: 0, fontSize: '1.03rem' }}>
                {item.title}
              </h4>
              <p style={{ margin: 0, fontSize: '0.78rem', color: 'var(--lavender)' }}>
                Curator / Poet: {item.poetOrCurator} • {item.category}
              </p>
              <p style={{ margin: 0, fontSize: '0.83rem', color: 'var(--text-secondary)', lineHeight: 1.5, flex: 1 }}>
                {item.shortDescription}
              </p>
              <div style={{ fontSize: '0.72rem', color: 'var(--text-muted)', wordBreak: 'break-all' }}>
                {item.sourceUrl}
              </div>
              {safe && (
                <a
                  href={item.sourceUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn btn-outline"
                  style={{ width: '100%', textDecoration: 'none', marginTop: 4 }}
                >
                  <ExternalLink size={15} /> Read Original
                </a>
              )}
            </div>
          );
        })}
      </div>
    </section>
  );
};

export const WritersDirectorySection: React.FC = () => {
  const [filter, setFilter] = useState<string>('All');
  const categories = ['All', 'Tagalog', 'English', 'Ilocano', 'Classic Authors'];
  const filtered = WRITER_DIRECTORY_ENTRIES.filter((entry) => {
    if (filter === 'All') return true;
    return (
      entry.language.toLowerCase().includes(filter.toLowerCase()) ||
      entry.literaryCategory.toLowerCase().includes(filter.toLowerCase())
    );
  });

  return (
    <section className="card" style={{ marginTop: 20 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 12, marginBottom: 14 }}>
        <div>
          <span className="badge-tag badge-external" style={{ marginBottom: 6 }}>
            <Users size={13} /> External Directory • Author Profiles & Archives
          </span>
          <h3 className="font-serif" style={{ margin: 0, fontSize: '1.25rem' }}>
            Writers Discovery Directory
          </h3>
          <p style={{ margin: '4px 0 0', fontSize: '0.86rem', color: 'var(--text-secondary)' }}>
            Explore Filipino writers, Tagalog & Ilocano poets, English modernists, and classic literary masters through verified external sources.
          </p>
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {categories.map((cat) => (
            <button
              key={cat}
              type="button"
              className={`pill ${filter === cat ? 'active' : ''}`}
              onClick={() => setFilter(cat)}
            >
              {cat}
            </button>
          ))}
        </div>
      </div>

      <div className="grid-3">
        {filtered.map((writer) => (
          <div key={writer.id} className="card-compact" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
              <span className="badge-tag badge-external">External Directory</span>
              <span style={{ fontSize: '0.73rem', color: 'var(--gold)' }}>{writer.language}</span>
            </div>
            <h4 className="font-serif" style={{ margin: 0, fontSize: '1.05rem' }}>{writer.name}</h4>
            <p style={{ margin: 0, fontSize: '0.78rem', color: 'var(--lavender)' }}>
              {writer.eraOrLabel} • {writer.literaryCategory}
            </p>
            <p style={{ margin: 0, fontSize: '0.83rem', color: 'var(--text-secondary)', lineHeight: 1.5, flex: 1 }}>
              {writer.shortBio}
            </p>
            <div style={{ display: 'flex', gap: 8, marginTop: 4 }}>
              {isSafeExternalUrl(writer.profileUrl) && (
                <a
                  href={writer.profileUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn btn-outline"
                  style={{ flex: 1, fontSize: '0.78rem', textDecoration: 'none' }}
                >
                  <ExternalLink size={14} /> {writer.sourceName}
                </a>
              )}
              {isSafeExternalUrl(writer.readingUrl) && (
                <a
                  href={writer.readingUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn btn-primary"
                  style={{ flex: 1, fontSize: '0.78rem', textDecoration: 'none' }}
                >
                  {writer.readingTitle}
                </a>
              )}
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
}

export const GetAppModal: React.FC<{ onClose: () => void }> = ({ onClose }) => {
  const [deferredPrompt, setDeferredPrompt] = useState<BeforeInstallPromptEvent | null>(null);

  useEffect(() => {
    const handler = (e: Event) => {
      e.preventDefault();
      setDeferredPrompt(e as BeforeInstallPromptEvent);
    };
    window.addEventListener('beforeinstallprompt', handler);
    return () => window.removeEventListener('beforeinstallprompt', handler);
  }, []);

  const handleInstall = async () => {
    if (deferredPrompt) {
      await deferredPrompt.prompt();
      await deferredPrompt.userChoice;
      setDeferredPrompt(null);
      onClose();
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" style={{ maxWidth: 520 }} onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <img src="/images/img_angelryn_icon_fg.jpg" alt="ANGELRYN" style={{ width: 38, height: 38, borderRadius: 10 }} />
            <div>
              <h3 className="font-serif" style={{ margin: 0 }}>Download ANGELRYN App</h3>
              <p style={{ margin: 0, fontSize: '0.78rem', color: 'var(--gold)' }}>Enjoy on web first, or install anytime</p>
            </div>
          </div>
          <button type="button" className="btn btn-ghost" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>

        <p style={{ margin: '0 0 14px', fontSize: '0.9rem', color: 'var(--text-secondary)', lineHeight: 1.55 }}>
          You can freely read, write, and explore ANGELRYN right here in your browser. Whenever you are ready for an app-like experience on your laptop, computer, or phone:
        </p>

        {deferredPrompt && (
          <button type="button" className="btn btn-gold" style={{ width: '100%', marginBottom: 14 }} onClick={handleInstall}>
            <Download size={16} /> One-Click Install ANGELRYN App Now
          </button>
        )}

        <div style={{ display: 'grid', gap: 10, fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
          <div className="card-compact">
            <strong style={{ color: 'var(--gold)' }}>Laptop & Desktop (Chrome / Edge)</strong>
            <p style={{ margin: '4px 0 0' }}>
              Click the <strong>Install icon</strong> on the right side of the address bar, or open menu → <em>Save and share → Install ANGELRYN</em>.
            </p>
          </div>
          <div className="card-compact">
            <strong style={{ color: 'var(--lavender)' }}>Android Mobile</strong>
            <p style={{ margin: '4px 0 0' }}>
              Tap Chrome menu (⋮) → <strong>Add to Home screen / Install app</strong> for full-screen standalone launch synced with your Android profile.
            </p>
          </div>
          <div className="card-compact">
            <strong style={{ color: 'var(--rose)' }}>iPhone & iPad (Safari)</strong>
            <p style={{ margin: '4px 0 0' }}>
              Tap <strong>Share</strong> → <strong>Add to Home Screen</strong>.
            </p>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: '0.8rem', color: 'var(--text-muted)', marginTop: 4 }}>
            <ShieldCheck size={16} color="var(--emerald)" />
            Same account & live Firestore database across Android and Web.
          </div>
        </div>
      </div>
    </div>
  );
};

export const AuthWelcomeModal: React.FC<{
  isFirebaseConfigured: boolean;
  onContinueWithGoogle: () => Promise<boolean>;
  onClose: () => void;
}> = ({ isFirebaseConfigured, onContinueWithGoogle, onClose }) => {
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const embedded = isEmbeddedIframe();

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" style={{ maxWidth: 460 }} onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <span className="badge-tag badge-gold">
            <Sparkles size={13} /> Welcome to ANGELRYN
          </span>
          <button type="button" className="btn btn-ghost" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>

        <div style={{ textAlign: 'center', marginBottom: 18 }}>
          <img
            src="/images/img_angelryn_icon_fg.jpg"
            alt="ANGELRYN"
            style={{ width: 64, height: 64, borderRadius: 16, marginBottom: 10, border: '1px solid var(--border-strong)' }}
          />
          <h2 className="font-serif" style={{ margin: '0 0 6px' }}>Where Words Find Their Way.</h2>
          <p style={{ margin: 0, fontSize: '0.88rem', color: 'var(--text-secondary)', lineHeight: 1.55 }}>
            Sign in seamlessly with Google to publish poems, sync your Messenger & Bookshelf with Android, and save your literary highlights.
          </p>
        </div>

        <div className="card-compact" style={{ display: 'grid', gap: 6, fontSize: '0.84rem', color: 'var(--text-secondary)', marginBottom: 16 }}>
          <div>✓ Instant sync with the ANGELRYN Android app</div>
          <div>✓ Publish poems, Quote Cards, and PDF/EPUB books</div>
          <div>✓ Real-time Messenger circles, NGL whispers & AI Angel</div>
        </div>

        {err && (
          <div
            role="alert"
            style={{
              fontSize: '0.82rem',
              color: '#fecdd3',
              background: 'rgba(244, 63, 94, 0.14)',
              border: '1px solid rgba(244, 63, 94, 0.4)',
              borderRadius: 10,
              padding: '9px 12px',
              marginBottom: 12,
              lineHeight: 1.45,
            }}
          >
            {err}
          </div>
        )}

        <div style={{ display: 'grid', gap: 10 }}>
          <button
            type="button"
            className="btn btn-gold"
            style={{ width: '100%' }}
            disabled={busy || !isFirebaseConfigured}
            onClick={async () => {
              setBusy(true);
              setErr(null);
              try {
                const completedImmediately = await onContinueWithGoogle();
                if (completedImmediately) onClose();
              } catch (e: unknown) {
                setErr((e as Error).message || 'Could not complete sign in.');
              } finally {
                setBusy(false);
              }
            }}
          >
            {busy ? 'Connecting with Google...' : isFirebaseConfigured ? 'Continue with Google' : 'Connecting Live Sync...'}
          </button>

          {embedded && isFirebaseConfigured && (
            <button
              type="button"
              className="btn btn-outline"
              style={{ width: '100%' }}
              onClick={() => window.open(window.location.href, '_blank', 'noopener,noreferrer')}
            >
              <ExternalLink size={15} /> Open in New Tab to Sign In
            </button>
          )}
        </div>

        {!isFirebaseConfigured && (
          <p style={{ margin: '10px 0 0', fontSize: '0.78rem', color: 'var(--text-muted)', textAlign: 'center' }}>
            You can freely browse featured poetry, Quote Studio, Writers Directory, and free classics while web sign-in keys are being finalized.
          </p>
        )}
      </div>
    </div>
  );
};

export const SiteFooter: React.FC<{
  onOpenGetApp: () => void;
  onOpenFounder: () => void;
}> = ({ onOpenGetApp, onOpenFounder }) => (
  <footer className="site-footer">
    <div>
      <strong style={{ color: 'var(--text-primary)' }}>ANGELRYN</strong> • Gawang Pinoy Literary Sanctuary
    </div>
    <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap', alignItems: 'center' }}>
      <button type="button" className="btn btn-ghost" style={{ padding: '4px 8px', fontSize: '0.8rem' }} onClick={onOpenFounder}>
        About Founder
      </button>
      <button type="button" className="btn btn-outline" style={{ minHeight: 34, padding: '5px 12px', fontSize: '0.8rem' }} onClick={onOpenGetApp}>
        <Download size={14} /> Download / Install App
      </button>
    </div>
  </footer>
);

