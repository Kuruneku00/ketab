export type ThemeMode = 'dark' | 'light';
export type ReadingWorldId = 'magical' | 'rainy' | 'classic' | 'observatory';
export type EnvironmentTimePhase = 'day' | 'evening' | 'night';
export type AnimationIntensity = 'off' | 'subtle' | 'full';
export type AmbientSoundId =
  | 'library_quiet'
  | 'rain'
  | 'thunder'
  | 'fireplace'
  | 'wind'
  | 'page_turn'
  | 'clock_tick'
  | 'instrumental';
export type BookFormat = 'printed' | 'ebook' | 'audiobook' | 'pdf';
export type ReadingStatus = 'not_started' | 'currently_reading' | 'paused' | 'abandoned' | 'completed';
export type NoteType = 'personal_note' | 'favorite_quotation' | 'idea_reflection' | 'review';
export type GoalType = 'daily_pages' | 'daily_minutes' | 'monthly_books' | 'annual_books';
export type NavTab = 'home' | 'library' | 'timer' | 'notebook' | 'profile';

export interface UserProfile {
  id: string;
  displayName: string;
  nickname: string;
  style: 'magical' | 'modern';
  avatarDataUrl?: string;
  createdAt: number;
}

export interface BookItem {
  id: string;
  profileId: string;
  title: string;
  author: string;
  genre: string;
  isbn: string;
  format: BookFormat;
  totalPages: number;
  currentPage: number;
  coverDataUrl?: string;
  pdfStorageKey?: string;
  pdfFileName?: string;
  pdfFileSizeBytes?: number;
  pdfHash?: string;
  status: ReadingStatus;
  isFavorite: boolean;
  rating: number;
  createdAt: number;
}

export interface ReadingSession {
  id: string;
  profileId: string;
  bookId: string | null;
  bookTitle: string;
  pagesRead: number;
  durationSeconds: number;
  wasPomodoro: boolean;
  note: string;
  startedAt: number;
}

export interface NoteItem {
  id: string;
  profileId: string;
  type: NoteType;
  content: string;
  bookTitle: string;
  authorName: string;
  pageNumber?: number;
  tags: string[];
  isTrashed: boolean;
  createdAt: number;
}

export interface GoalItem {
  id: string;
  profileId: string;
  title: string;
  type: GoalType;
  targetValue: number;
  isActive: boolean;
}

export interface DiaryEntry {
  id: string;
  profileId: string;
  title: string;
  createdAt: number;
}

export interface AppState {
  theme: ThemeMode;
  readingWorld: ReadingWorldId | null;
  animationIntensity: AnimationIntensity;
  worldAnimationsEnabled: boolean;
  particlesEnabled: boolean;
  lightingEffectsEnabled: boolean;
  rainIntensity: number;
  rainLightningEnabled: boolean;
  ambientMasterVolume: number;
  ambientMuted: boolean;
  soundChannelEnabled: Record<AmbientSoundId, boolean>;
  soundChannelVolume: Record<AmbientSoundId, number>;
  persianDigits: boolean;
  fontScale: number;
  profiles: UserProfile[];
  activeProfileId: string | null;
  books: BookItem[];
  sessions: ReadingSession[];
  notes: NoteItem[];
  goals: GoalItem[];
  diary: DiaryEntry[];
}
