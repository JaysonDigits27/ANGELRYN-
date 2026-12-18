import { initializeApp, type FirebaseApp } from 'firebase/app';
import {
  browserLocalPersistence,
  getAuth,
  getRedirectResult,
  GoogleAuthProvider,
  setPersistence,
  signInWithPopup,
  signInWithRedirect,
  signOut,
  type Auth,
  type User,
} from 'firebase/auth';
import { getFirestore, type Firestore } from 'firebase/firestore';
import { getAI, getGenerativeModel, GoogleAIBackend } from 'firebase/ai';
import type { AiQuizGame } from '../types/models';

export const FIREBASE_DATABASE_ID =
  import.meta.env.VITE_FIREBASE_DATABASE_ID?.trim() ||
  'ai-studio-android-angelryn-28220e20-b8ca-4154-ace4-94c5a5e99d1a';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY?.trim() || '',
  authDomain:
    import.meta.env.VITE_FIREBASE_AUTH_DOMAIN?.trim() || 'gen-lang-client-0784956532.firebaseapp.com',
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID?.trim() || 'gen-lang-client-0784956532',
  storageBucket:
    import.meta.env.VITE_FIREBASE_STORAGE_BUCKET?.trim() ||
    'gen-lang-client-0784956532.firebasestorage.app',
  messagingSenderId:
    import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID?.trim() || '374860960437',
  appId: import.meta.env.VITE_FIREBASE_APP_ID?.trim() || '',
};

export const isFirebaseConfigured = Boolean(firebaseConfig.apiKey && firebaseConfig.appId);

let app: FirebaseApp | null = null;
let auth: Auth | null = null;
let db: Firestore | null = null;

if (isFirebaseConfigured) {
  app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  setPersistence(auth, browserLocalPersistence).catch(() => undefined);
  db = getFirestore(app, FIREBASE_DATABASE_ID);
}

const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: 'select_account' });

export { app, auth, db, googleProvider };

export function isEmbeddedIframe(): boolean {
  try {
    return window.self !== window.top;
  } catch {
    return true;
  }
}

export function formatFirebaseAuthError(err: unknown): string {
  const code = (err as { code?: string })?.code ?? '';
  const host = typeof window !== 'undefined' ? window.location.hostname : 'this domain';
  switch (code) {
    case 'auth/unauthorized-domain':
      return `Domain "${host}" is not yet authorized in Firebase Authentication. Add "${host}" under Firebase Console → Authentication → Settings → Authorized domains.`;
    case 'auth/popup-blocked':
      return isEmbeddedIframe()
        ? 'The sign-in popup was blocked inside the preview frame. Click "Open in New Tab to Sign In" below or allow popups.'
        : 'The Google sign-in popup was blocked by your browser. Please allow popups or try again.';
    case 'auth/popup-closed-by-user':
    case 'auth/cancelled-popup-request':
      return 'Sign-in window was closed before completing Google login. Please try again.';
    case 'auth/network-request-failed':
      return 'Network error while reaching Google Sign-In. Please check your connection and try again.';
    case 'auth/api-key-not-valid':
    case 'auth/invalid-api-key':
      return 'Firebase web configuration is invalid. Please verify your Firebase Web API key and App ID.';
    case 'auth/operation-not-supported-in-this-environment':
      return 'Google Sign-In requires a full browser tab with cookies/storage enabled. Please open ANGELRYN in a new tab.';
    case 'auth/user-disabled':
      return 'This Google account has been disabled for ANGELRYN.';
    default:
      return (err as Error)?.message || 'Could not complete Google sign-in.';
  }
}

export async function handlePendingAuthRedirect(): Promise<User | null> {
  if (!auth) return null;
  try {
    const res = await getRedirectResult(auth);
    return res?.user ?? null;
  } catch (err: unknown) {
    throw new Error(formatFirebaseAuthError(err));
  }
}

export async function signInWithGoogle(): Promise<User | null> {
  if (!auth) {
    throw new Error(
      'Firebase web keys are not connected yet. Provision Firebase Web setup to enable live Google Sign-In & Firestore sync.'
    );
  }
  try {
    await setPersistence(auth, browserLocalPersistence).catch(() => undefined);
    const result = await signInWithPopup(auth, googleProvider);
    return result.user;
  } catch (err: unknown) {
    const code = (err as { code?: string })?.code ?? '';
    if (
      code === 'auth/popup-blocked' ||
      code === 'auth/operation-not-supported-in-this-environment'
    ) {
      if (isEmbeddedIframe()) {
        throw new Error(formatFirebaseAuthError(err));
      }
      await signInWithRedirect(auth, googleProvider);
      return null;
    }
    throw new Error(formatFirebaseAuthError(err));
  }
}

export async function signOutUser(): Promise<void> {
  if (auth) await signOut(auth);
}

export function isSafeExternalUrl(raw?: string | null): boolean {
  if (!raw) return false;
  try {
    const u = new URL(raw.trim());
    return u.protocol === 'https:' || u.protocol === 'http:';
  } catch {
    return false;
  }
}

export async function fileToCompressedImageDataUrl(
  file: File,
  maxDimension = 960,
  maxBase64Length = 340_000
): Promise<string> {
  const imgUrl = URL.createObjectURL(file);
  try {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const i = new Image();
      i.onload = () => resolve(i);
      i.onerror = () => reject(new Error('Invalid image file'));
      i.src = imgUrl;
    });

    const scale = Math.min(1, maxDimension / Math.max(img.width, img.height));
    const w = Math.max(1, Math.round(img.width * scale));
    const h = Math.max(1, Math.round(img.height * scale));
    const canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext('2d');
    if (!ctx) throw new Error('Canvas not supported');
    ctx.drawImage(img, 0, 0, w, h);

    for (const quality of [0.85, 0.72, 0.58, 0.44, 0.3]) {
      const out = canvas.toDataURL('image/jpeg', quality);
      if (out.length <= maxBase64Length) return out;
    }
    throw new Error('Image is still too large after compression. Please choose a smaller photo.');
  } finally {
    URL.revokeObjectURL(imgUrl);
  }
}

export async function readPostVideoAttachment(
  file: File
): Promise<{ mediaData: string; durationSec: number }> {
  if (!file.type.startsWith('video/')) {
    throw new Error('Please choose a valid video file (.mp4 or .webm).');
  }
  if (file.size > 460_000) {
    throw new Error(
      'Short clip uploads are capped at 460 KB for instant sync, or paste a direct MP4 video link below.'
    );
  }

  const videoUrl = URL.createObjectURL(file);
  let durationSec = 0;
  try {
    durationSec = await new Promise<number>((resolve) => {
      const vid = document.createElement('video');
      vid.preload = 'metadata';
      vid.onloadedmetadata = () => {
        const d = Number.isFinite(vid.duration) ? Math.round(vid.duration) : 0;
        resolve(Math.max(0, Math.min(3600, d)));
      };
      vid.onerror = () => resolve(0);
      vid.src = videoUrl;
    });
  } finally {
    URL.revokeObjectURL(videoUrl);
  }

  const mediaData = await new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result ?? ''));
    reader.onerror = () => reject(new Error('Could not read video file.'));
    reader.readAsDataURL(file);
  });
  if (mediaData.length > 640_000) {
    throw new Error('Encoded video clip exceeds 640 KB limit; use a shorter clip or paste a video URL.');
  }
  return { mediaData, durationSec };
}

export async function fileToGenericDataUrl(
  file: File,
  maxRawBytes = 190_000,
  maxDataUrlLen = 270_000
): Promise<string> {
  if (file.size > maxRawBytes) {
    throw new Error(`File exceeds ${Math.round(maxRawBytes / 1000)} KB limit for synced messages.`);
  }
  const dataUrl = await new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result ?? ''));
    reader.onerror = () => reject(new Error('Could not read file.'));
    reader.readAsDataURL(file);
  });
  if (dataUrl.length > maxDataUrlLen) {
    throw new Error('Encoded file is too large for chat sync.');
  }
  return dataUrl;
}

export async function readBookFileAttachment(file: File): Promise<{
  fileType: 'PDF' | 'EPUB';
  fileName: string;
  fileData: string;
  previewText: string;
}> {
  const lower = file.name.toLowerCase();
  const isPdf = lower.endsWith('.pdf') || file.type === 'application/pdf';
  const isEpub = lower.endsWith('.epub') || file.type === 'application/epub+zip';
  if (!isPdf && !isEpub) {
    throw new Error('Please upload a .pdf or .epub digital book file.');
  }
  if (file.size > 385_000) {
    throw new Error('Book file must be 385 KB or smaller to sync seamlessly across Android & Web.');
  }
  const base64 = await new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = String(reader.result ?? '');
      const comma = result.indexOf(',');
      resolve(comma >= 0 ? result.slice(comma + 1) : result);
    };
    reader.onerror = () => reject(new Error('Failed to read book file.'));
    reader.readAsDataURL(file);
  });
  if (base64.length > 540_000) {
    throw new Error('Encoded file exceeds the 540 KB synced book limit.');
  }
  const fileType = isPdf ? 'PDF' : 'EPUB';
  return {
    fileType,
    fileName: file.name.slice(0, 150),
    fileData: base64,
    previewText: `${fileType} Document • ${file.name} (${Math.max(1, Math.round(file.size / 1024))} KB)`,
  };
}

export function base64ToBlobUrl(base64: string, mimeType: string): string {
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  const blob = new Blob([bytes], { type: mimeType });
  return URL.createObjectURL(blob);
}

export async function askAngelAi(prompt: string, contextText = ''): Promise<string> {
  if (!app) {
    throw new Error('Firebase AI Logic is not initialized in offline preview mode.');
  }
  const ai = getAI(app, { backend: new GoogleAIBackend() });
  const model = getGenerativeModel(ai, {
    model: 'gemini-2.5-flash',
    systemInstruction:
      'You are Angel, the warm, literary AI Assistant inside ANGELRYN ("Where Words Find Their Way.", a Gawang Pinoy poetry and book community founded by Jayson Angeles AKA JayBenta Digits). Help poets with Tagalog/English/Ilocano verses, feedback, titles, literary advice, and community support respectfully and concisely.',
  });
  const combined = contextText.trim()
    ? `${prompt.trim()}\n\nAuthor Draft:\n${contextText.trim()}`
    : prompt.trim();
  const res = await model.generateContent(combined);
  return res.response.text().trim() || 'Angel could not generate a response right now.';
}

export async function generateAiQuiz(topic: string, difficulty: string): Promise<AiQuizGame> {
  if (!app) {
    throw new Error('Connect Firebase to launch live AI quizzes.');
  }
  const ai = getAI(app, { backend: new GoogleAIBackend() });
  const model = getGenerativeModel(ai, { model: 'gemini-2.5-flash' });
  const prompt = `Create a 5-question multiple-choice literary quiz about "${topic}" at "${difficulty}" difficulty. Return STRICT JSON ONLY (no markdown fences) with this exact shape: {"title":"...","topic":"...","difficulty":"...","questions":[{"question":"...","options":["A","B","C","D"],"correctIndex":0,"explanation":"..."}]}`;
  const res = await model.generateContent(prompt);
  const raw = res.response
    .text()
    .replace(/^```json\s*/i, '')
    .replace(/^```\s*/i, '')
    .replace(/```$/i, '')
    .trim();
  const parsed = JSON.parse(raw) as AiQuizGame;
  if (!Array.isArray(parsed.questions) || parsed.questions.length === 0) {
    throw new Error('Quiz generator returned invalid questions.');
  }
  return parsed;
}
