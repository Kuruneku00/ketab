import React, { useEffect, useMemo, useState } from 'react';
import {
  Award,
  BarChart3,
  BookOpen,
  CheckCircle2,
  ChevronLeft,
  Clock,
  Download,
  Edit3,
  FileText,
  Home,
  Library,
  Moon,
  Pause,
  Play,
  Plus,
  RotateCcw,
  Search,
  Settings,
  Sparkles,
  Square,
  Sun,
  Target,
  Trash2,
  User,
  UserPlus,
  Volume2,
  VolumeX,
} from 'lucide-react';
import {
  AmbientSoundId,
  AnimationIntensity,
  AppState,
  BookItem,
  EnvironmentTimePhase,
  GoalItem,
  NavTab,
  NoteItem,
  NoteType,
  ReadingSession,
  ReadingStatus,
  ReadingWorldId,
  ThemeMode,
  UserProfile,
} from './types';
import { formatClock, formatDurationFa, formatJalaliDate, toPersianDigits } from './utils/persian';
import { deletePdfBlob, formatBytesFa, loadPdfBlob } from './utils/pdfStorage';
import { EmptyShelfArmchairArt, OpenBookWindowArt, QuillAndInkArt } from './components/EmptyIllustrations';
import { HeroAtmosphereOverlay, ReadingWorldBackdrop } from './components/ReadingWorldBackdrop';
import { resolveEnvironmentTimePhase } from './utils/environmentTime';
import {
  AMBIENT_SOUNDS,
  READING_WORLDS,
  applyWorldCssVars,
  buildDefaultSoundChannelStates,
  resolveWorldConfig,
  resolveWorldPreview,
} from './utils/readingWorlds';
import { ambientAudioEngine } from './utils/ambientAudioEngine';
import {
  AddBookModal,
  CreateGoalModal,
  CreateNoteModal,
  CreateProfileModal,
  ImportPdfModal,
} from './components/SecondaryModals';

const STORAGE_KEY = 'ketabkhaneh_production_state_v1';

const DEFAULT_CHANNEL_STATES = buildDefaultSoundChannelStates('magical');

const INITIAL_EMPTY_STATE: AppState = {
  theme: 'dark',
  readingWorld: null,
  animationIntensity: 'full',
  worldAnimationsEnabled: true,
  particlesEnabled: true,
  lightingEffectsEnabled: true,
  rainIntensity: 0.72,
  rainLightningEnabled: false,
  ambientMasterVolume: 0.75,
  ambientMuted: false,
  soundChannelEnabled: DEFAULT_CHANNEL_STATES.enabled,
  soundChannelVolume: DEFAULT_CHANNEL_STATES.volume,
  persianDigits: true,
  fontScale: 1,
  profiles: [],
  activeProfileId: null,
  books: [],
  sessions: [],
  notes: [],
  goals: [],
  diary: [],
};

function loadInitialState(): AppState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return INITIAL_EMPTY_STATE;
    const parsed = JSON.parse(raw) as Partial<AppState>;
    const theme: ThemeMode = parsed.theme === 'light' || parsed.theme === 'dark' ? parsed.theme : 'dark';
    const worldId: ReadingWorldId | null =
      parsed.readingWorld && ['magical', 'rainy', 'classic', 'observatory'].includes(parsed.readingWorld)
        ? parsed.readingWorld
        : null;
    const worldDefaults = buildDefaultSoundChannelStates(worldId ?? 'magical');
    const legacyAnim = typeof parsed.worldAnimationsEnabled === 'boolean' ? parsed.worldAnimationsEnabled : true;
    const intensity: AnimationIntensity =
      parsed.animationIntensity && ['off', 'subtle', 'full'].includes(parsed.animationIntensity)
        ? parsed.animationIntensity
        : legacyAnim
          ? 'full'
          : 'off';
    return {
      ...INITIAL_EMPTY_STATE,
      ...parsed,
      theme,
      readingWorld: worldId,
      animationIntensity: intensity,
      worldAnimationsEnabled: intensity !== 'off',
      particlesEnabled: typeof parsed.particlesEnabled === 'boolean' ? parsed.particlesEnabled : true,
      lightingEffectsEnabled: typeof parsed.lightingEffectsEnabled === 'boolean' ? parsed.lightingEffectsEnabled : true,
      rainIntensity:
        typeof parsed.rainIntensity === 'number' ? Math.max(0.25, Math.min(1, parsed.rainIntensity)) : 0.72,
      rainLightningEnabled: typeof parsed.rainLightningEnabled === 'boolean' ? parsed.rainLightningEnabled : false,
      ambientMasterVolume:
        typeof parsed.ambientMasterVolume === 'number'
          ? Math.max(0, Math.min(1, parsed.ambientMasterVolume))
          : INITIAL_EMPTY_STATE.ambientMasterVolume,
      ambientMuted: typeof parsed.ambientMuted === 'boolean' ? parsed.ambientMuted : false,
      soundChannelEnabled: {
        ...worldDefaults.enabled,
        ...(parsed.soundChannelEnabled ?? {}),
      },
      soundChannelVolume: {
        ...worldDefaults.volume,
        ...(parsed.soundChannelVolume ?? {}),
      },
      profiles: Array.isArray(parsed.profiles) ? parsed.profiles : [],
      books: Array.isArray(parsed.books) ? parsed.books : [],
      sessions: Array.isArray(parsed.sessions) ? parsed.sessions : [],
      notes: Array.isArray(parsed.notes) ? parsed.notes : [],
      goals: Array.isArray(parsed.goals) ? parsed.goals : [],
      diary: Array.isArray(parsed.diary) ? parsed.diary : [],
    };
  } catch {
    return INITIAL_EMPTY_STATE;
  }
}

type SecondaryView =
  | null
  | 'stats'
  | 'goals'
  | 'settings'
  | 'search'
  | 'aurelius'
  | 'reading_room'
  | 'book_detail'
  | 'pdf_reader';

const STATUS_LABELS: Record<ReadingStatus, string> = {
  not_started: 'شروع نشده',
  currently_reading: 'در حال مطالعه',
  paused: 'متوقف‌شده',
  abandoned: 'نیمه‌تمام',
  completed: 'تمام شده',
};

const NOTE_TYPE_LABELS: Record<NoteType, string> = {
  personal_note: 'یادداشت شخصی',
  favorite_quotation: 'نقل‌قول محبوب',
  idea_reflection: 'ایده و برداشت',
  review: 'نقد و بررسی',
};

export default function App() {
  const [state, setState] = useState<AppState>(loadInitialState);
  const [activeTab, setActiveTab] = useState<NavTab>('home');
  const [secondaryView, setSecondaryView] = useState<SecondaryView>(null);
  const [selectedBookId, setSelectedBookId] = useState<string | null>(null);

  // Modals & Confirmations
  const [showAddBook, setShowAddBook] = useState(false);
  const [showImportPdf, setShowImportPdf] = useState(false);
  const [showCreateNote, setShowCreateNote] = useState(false);
  const [showCreateProfile, setShowCreateProfile] = useState(false);
  const [editingProfile, setEditingProfile] = useState<UserProfile | null>(null);
  const [confirmDeleteProfile, setConfirmDeleteProfile] = useState<UserProfile | null>(null);
  const [confirmDeleteBook, setConfirmDeleteBook] = useState<BookItem | null>(null);
  const [showCreateGoal, setShowCreateGoal] = useState(false);
  const [heroImgFailed, setHeroImgFailed] = useState(false);

  // Offline PDF Reader state
  const [pdfObjectUrl, setPdfObjectUrl] = useState<string | null>(null);
  const [pdfLoadError, setPdfLoadError] = useState<string | null>(null);
  const [pdfReaderPage, setPdfReaderPage] = useState(1);
  const [pdfReaderSeconds, setPdfReaderSeconds] = useState(0);

  // Library & Notebook Filters
  const [libraryFilter, setLibraryFilter] = useState<'all' | 'reading' | 'completed' | 'pdf' | 'favorites'>('all');
  const [libraryView, setLibraryView] = useState<'grid' | 'list'>('grid');
  const [noteFilter, setNoteFilter] = useState<'all' | NoteType>('all');
  const [goalsSubTab, setGoalsSubTab] = useState<'goals' | 'achievements'>('goals');

  // Timer state
  const [timerRunning, setTimerRunning] = useState(false);
  const [timerSeconds, setTimerSeconds] = useState(0);
  const [pomodoroMode, setPomodoroMode] = useState(false);
  const [timerBookId, setTimerBookId] = useState<string>('');
  const [pendingSessionConfirm, setPendingSessionConfirm] = useState(false);
  const [sessionPagesInput, setSessionPagesInput] = useState('');
  const [sessionNoteInput, setSessionNoteInput] = useState('');

  // Search & Aurelius & Immersive Reading World Audio
  const [searchQuery, setSearchQuery] = useState('');
  const [aureliusInput, setAureliusInput] = useState('');
  const [aureliusMessages, setAureliusMessages] = useState<{ sender: string; text: string }[]>([
    {
      sender: 'اورلیوس',
      text: 'درود! من اورلیوس هستم؛ کتابدار و همراه آفلاین مطالعه شما. تمام پاسخ‌های من بر پایه داده‌های واقعی کتابخانه شما است.',
    },
  ]);
  const [ambientPlaying, setAmbientPlaying] = useState(false);
  const [sleepTimerMinutes, setSleepTimerMinutes] = useState(0);
  const [sleepTimerRemainingSeconds, setSleepTimerRemainingSeconds] = useState(0);
  const [showAllSoundChannels, setShowAllSoundChannels] = useState(false);
  const [personalizationOpen, setPersonalizationOpen] = useState(true);
  const [pageTurnTrigger, setPageTurnTrigger] = useState(0);
  const [timePhase, setTimePhase] = useState<EnvironmentTimePhase>(() => resolveEnvironmentTimePhase());

  useEffect(() => {
    const refreshPhase = () => setTimePhase(resolveEnvironmentTimePhase());
    const intervalId = window.setInterval(refreshPhase, 60000);
    window.addEventListener('focus', refreshPhase);
    document.addEventListener('visibilitychange', refreshPhase);
    return () => {
      window.clearInterval(intervalId);
      window.removeEventListener('focus', refreshPhase);
      document.removeEventListener('visibilitychange', refreshPhase);
    };
  }, []);

  const activeWorld = useMemo(
    () => resolveWorldConfig(state.readingWorld, state.theme, timePhase),
    [state.readingWorld, state.theme, timePhase]
  );
  const isThemeLocked = activeWorld.isThemeLocked;

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore quota errors cleanly
    }
  }, [state]);

  useEffect(() => {
    const root = document.documentElement;
    if (activeWorld.isDarkSurface) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    applyWorldCssVars(root, state.readingWorld, state.theme, timePhase);
    setHeroImgFailed(false);
  }, [state.theme, state.readingWorld, timePhase, activeWorld.isDarkSurface]);

  useEffect(() => {
    ambientAudioEngine.sync({
      playing: ambientPlaying,
      muted: state.ambientMuted,
      masterVolume: state.ambientMasterVolume,
      channelEnabled: state.soundChannelEnabled,
      channelVolume: state.soundChannelVolume,
    });
  }, [
    ambientPlaying,
    state.ambientMuted,
    state.ambientMasterVolume,
    state.soundChannelEnabled,
    state.soundChannelVolume,
  ]);

  useEffect(() => {
    const onVisibility = () => {
      ambientAudioEngine.setDocumentHidden(document.hidden);
    };
    document.addEventListener('visibilitychange', onVisibility);
    return () => {
      document.removeEventListener('visibilitychange', onVisibility);
      ambientAudioEngine.dispose();
    };
  }, []);

  useEffect(() => {
    if (sleepTimerRemainingSeconds <= 0) return;
    const id = window.setInterval(() => {
      setSleepTimerRemainingSeconds((prev) => {
        if (prev <= 1) {
          setAmbientPlaying(false);
          setSleepTimerMinutes(0);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [sleepTimerRemainingSeconds]);

  const handleSetTheme = (nextTheme: ThemeMode) => {
    if (state.readingWorld !== null) return;
    setState((p) => ({ ...p, theme: nextTheme }));
  };

  const handleToggleTheme = () => {
    if (state.readingWorld !== null) return;
    setState((p) => ({ ...p, theme: p.theme === 'dark' ? 'light' : 'dark' }));
  };

  const handleSelectReadingWorld = (worldId: ReadingWorldId | null) => {
    if (worldId === null) {
      setState((p) => ({
        ...p,
        readingWorld: null,
      }));
      return;
    }
    const defaults = buildDefaultSoundChannelStates(worldId);
    setState((p) => ({
      ...p,
      readingWorld: worldId,
      soundChannelEnabled: defaults.enabled,
      soundChannelVolume: defaults.volume,
    }));
  };

  const handleSelectSleepTimer = (minutes: number) => {
    setSleepTimerMinutes(minutes);
    setSleepTimerRemainingSeconds(minutes > 0 ? minutes * 60 : 0);
  };

  useEffect(() => {
    if (!timerRunning) return;
    const id = window.setInterval(() => {
      setTimerSeconds((prev) => prev + 1);
    }, 1000);
    return () => window.clearInterval(id);
  }, [timerRunning]);

  const activeProfile = useMemo(
    () => state.profiles.find((p) => p.id === state.activeProfileId) ?? state.profiles[0] ?? null,
    [state.profiles, state.activeProfileId]
  );

  const profileStyle: 'magical' | 'modern' = activeProfile?.style ?? 'magical';
  const currentPid = activeProfile?.id ?? '__anonymous__';

  const profileBooks = useMemo(
    () => state.books.filter((b) => b.profileId === currentPid),
    [state.books, currentPid]
  );
  const profileSessions = useMemo(
    () => state.sessions.filter((s) => s.profileId === currentPid),
    [state.sessions, currentPid]
  );
  const profileNotes = useMemo(
    () => state.notes.filter((n) => n.profileId === currentPid && !n.isTrashed),
    [state.notes, currentPid]
  );
  const profileGoals = useMemo(
    () => state.goals.filter((g) => g.profileId === currentPid),
    [state.goals, currentPid]
  );
  const profileDiary = useMemo(
    () => state.diary.filter((d) => d.profileId === currentPid),
    [state.diary, currentPid]
  );

  // Genuine statistics strictly calculated from real stored records
  const stats = useMemo(() => {
    const todayStr = new Date().toDateString();
    const todaySessions = profileSessions.filter((s) => new Date(s.startedAt).toDateString() === todayStr);
    const totalPages = profileSessions.reduce((acc, s) => acc + s.pagesRead, 0);
    const totalSeconds = profileSessions.reduce((acc, s) => acc + s.durationSeconds, 0);
    const pagesToday = todaySessions.reduce((acc, s) => acc + s.pagesRead, 0);
    const secondsToday = todaySessions.reduce((acc, s) => acc + s.durationSeconds, 0);
    const completedBooks = profileBooks.filter((b) => b.status === 'completed').length;
    const distinctGenres = new Set(profileBooks.map((b) => b.genre).filter(Boolean)).size;

    const unlockedKeys: string[] = [];
    if (completedBooks >= 1) unlockedKeys.push('first_book');
    if (totalPages >= 100) unlockedKeys.push('pages_100');
    if (totalPages >= 500) unlockedKeys.push('pages_500');
    if (distinctGenres >= 3) unlockedKeys.push('genres_3');
    if (profileNotes.length >= 1) unlockedKeys.push('first_note');
    if (profileNotes.filter((n) => n.type === 'favorite_quotation').length >= 5) unlockedKeys.push('quotes_5');

    return {
      totalBooks: profileBooks.length,
      completedBooks,
      totalPages,
      totalSeconds,
      pagesToday,
      secondsToday,
      streakDays: todaySessions.length > 0 ? 1 : 0,
      unlockedKeys,
    };
  }, [profileBooks, profileSessions, profileNotes]);

  const currentReadingBook = useMemo(
    () => profileBooks.find((b) => b.status === 'currently_reading') ?? null,
    [profileBooks]
  );

  const selectedBook = useMemo(
    () => profileBooks.find((b) => b.id === selectedBookId) ?? null,
    [profileBooks, selectedBookId]
  );

  const pdfStorageBytes = useMemo(
    () => profileBooks.filter((b) => b.format === 'pdf').reduce((acc, b) => acc + (b.pdfFileSizeBytes ?? 0), 0),
    [profileBooks]
  );

  useEffect(() => {
    if (secondaryView !== 'pdf_reader' || !selectedBook?.pdfStorageKey) {
      setPdfObjectUrl(null);
      setPdfLoadError(null);
      return;
    }
    let revoked = false;
    let localUrl: string | null = null;
    setPdfReaderPage(Math.max(1, Math.min(selectedBook.totalPages || 1, selectedBook.currentPage || 1)));
    setPdfReaderSeconds(0);
    setPdfLoadError(null);

    loadPdfBlob(selectedBook.pdfStorageKey)
      .then((blob) => {
        if (revoked) return;
        if (!blob) {
          setPdfLoadError('فایل PDF در حافظه داخلی یافت نشد.');
          return;
        }
        localUrl = URL.createObjectURL(blob);
        setPdfObjectUrl(localUrl);
      })
      .catch(() => {
        if (!revoked) setPdfLoadError('خطا در بارگذاری فایل PDF.');
      });

    const timerId = window.setInterval(() => {
      setPdfReaderSeconds((prev) => prev + 1);
    }, 1000);

    return () => {
      revoked = true;
      window.clearInterval(timerId);
      if (localUrl) URL.revokeObjectURL(localUrl);
    };
  }, [secondaryView, selectedBook?.id, selectedBook?.pdfStorageKey]);

  const n = (val: string | number) => toPersianDigits(val, state.persianDigits);

  const handleCreateProfile = (
    displayName: string,
    nickname: string,
    style: 'magical' | 'modern',
    avatarDataUrl?: string
  ) => {
    const profile: UserProfile = {
      id: `prof_${Date.now()}`,
      displayName,
      nickname,
      style,
      avatarDataUrl,
      createdAt: Date.now(),
    };
    setState((prev) => ({
      ...prev,
      profiles: [...prev.profiles, profile],
      activeProfileId: profile.id,
    }));
    setShowCreateProfile(false);
  };

  const handleUpdateProfile = (
    profileId: string,
    displayName: string,
    nickname: string,
    style: 'magical' | 'modern',
    avatarDataUrl?: string
  ) => {
    setState((prev) => ({
      ...prev,
      profiles: prev.profiles.map((p) =>
        p.id === profileId ? { ...p, displayName, nickname, style, avatarDataUrl } : p
      ),
    }));
    setEditingProfile(null);
  };

  const handleDeleteProfileConfirmed = async (target: UserProfile) => {
    const targetBooks = state.books.filter((b) => b.profileId === target.id);
    for (const b of targetBooks) {
      await deletePdfBlob(b.pdfStorageKey);
    }
    setState((prev) => {
      const remaining = prev.profiles.filter((p) => p.id !== target.id);
      return {
        ...prev,
        profiles: remaining,
        activeProfileId: prev.activeProfileId === target.id ? remaining[0]?.id ?? null : prev.activeProfileId,
        books: prev.books.filter((b) => b.profileId !== target.id),
        sessions: prev.sessions.filter((s) => s.profileId !== target.id),
        notes: prev.notes.filter((nItem) => nItem.profileId !== target.id),
        goals: prev.goals.filter((g) => g.profileId !== target.id),
        diary: prev.diary.filter((d) => d.profileId !== target.id),
      };
    });
    setConfirmDeleteProfile(null);
  };

  const handleAddBook = (data: {
    title: string;
    author: string;
    totalPages: number;
    genre: string;
    isbn: string;
    format: BookItem['format'];
    coverDataUrl?: string;
  }) => {
    const newBook: BookItem = {
      id: `book_${Date.now()}`,
      profileId: currentPid,
      title: data.title,
      author: data.author,
      genre: data.genre,
      isbn: data.isbn,
      format: data.format,
      totalPages: data.totalPages,
      currentPage: 0,
      coverDataUrl: data.coverDataUrl,
      status: 'currently_reading',
      isFavorite: false,
      rating: 0,
      createdAt: Date.now(),
    };
    setState((prev) => ({
      ...prev,
      books: [newBook, ...prev.books],
      diary: [
        { id: `d_${Date.now()}`, profileId: currentPid, title: `افزودن کتاب «${data.title}»`, createdAt: Date.now() },
        ...prev.diary,
      ],
    }));
    setShowAddBook(false);
  };

  const handleImportPdfBook = (data: {
    title: string;
    author: string;
    genre: string;
    totalPages: number;
    coverDataUrl?: string;
    pdfStorageKey: string;
    pdfFileName: string;
    pdfFileSizeBytes: number;
    pdfHash: string;
  }) => {
    const newBook: BookItem = {
      id: `book_${Date.now()}`,
      profileId: currentPid,
      title: data.title,
      author: data.author,
      genre: data.genre,
      isbn: '',
      format: 'pdf',
      totalPages: data.totalPages,
      currentPage: 0,
      coverDataUrl: data.coverDataUrl,
      pdfStorageKey: data.pdfStorageKey,
      pdfFileName: data.pdfFileName,
      pdfFileSizeBytes: data.pdfFileSizeBytes,
      pdfHash: data.pdfHash,
      status: 'not_started',
      isFavorite: false,
      rating: 0,
      createdAt: Date.now(),
    };
    setState((prev) => ({
      ...prev,
      books: [newBook, ...prev.books],
      diary: [
        { id: `d_${Date.now()}`, profileId: currentPid, title: `وارد کردن کتاب PDF «${data.title}»`, createdAt: Date.now() },
        ...prev.diary,
      ],
    }));
    setShowImportPdf(false);
    setSelectedBookId(newBook.id);
    setSecondaryView('book_detail');
  };

  const handleClosePdfReader = (book: BookItem) => {
    const safePage = Math.max(1, Math.min(book.totalPages || 1, pdfReaderPage));
    const pagesDelta = Math.max(0, safePage - book.currentPage);
    setState((prev) => {
      const updatedBooks = prev.books.map((b) =>
        b.id === book.id
          ? {
              ...b,
              currentPage: safePage,
              status:
                book.totalPages > 0 && safePage >= book.totalPages
                  ? ('completed' as const)
                  : ('currently_reading' as const),
            }
          : b
      );
      const nextSessions =
        pdfReaderSeconds >= 10
          ? [
              {
                id: `sess_${Date.now()}`,
                profileId: currentPid,
                bookId: book.id,
                bookTitle: book.title,
                pagesRead: pagesDelta,
                durationSeconds: pdfReaderSeconds,
                wasPomodoro: false,
                note: 'مطالعه فایل PDF',
                startedAt: Date.now(),
              },
              ...prev.sessions,
            ]
          : prev.sessions;
      return { ...prev, books: updatedBooks, sessions: nextSessions };
    });
    setSecondaryView('book_detail');
  };

  const handleDeleteBookConfirmed = async (book: BookItem) => {
    if (book.pdfStorageKey) {
      await deletePdfBlob(book.pdfStorageKey);
    }
    setState((prev) => ({
      ...prev,
      books: prev.books.filter((b) => b.id !== book.id),
    }));
    setConfirmDeleteBook(null);
    setSecondaryView(null);
  };

  const handleConfirmSession = (e: React.FormEvent) => {
    e.preventDefault();
    const pages = Math.max(0, parseInt(sessionPagesInput || '0', 10) || 0);
    const linkedBook = profileBooks.find((b) => b.id === timerBookId) ?? null;
    const newSession: ReadingSession = {
      id: `sess_${Date.now()}`,
      profileId: currentPid,
      bookId: linkedBook?.id ?? null,
      bookTitle: linkedBook?.title ?? 'مطالعه آزاد',
      pagesRead: pages,
      durationSeconds: timerSeconds,
      wasPomodoro: pomodoroMode,
      note: sessionNoteInput.trim(),
      startedAt: Date.now(),
    };

    setState((prev) => {
      const updatedBooks = prev.books.map((b) => {
        if (!linkedBook || b.id !== linkedBook.id) return b;
        const nextPage = b.totalPages > 0 ? Math.min(b.totalPages, b.currentPage + pages) : b.currentPage + pages;
        const finished = b.totalPages > 0 && nextPage >= b.totalPages;
        return {
          ...b,
          currentPage: nextPage,
          status: finished ? ('completed' as const) : ('currently_reading' as const),
        };
      });
      return {
        ...prev,
        books: updatedBooks,
        sessions: [newSession, ...prev.sessions],
        diary: [
          {
            id: `d_${Date.now()}`,
            profileId: currentPid,
            title: `ثبت جلسه مطالعه (${n(pages)} صفحه${linkedBook ? ` از ${linkedBook.title}` : ''})`,
            createdAt: Date.now(),
          },
          ...prev.diary,
        ],
      };
    });

    setPendingSessionConfirm(false);
    setTimerRunning(false);
    setTimerSeconds(0);
    setSessionPagesInput('');
    setSessionNoteInput('');
  };

  const handleSaveNote = (data: {
    type: NoteType;
    content: string;
    bookTitle: string;
    authorName: string;
    tags: string[];
  }) => {
    const item: NoteItem = {
      id: `note_${Date.now()}`,
      profileId: currentPid,
      type: data.type,
      content: data.content,
      bookTitle: data.bookTitle,
      authorName: data.authorName,
      tags: data.tags,
      isTrashed: false,
      createdAt: Date.now(),
    };
    setState((prev) => ({
      ...prev,
      notes: [item, ...prev.notes],
    }));
    setShowCreateNote(false);
  };

  const handleAddGoal = (title: string, type: GoalItem['type'], targetValue: number) => {
    const g: GoalItem = {
      id: `goal_${Date.now()}`,
      profileId: currentPid,
      title,
      type,
      targetValue,
      isActive: true,
    };
    setState((prev) => ({ ...prev, goals: [g, ...prev.goals] }));
    setShowCreateGoal(false);
  };

  const handleAskAurelius = (e: React.FormEvent) => {
    e.preventDefault();
    if (!aureliusInput.trim()) return;
    const q = aureliusInput.trim();
    let reply = '';
    if (profileBooks.length === 0 && profileNotes.length === 0) {
      reply =
        'کتابخانه شما هنوز خالی است. نخستین کتاب خود را اضافه کنید تا آمار واقعی و پیشنهادهای شخصی‌سازی‌شده بر پایه کتاب‌هایتان آماده شود.';
    } else if (q.includes('آمار') || q.includes('صفحه')) {
      reply = `بر اساس فعالیت ثبت‌شده شما: ${n(stats.totalBooks)} کتاب در کتابخانه، ${n(stats.totalPages)} صفحه مطالعه‌شده و ${n(stats.completedBooks)} کتاب تمام‌شده دارید.`;
    } else {
      const nextUnread = profileBooks.find((b) => b.status === 'currently_reading' || b.status === 'not_started');
      reply = nextUnread
        ? `پیشنهاد می‌کنم مطالعه کتاب «${nextUnread.title}» را ادامه دهید.`
        : 'تمام کتاب‌های فعلی شما تکمیل شده‌اند؛ زمان افزودن یک کتاب تازه فرا رسیده است.';
    }
    setAureliusMessages((prev) => [...prev, { sender: 'شما', text: q }, { sender: 'اورلیوس', text: reply }]);
    setAureliusInput('');
  };

  const handleExportJson = () => {
    const payload = JSON.stringify(
      {
        exportedAt: new Date().toISOString(),
        profile: activeProfile?.displayName ?? 'کاربر',
        books: profileBooks,
        notes: profileNotes,
        sessions: profileSessions,
        goals: profileGoals,
      },
      null,
      2
    );
    const blob = new Blob([payload], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `ketabkhaneh-backup-${Date.now()}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const filteredBooks = useMemo(() => {
    return profileBooks.filter((b) => {
      if (libraryFilter === 'reading') return b.status === 'currently_reading';
      if (libraryFilter === 'completed') return b.status === 'completed';
      if (libraryFilter === 'pdf') return b.format === 'pdf';
      if (libraryFilter === 'favorites') return b.isFavorite;
      return true;
    });
  }, [profileBooks, libraryFilter]);

  const filteredNotes = useMemo(() => {
    if (noteFilter === 'all') return profileNotes;
    return profileNotes.filter((item) => item.type === noteFilter);
  }, [profileNotes, noteFilter]);

  const searchResults = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return { books: [], notes: [], summary: '' };
    if (q.includes('هنوز نخوانده')) {
      return {
        books: profileBooks.filter((b) => b.status === 'not_started'),
        notes: [],
        summary: 'نتایج هوشمند برای کتاب‌های شروع‌نشده',
      };
    }
    return {
      books: profileBooks.filter(
        (b) =>
          b.title.toLowerCase().includes(q) ||
          b.author.toLowerCase().includes(q) ||
          b.genre.toLowerCase().includes(q)
      ),
      notes: profileNotes.filter(
        (item) =>
          item.content.toLowerCase().includes(q) ||
          item.bookTitle.toLowerCase().includes(q) ||
          item.tags.some((t) => t.toLowerCase().includes(q))
      ),
      summary: '',
    };
  }, [searchQuery, profileBooks, profileNotes]);

  const todayJalali = formatJalaliDate(Date.now(), state.persianDigits);

  const openTab = (tab: NavTab) => {
    setSecondaryView(null);
    setActiveTab(tab);
  };

  return (
    <div
      data-profile-style={profileStyle}
      data-reading-world={state.readingWorld ?? 'ordinary'}
      className="relative min-h-screen bg-[var(--bg-canvas)] text-[var(--text-primary)] transition-colors duration-300"
      style={{ fontSize: `${state.fontScale * 100}%` }}
    >
      <ReadingWorldBackdrop
        worldId={state.readingWorld}
        timePhase={timePhase}
        animationIntensity={state.animationIntensity}
        particlesEnabled={state.particlesEnabled}
        lightingEffectsEnabled={state.lightingEffectsEnabled}
        rainIntensity={state.rainIntensity}
        rainLightningEnabled={state.rainLightningEnabled}
        pageTurnTrigger={pageTurnTrigger}
      />
      {/* Top Desktop Navigation & Brand Bar (3-zone contract) */}
      <header className="sticky top-0 z-30 border-b border-[var(--border-hairline)] bg-[var(--bg-canvas)]/90 backdrop-blur-md">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-8 px-4 py-3 sm:px-6">
          <button
            onClick={() => openTab('home')}
            className="flex shrink-0 items-center gap-2.5 text-lg font-bold tracking-tight text-[var(--text-primary)] whitespace-nowrap"
          >
            <BookOpen className="h-5 w-5 text-[var(--accent-gold)]" />
            <span>کتابخانه</span>
          </button>

          <nav className="hidden items-center gap-6 text-sm font-medium text-[var(--text-secondary)] md:flex">
            {(
              [
                ['home', 'خانه'],
                ['library', 'کتابخانه'],
                ['timer', 'مطالعه'],
                ['notebook', 'دفترچه'],
                ['profile', 'پروفایل'],
              ] as const
            ).map(([tab, label]) => (
              <button
                key={tab}
                onClick={() => openTab(tab)}
                className={`whitespace-nowrap shrink-0 py-1 transition-colors ${
                  activeTab === tab && !secondaryView
                    ? 'border-b-2 border-[var(--accent-gold)] text-[var(--accent-gold)]'
                    : 'hover:text-[var(--text-primary)]'
                }`}
              >
                {label}
              </button>
            ))}
          </nav>

          <div className="flex shrink-0 items-center gap-2">
            <button
              onClick={() => setSecondaryView('search')}
              className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
              aria-label="جستجوی سراسری"
              title="جستجو"
            >
              <Search className="h-4 w-4" />
            </button>
            {!isThemeLocked && (
              <button
                onClick={handleToggleTheme}
                className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--accent-gold)] hover:bg-[var(--bg-elevated)]"
                aria-label="تغییر پوسته"
                title={state.theme === 'dark' ? 'پوسته روشن' : 'پوسته تاریک'}
              >
                {state.theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              </button>
            )}
          </div>
        </div>
      </header>

      {/* Main Content Container */}
      <main className="relative z-10 mx-auto max-w-6xl px-4 pb-24 pt-5 sm:px-6 md:pb-12">
        {/* SECONDARY VIEWS */}
        {secondaryView === 'search' && (
          <section className="space-y-4">
            <div className="flex items-center gap-3">
              <button
                onClick={() => setSecondaryView(null)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                aria-label="بازگشت"
              >
                <ChevronLeft className="h-5 w-5 rotate-180" />
              </button>
              <div className="relative flex-1">
                <Search className="pointer-events-none absolute right-3.5 top-3.5 h-4 w-4 text-[var(--text-secondary)]" />
                <input
                  autoFocus
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="جستجو در کتاب‌ها، یادداشت‌ها، یا عبارت‌هایی مثل «هنوز نخوانده‌ام»..."
                  className="w-full rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] py-3 pl-4 pr-10 text-sm outline-none focus:border-[var(--accent-gold)]"
                />
              </div>
            </div>

            {searchResults.summary && (
              <p className="text-xs font-medium text-[var(--accent-gold)]">{searchResults.summary}</p>
            )}

            {!searchQuery.trim() ? (
              <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-8 text-center">
                <p className="text-sm text-[var(--text-secondary)]">
                  عبارت مورد نظر خود را تایپ کنید تا بین کتاب‌ها، نویسندگان و یادداشت‌ها جستجو شود.
                </p>
              </div>
            ) : searchResults.books.length === 0 && searchResults.notes.length === 0 ? (
              <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-8 text-center">
                <p className="text-sm font-medium text-[var(--text-primary)]">نتیجه‌ای یافت نشد</p>
              </div>
            ) : (
              <div className="grid gap-3 md:grid-cols-2">
                {searchResults.books.map((book) => (
                  <button
                    key={book.id}
                    onClick={() => {
                      setSelectedBookId(book.id);
                      setSecondaryView('book_detail');
                    }}
                    className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4 text-right"
                  >
                    <div className="font-semibold">{book.title}</div>
                    <div className="mt-1 text-xs text-[var(--text-secondary)]">{book.author || 'بدون نویسنده'}</div>
                  </button>
                ))}
                {searchResults.notes.map((note) => (
                  <div key={note.id} className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4">
                    <div className="text-xs text-[var(--accent-gold)]">{NOTE_TYPE_LABELS[note.type]}</div>
                    <div className="mt-1 text-sm">{note.content}</div>
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        {secondaryView === 'stats' && (
          <section className="space-y-5">
            <div className="flex items-center gap-3">
              <button
                onClick={() => setSecondaryView(null)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                aria-label="بازگشت"
              >
                <ChevronLeft className="h-5 w-5 rotate-180" />
              </button>
              <h1 className="text-xl font-bold">آمار و تحلیل‌ها</h1>
            </div>

            {profileSessions.length === 0 && profileBooks.length === 0 ? (
              <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-8 text-center">
                <BarChart3 className="mx-auto mb-3 h-10 w-10 text-[var(--text-secondary)]" />
                <h2 className="text-base font-semibold">هنوز داده‌ای برای نمایش وجود ندارد</h2>
                <p className="mt-1 text-xs text-[var(--text-secondary)]">
                  با مطالعه بیشتر و ثبت جلسات واقعی، آمار شما اینجا نمایش داده می‌شود.
                </p>
              </div>
            ) : null}

            <div className="grid grid-cols-3 gap-3">
              <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4 text-center">
                <div className="tabular-nums text-2xl font-bold text-[var(--accent-gold)]">{n(stats.totalBooks)}</div>
                <div className="mt-1 text-xs text-[var(--text-secondary)]">کتاب‌ها</div>
              </div>
              <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4 text-center">
                <div className="tabular-nums text-2xl font-bold text-[var(--accent-gold)]">
                  {n(Math.floor(stats.totalSeconds / 3600))}
                </div>
                <div className="mt-1 text-xs text-[var(--text-secondary)]">ساعت مطالعه</div>
              </div>
              <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4 text-center">
                <div className="tabular-nums text-2xl font-bold text-[var(--accent-gold)]">{n(stats.totalPages)}</div>
                <div className="mt-1 text-xs text-[var(--text-secondary)]">صفحات</div>
              </div>
            </div>
          </section>
        )}

        {secondaryView === 'goals' && (
          <section className="space-y-5">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <button
                  onClick={() => setSecondaryView(null)}
                  className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                  aria-label="بازگشت"
                >
                  <ChevronLeft className="h-5 w-5 rotate-180" />
                </button>
                <h1 className="text-xl font-bold">اهداف و دستاوردها</h1>
              </div>
              <button
                onClick={() => setShowCreateGoal(true)}
                className="flex items-center gap-1.5 rounded-xl bg-[var(--accent-gold)] px-4 py-2 text-xs font-semibold text-[var(--bg-canvas)]"
              >
                <Plus className="h-4 w-4" />
                <span>هدف جدید</span>
              </button>
            </div>

            <div className="inline-flex gap-1 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-1">
              <button
                onClick={() => setGoalsSubTab('goals')}
                className={`rounded-lg px-4 py-1.5 text-xs font-medium ${
                  goalsSubTab === 'goals' ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]' : 'text-[var(--text-secondary)]'
                }`}
              >
                اهداف
              </button>
              <button
                onClick={() => setGoalsSubTab('achievements')}
                className={`rounded-lg px-4 py-1.5 text-xs font-medium ${
                  goalsSubTab === 'achievements'
                    ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                    : 'text-[var(--text-secondary)]'
                }`}
              >
                دستاوردها
              </button>
            </div>

            {goalsSubTab === 'goals' ? (
              profileGoals.length === 0 ? (
                <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-10 text-center">
                  <Target className="mx-auto mb-3 h-12 w-12 text-[var(--accent-gold)]" />
                  <h2 className="text-base font-bold">هنوز هدفی تعریف نکرده‌اید</h2>
                  <p className="mt-1 text-xs text-[var(--text-secondary)]">یک هدف جدید برای خود تعیین کنید</p>
                  <button
                    onClick={() => setShowCreateGoal(true)}
                    className="mt-5 rounded-full bg-[var(--accent-gold)] px-6 py-2.5 text-sm font-semibold text-[var(--bg-canvas)]"
                  >
                    + ساخت هدف جدید
                  </button>
                </div>
              ) : (
                <div className="grid gap-3 md:grid-cols-2">
                  {profileGoals.map((goal) => (
                    <div key={goal.id} className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4">
                      <div className="font-semibold">{goal.title}</div>
                      <div className="tabular-nums mt-1 text-xs text-[var(--accent-gold)]">
                        هدف: {n(goal.targetValue)}
                      </div>
                    </div>
                  ))}
                </div>
              )
            ) : (
              <div className="grid gap-3 md:grid-cols-2">
                {[
                  ['first_book', 'نخستین کتاب تمام‌شده', 'اتمام اولین کتاب'],
                  ['pages_100', 'صد صفحه نخست', 'مطالعه ۱۰۰ صفحه واقعی'],
                  ['pages_500', 'پانصد صفحه دانش', 'مطالعه ۵۰۰ صفحه واقعی'],
                  ['genres_3', 'تنوع ذائقه', 'ثبت کتاب در ۳ ژانر'],
                  ['first_note', 'نویسنده حاشیه‌ها', 'ثبت اولین یادداشت'],
                  ['quotes_5', 'گنجینه نقل‌قول‌ها', 'ذخیره ۵ نقل‌قول محبوب'],
                ].map(([key, title, desc]) => {
                  const unlocked = stats.unlockedKeys.includes(key);
                  return (
                    <div
                      key={key}
                      className="flex items-center justify-between rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4"
                    >
                      <div>
                        <div className={`font-semibold ${unlocked ? 'text-[var(--accent-gold)]' : ''}`}>{title}</div>
                        <div className="text-xs text-[var(--text-secondary)]">{desc}</div>
                      </div>
                      <Award className={`h-5 w-5 ${unlocked ? 'text-[var(--accent-gold)]' : 'text-[var(--text-secondary)]/40'}`} />
                    </div>
                  );
                })}
              </div>
            )}
          </section>
        )}

        {secondaryView === 'settings' && (
          <section className="space-y-4">
            <div className="flex items-center gap-3">
              <button
                onClick={() => setSecondaryView(null)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                aria-label="بازگشت"
              >
                <ChevronLeft className="h-5 w-5 rotate-180" />
              </button>
              <h1 className="text-xl font-bold">تنظیمات</h1>
            </div>

            <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 space-y-4">
              <div className="flex items-center justify-between gap-2">
                <h2 className="font-semibold">ظاهر و نما</h2>
                <span className="text-xs font-medium text-[var(--accent-gold)]">
                  {isThemeLocked ? `ظاهر فعال: ${activeWorld.titleFa}` : 'ظاهر عادی برنامه'}
                </span>
              </div>
              <div className="flex items-center justify-between gap-3">
                <span className="text-sm text-[var(--text-secondary)]">حالت نمایش</span>
                <div
                  className={`inline-flex gap-1 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] p-1 ${
                    isThemeLocked ? 'opacity-50' : ''
                  }`}
                >
                  <button
                    type="button"
                    disabled={isThemeLocked}
                    onClick={() => handleSetTheme('light')}
                    className={`rounded-lg px-4 py-1.5 text-xs font-medium transition-colors disabled:cursor-not-allowed ${
                      !isThemeLocked && state.theme === 'light'
                        ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                        : 'text-[var(--text-secondary)]'
                    }`}
                  >
                    روشن
                  </button>
                  <button
                    type="button"
                    disabled={isThemeLocked}
                    onClick={() => handleSetTheme('dark')}
                    className={`rounded-lg px-4 py-1.5 text-xs font-medium transition-colors disabled:cursor-not-allowed ${
                      isThemeLocked || state.theme === 'dark'
                        ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                        : 'text-[var(--text-secondary)]'
                    }`}
                  >
                    تاریک
                  </button>
                </div>
              </div>
              {isThemeLocked ? (
                <div className="space-y-2.5 rounded-xl border border-[var(--accent-gold)]/30 bg-[var(--bg-elevated)] p-3.5">
                  <p className="text-xs font-medium text-[var(--accent-gold)]">
                    این محیط دارای ظاهر اختصاصی و ثابت است.
                  </p>
                  <button
                    type="button"
                    onClick={() => handleSelectReadingWorld(null)}
                    className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-3.5 py-2 text-xs font-semibold text-[var(--text-primary)] hover:border-[var(--accent-gold)]"
                  >
                    بازگشت به ظاهر عادی برنامه ({state.theme === 'dark' ? 'تاریک' : 'روشن'})
                  </button>
                </div>
              ) : (
                <p className="text-[11px] text-[var(--text-secondary)]">
                  در حالت عادی می‌توانید بین پوسته تاریک و روشن جابه‌جا شوید. انتخاب دنیای مطالعه، ظاهر اختصاصی همان فضا را فعال می‌کند.
                </p>
              )}

              <div className="flex items-center justify-between">
                <span className="text-sm text-[var(--text-secondary)]">اعداد فارسی</span>
                <button
                  onClick={() => setState((p) => ({ ...p, persianDigits: !p.persianDigits }))}
                  className={`rounded-xl border px-4 py-1.5 text-xs font-medium ${
                    state.persianDigits
                      ? 'border-[var(--accent-gold)] bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                      : 'border-[var(--border-hairline)] bg-[var(--bg-elevated)]'
                  }`}
                >
                  {state.persianDigits ? 'فعال' : 'انگلیسی'}
                </button>
              </div>

              <div>
                <div className="mb-1 flex justify-between text-xs text-[var(--text-secondary)]">
                  <span>اندازه فونت</span>
                  <span className="tabular-nums">{n(Math.round(state.fontScale * 100))}٪</span>
                </div>
                <input
                  type="range"
                  min={0.9}
                  max={1.2}
                  step={0.05}
                  value={state.fontScale}
                  onChange={(e) => setState((p) => ({ ...p, fontScale: parseFloat(e.target.value) }))}
                  className="w-full accent-[var(--accent-gold)]"
                />
              </div>
            </div>

            <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
              <div className="font-semibold">مدیریت حافظه فایل‌های PDF</div>
              <div className="mt-1 text-xs text-[var(--text-secondary)]">
                فضای اشغال‌شده توسط کتاب‌های PDF این پروفایل: {formatBytesFa(pdfStorageBytes, state.persianDigits)}
              </div>
            </div>

            <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 flex items-center justify-between">
              <div>
                <div className="font-semibold">پشتیبان‌گیری و خروجی JSON</div>
                <div className="text-xs text-[var(--text-secondary)]">دریافت فایل کامل داده‌های پروفایل فعال</div>
              </div>
              <button
                onClick={handleExportJson}
                className="flex items-center gap-2 rounded-xl bg-[var(--accent-gold)] px-4 py-2 text-xs font-semibold text-[var(--bg-canvas)]"
              >
                <Download className="h-4 w-4" />
                <span>خروجی</span>
              </button>
            </div>
          </section>
        )}

        {secondaryView === 'aurelius' && (
          <section className="space-y-4">
            <div className="flex items-center gap-3">
              <button
                onClick={() => setSecondaryView(null)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                aria-label="بازگشت"
              >
                <ChevronLeft className="h-5 w-5 rotate-180" />
              </button>
              <h1 className="text-xl font-bold">اورلیوس — همراه مطالعه آفلاین</h1>
            </div>

            <div className="space-y-3 rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4">
              {aureliusMessages.map((msg, i) => (
                <div key={i} className="rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] p-3.5">
                  <div className="text-xs font-semibold text-[var(--accent-gold)]">{msg.sender}</div>
                  <p className="mt-1 text-sm leading-7">{msg.text}</p>
                </div>
              ))}
            </div>

            <form onSubmit={handleAskAurelius} className="flex gap-2">
              <input
                value={aureliusInput}
                onChange={(e) => setAureliusInput(e.target.value)}
                placeholder="درباره آمار یا پیشنهاد کتاب از اورلیوس بپرسید..."
                className="flex-1 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-4 py-3 text-sm outline-none focus:border-[var(--accent-gold)]"
              />
              <button
                type="submit"
                className="rounded-xl bg-[var(--accent-gold)] px-5 py-3 text-sm font-semibold text-[var(--bg-canvas)]"
              >
                ارسال
              </button>
            </form>
          </section>
        )}

        {secondaryView === 'reading_room' && (
          <section className="space-y-5">
            <div className="flex items-center gap-3">
              <button
                onClick={() => setSecondaryView(null)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                aria-label="بازگشت"
              >
                <ChevronLeft className="h-5 w-5 rotate-180" />
              </button>
              <div>
                <h1 className="text-xl font-bold">دنیاهای مطالعه و فضای صوتی</h1>
                <p className="text-xs text-[var(--text-secondary)]">چهار فضای زنده با نورپردازی، صدا و هویت اختصاصی</p>
              </div>
            </div>

            {/* Active Environment Showcase */}
            <div className="app-card overflow-hidden rounded-2xl border border-[var(--accent-gold)]/55 bg-[var(--bg-surface)]">
              <div
                onClick={() => setPageTurnTrigger((c) => c + 1)}
                className="relative h-40 w-full cursor-pointer overflow-hidden"
              >
                <img
                  key={activeWorld.heroImg}
                  src={activeWorld.heroImg}
                  alt={activeWorld.heroAlt}
                  referrerPolicy="no-referrer"
                  className="h-full w-full object-cover transition-opacity duration-500"
                />
                <HeroAtmosphereOverlay
                  worldId={state.readingWorld}
                  timePhase={timePhase}
                  animationIntensity={state.animationIntensity}
                  particlesEnabled={state.particlesEnabled}
                  lightingEffectsEnabled={state.lightingEffectsEnabled}
                  rainIntensity={state.rainIntensity}
                />
                <div
                  className="absolute inset-0"
                  style={{
                    background: activeWorld.isDarkSurface
                      ? `linear-gradient(to top, ${activeWorld.envTokens.bgCanvas}ee 0%, ${activeWorld.envTokens.bgCanvas}70 55%, rgba(0,0,0,0.16) 100%)`
                      : `linear-gradient(to top, ${activeWorld.envTokens.bgSurface}f0 0%, ${activeWorld.envTokens.bgSurface}80 55%, rgba(0,0,0,0.06) 100%)`,
                  }}
                />
                <span
                  className="absolute right-3 top-3 rounded-lg px-2.5 py-1 text-[11px] font-bold"
                  style={{
                    backgroundColor: activeWorld.envTokens.accentGold,
                    color: activeWorld.envTokens.bgCanvas,
                  }}
                >
                  {activeWorld.isImmersiveWorldActive
                    ? `فضای فعال · ${activeWorld.effectiveTimeLabelFa}`
                    : `حالت عادی · ${state.theme === 'dark' ? 'پوسته تاریک' : 'پوسته روشن'}`}
                </span>
                <div className="absolute inset-x-0 bottom-0 p-4">
                  <div className="text-lg font-bold" style={{ color: activeWorld.envTokens.textPrimary }}>
                    {activeWorld.titleFa}
                  </div>
                  <p className="text-xs" style={{ color: activeWorld.envTokens.textSecondary }}>
                    {activeWorld.subtitleFa}
                  </p>
                </div>
              </div>
              {activeWorld.isImmersiveWorldActive && (
                <div className="border-b border-[var(--border-hairline)] bg-[var(--bg-elevated)]/60 px-3.5 py-2 text-[11px] font-medium text-[var(--accent-gold)]">
                  این محیط دارای ظاهر اختصاصی و ثابت است.
                </div>
              )}
              <div className="flex flex-wrap gap-2.5 p-3.5">
                <button
                  onClick={() => setAmbientPlaying((prev) => !prev)}
                  className={`flex flex-1 items-center justify-center gap-2 rounded-xl px-4 py-2.5 text-xs font-semibold transition-transform active:scale-[0.98] ${
                    ambientPlaying
                      ? 'border border-[var(--accent-gold)]/60 bg-[var(--bg-elevated)] text-[var(--accent-gold)]'
                      : 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                  }`}
                >
                  {ambientPlaying ? <Pause className="h-4 w-4" /> : <Play className="h-4 w-4" />}
                  <span>{ambientPlaying ? 'توقف صدا' : 'پخش فضای صوتی'}</span>
                </button>
                {activeWorld.isImmersiveWorldActive ? (
                  <button
                    onClick={() => handleSelectReadingWorld(null)}
                    className="flex flex-1 items-center justify-center gap-2 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-4 py-2.5 text-xs font-medium text-[var(--text-primary)] transition-transform active:scale-[0.98]"
                  >
                    <RotateCcw className="h-4 w-4 text-[var(--accent-gold)]" />
                    <span>بازگشت به حالت عادی</span>
                  </button>
                ) : (
                  <button
                    onClick={() => handleSelectReadingWorld('magical')}
                    className="flex flex-1 items-center justify-center gap-2 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-4 py-2.5 text-xs font-medium text-[var(--text-primary)] transition-transform active:scale-[0.98]"
                  >
                    <Sparkles className="h-4 w-4 text-[var(--accent-gold)]" />
                    <span>ورود به کتابخانه جادویی</span>
                  </button>
                )}
              </div>
            </div>

            {/* 4 Interactive World Cards */}
            <div className="space-y-2.5">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-bold">انتخاب دنیای مطالعه</h2>
                {state.readingWorld !== null && (
                  <button
                    onClick={() => handleSelectReadingWorld(null)}
                    className="text-xs font-semibold text-[var(--accent-gold)] hover:underline"
                  >
                    خروج از دنیای مطالعه
                  </button>
                )}
              </div>
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                {READING_WORLDS.map((w) => {
                  const preview = resolveWorldPreview(w.id, timePhase);
                  const env = preview.envTokens;
                  const isSelected = state.readingWorld === w.id;
                  return (
                    <button
                      key={w.id}
                      onClick={() => handleSelectReadingWorld(w.id)}
                      style={{
                        backgroundColor: env.bgSurface,
                        borderColor: isSelected ? env.accentGold : env.borderHairline,
                      }}
                      className={`overflow-hidden rounded-2xl border text-right transition-all duration-200 hover:scale-[1.01] active:scale-[0.97] ${
                        isSelected ? 'ring-1' : ''
                      }`}
                    >
                      <div className="relative h-24 w-full overflow-hidden">
                        <img
                          src={preview.heroImg}
                          alt={preview.heroAlt}
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover"
                        />
                        <div
                          className="absolute inset-0"
                          style={{
                            background: `linear-gradient(to top, ${env.bgSurface}e6, transparent)`,
                          }}
                        />
                        {isSelected && (
                          <CheckCircle2
                            className="absolute left-2 top-2 h-5 w-5 drop-shadow"
                            style={{ color: env.accentGold }}
                          />
                        )}
                      </div>
                      <div className="p-2.5">
                        <div className="truncate text-xs font-bold" style={{ color: env.textPrimary }}>
                          {w.titleFa}
                        </div>
                        <div className="mt-1.5 flex items-center gap-1.5">
                          <span
                            className="h-2.5 w-2.5 rounded-full border border-white/20"
                            style={{ backgroundColor: env.bgCanvas }}
                          />
                          <span
                            className="h-2.5 w-2.5 rounded-full border border-white/20"
                            style={{ backgroundColor: env.accentGold }}
                          />
                          <span
                            className="h-2.5 w-2.5 rounded-full border border-white/20"
                            style={{ backgroundColor: env.ambientGlow }}
                          />
                          <span className="mr-auto text-[10px]" style={{ color: env.textSecondary }}>
                            {w.badgeFa}
                          </span>
                        </div>
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="grid gap-4 md:grid-cols-2">
              {/* Playback, Master Volume & Sleep Timer */}
              <div className="app-card space-y-4 rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2 font-semibold">
                    <Volume2 className="h-4 w-4 text-[var(--accent-gold)]" />
                    <span>کنترل پخش و زمان‌سنج خواب</span>
                  </div>
                  {sleepTimerRemainingSeconds > 0 && (
                    <span className="tabular-nums text-xs font-bold text-[var(--accent-gold)]">
                      {formatClock(sleepTimerRemainingSeconds, state.persianDigits)}
                    </span>
                  )}
                </div>

                <div className="flex gap-2">
                  <button
                    onClick={() => setAmbientPlaying((prev) => !prev)}
                    className={`flex flex-1 items-center justify-center gap-2 rounded-xl py-2.5 text-xs font-semibold ${
                      ambientPlaying
                        ? 'border border-[var(--accent-gold)]/55 bg-[var(--bg-elevated)] text-[var(--accent-gold)]'
                        : 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                    }`}
                  >
                    {ambientPlaying ? <Pause className="h-4 w-4" /> : <Play className="h-4 w-4" />}
                    <span>{ambientPlaying ? 'توقف پخش' : 'شروع پخش'}</span>
                  </button>
                  <button
                    onClick={() => setState((p) => ({ ...p, ambientMuted: !p.ambientMuted }))}
                    className="flex flex-1 items-center justify-center gap-2 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] py-2.5 text-xs font-medium"
                  >
                    {state.ambientMuted ? (
                      <VolumeX className="h-4 w-4 text-[var(--accent-danger)]" />
                    ) : (
                      <Volume2 className="h-4 w-4 text-[var(--accent-gold)]" />
                    )}
                    <span>{state.ambientMuted ? 'صدادار کردن' : 'بی‌صدا'}</span>
                  </button>
                </div>

                <div>
                  <div className="mb-1 flex justify-between text-xs text-[var(--text-secondary)]">
                    <span>صدای اصلی</span>
                    <span className="tabular-nums text-[var(--accent-gold)]">
                      {n(Math.round(state.ambientMasterVolume * 100))}٪
                    </span>
                  </div>
                  <input
                    type="range"
                    min={0}
                    max={1}
                    step={0.01}
                    value={state.ambientMasterVolume}
                    onChange={(e) =>
                      setState((p) => ({ ...p, ambientMasterVolume: parseFloat(e.target.value) }))
                    }
                    className="w-full accent-[var(--accent-gold)]"
                  />
                </div>

                <div>
                  <div className="mb-2 text-xs text-[var(--text-secondary)]">زمان‌سنج خواب خودکار</div>
                  <div className="grid grid-cols-5 gap-1 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] p-1">
                    {[0, 15, 30, 45, 60].map((mins) => (
                      <button
                        key={mins}
                        onClick={() => handleSelectSleepTimer(mins)}
                        className={`rounded-lg py-1.5 text-[11px] font-medium transition-colors ${
                          sleepTimerMinutes === mins
                            ? 'bg-[var(--accent-gold)] font-semibold text-[var(--bg-canvas)]'
                            : 'text-[var(--text-secondary)]'
                        }`}
                      >
                        {mins === 0 ? 'خاموش' : `${n(mins)} د`}
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              {/* Expandable Environmental Personalization Settings */}
              <div className="app-card space-y-4 rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
                <button
                  onClick={() => setPersonalizationOpen((o) => !o)}
                  className="flex w-full items-center justify-between text-right"
                >
                  <div>
                    <div className="font-semibold">شخصی‌سازی جزئیات و جلوه‌های محیط</div>
                    <div className="text-xs text-[var(--text-secondary)]">
                      شدت حرکت:{' '}
                      {state.animationIntensity === 'off'
                        ? 'خاموش'
                        : state.animationIntensity === 'subtle'
                          ? 'ملایم'
                          : 'کامل'}
                    </div>
                  </div>
                  <ChevronLeft
                    className={`h-4 w-4 text-[var(--accent-gold)] transition-transform ${
                      personalizationOpen ? '-rotate-90' : 'rotate-180'
                    }`}
                  />
                </button>

                {personalizationOpen && (
                  <div className="space-y-3.5 border-t border-[var(--border-hairline)] pt-3">
                    <div>
                      <div className="mb-1.5 text-xs text-[var(--text-secondary)]">شدت انیمیشن‌های محیطی</div>
                      <div className="grid grid-cols-3 gap-1 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] p-1">
                        {(
                          [
                            ['off', 'خاموش'],
                            ['subtle', 'ملایم'],
                            ['full', 'کامل'],
                          ] as const
                        ).map(([level, label]) => (
                          <button
                            key={level}
                            onClick={() =>
                              setState((p) => ({
                                ...p,
                                animationIntensity: level,
                                worldAnimationsEnabled: level !== 'off',
                              }))
                            }
                            className={`rounded-lg py-1.5 text-xs font-medium transition-colors ${
                              state.animationIntensity === level
                                ? 'bg-[var(--accent-gold)] font-semibold text-[var(--bg-canvas)]'
                                : 'text-[var(--text-secondary)]'
                            }`}
                          >
                            {label}
                          </button>
                        ))}
                      </div>
                    </div>

                    <div className="flex items-center justify-between gap-3">
                      <div>
                        <div className="text-sm font-medium">نمایش ذرات و بارش محیطی</div>
                        <div className="text-xs text-[var(--text-secondary)]">ذرات طلایی، قطرات باران و ستارگان</div>
                      </div>
                      <button
                        disabled={state.animationIntensity === 'off'}
                        onClick={() => setState((p) => ({ ...p, particlesEnabled: !p.particlesEnabled }))}
                        className={`shrink-0 rounded-xl px-3.5 py-1.5 text-xs font-semibold disabled:opacity-40 ${
                          state.particlesEnabled
                            ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                            : 'border border-[var(--border-hairline)] bg-[var(--bg-elevated)] text-[var(--text-secondary)]'
                        }`}
                      >
                        {state.particlesEnabled ? 'فعال' : 'خاموش'}
                      </button>
                    </div>

                    <div className="flex items-center justify-between gap-3 border-t border-[var(--border-hairline)] pt-3">
                      <div>
                        <div className="text-sm font-medium">نورپردازی و هاله محیط</div>
                        <div className="text-xs text-[var(--text-secondary)]">سوسوی شمع، چراغ مطالعه و سحابی</div>
                      </div>
                      <button
                        onClick={() => setState((p) => ({ ...p, lightingEffectsEnabled: !p.lightingEffectsEnabled }))}
                        className={`shrink-0 rounded-xl px-3.5 py-1.5 text-xs font-semibold ${
                          state.lightingEffectsEnabled
                            ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                            : 'border border-[var(--border-hairline)] bg-[var(--bg-elevated)] text-[var(--text-secondary)]'
                        }`}
                      >
                        {state.lightingEffectsEnabled ? 'فعال' : 'خاموش'}
                      </button>
                    </div>

                    {state.readingWorld === 'rainy' && (
                      <div className="space-y-3 border-t border-[var(--border-hairline)] pt-3">
                        <div>
                          <div className="mb-1 flex justify-between text-xs text-[var(--text-secondary)]">
                            <span>شدت باران</span>
                            <span className="tabular-nums text-[var(--accent-gold)]">
                              {n(Math.round(state.rainIntensity * 100))}٪
                            </span>
                          </div>
                          <input
                            type="range"
                            min={0.25}
                            max={1}
                            step={0.05}
                            value={state.rainIntensity}
                            onChange={(e) =>
                              setState((p) => ({ ...p, rainIntensity: parseFloat(e.target.value) }))
                            }
                            className="w-full accent-[var(--accent-gold)]"
                          />
                        </div>
                        <div className="flex items-center justify-between gap-3">
                          <div>
                            <div className="text-sm font-medium">درخشش خفیف رعدوبرق دوردست</div>
                            <div className="text-xs text-[var(--text-secondary)]">به‌صورت پیش‌فرض غیرفعال است</div>
                          </div>
                          <button
                            disabled={state.animationIntensity === 'off'}
                            onClick={() =>
                              setState((p) => ({ ...p, rainLightningEnabled: !p.rainLightningEnabled }))
                            }
                            className={`shrink-0 rounded-xl px-3.5 py-1.5 text-xs font-semibold disabled:opacity-40 ${
                              state.rainLightningEnabled
                                ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                                : 'border border-[var(--border-hairline)] bg-[var(--bg-elevated)] text-[var(--text-secondary)]'
                            }`}
                          >
                            {state.rainLightningEnabled ? 'فعال' : 'خاموش'}
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                )}
              </div>
            </div>

            {/* Sound Mixer */}
            <div className="app-card space-y-4 rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
              <div className="flex items-center justify-between gap-3">
                <div>
                  <div className="font-semibold">میکسر صداهای محیطی آفلاین</div>
                  <div className="text-xs text-[var(--text-secondary)]">
                    فقط هنگام فشردن دکمه پخش اجرا می‌شود
                  </div>
                </div>
                <button
                  onClick={() => setShowAllSoundChannels((s) => !s)}
                  className="text-xs font-semibold text-[var(--accent-gold)]"
                >
                  {showAllSoundChannels ? 'صداهای این دنیا' : 'همه ۸ صدا'}
                </button>
              </div>

              <div className="grid gap-3 md:grid-cols-2">
                {(() => {
                  const primaryIds = activeWorld.defaultSoundscape.map((p) => p.soundId);
                  const visibleSounds = showAllSoundChannels
                    ? [
                        ...AMBIENT_SOUNDS.filter((s) => primaryIds.includes(s.id)),
                        ...AMBIENT_SOUNDS.filter((s) => !primaryIds.includes(s.id)),
                      ]
                    : AMBIENT_SOUNDS.filter((s) => primaryIds.includes(s.id));

                  return visibleSounds.map((sound) => {
                    const enabled = state.soundChannelEnabled[sound.id] ?? false;
                    const vol = state.soundChannelVolume[sound.id] ?? 0.25;
                    return (
                      <div
                        key={sound.id}
                        className="rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] p-3.5"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <div>
                            <div className="text-sm font-medium">{sound.titleFa}</div>
                            <div className="tabular-nums text-[11px] text-[var(--text-secondary)]">
                              {sound.descriptionFa} · {n(Math.round(vol * 100))}٪
                            </div>
                          </div>
                          <button
                            onClick={() =>
                              setState((p) => ({
                                ...p,
                                soundChannelEnabled: {
                                  ...p.soundChannelEnabled,
                                  [sound.id]: !enabled,
                                },
                              }))
                            }
                            className={`rounded-lg px-3 py-1 text-xs font-semibold ${
                              enabled
                                ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                                : 'border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--text-secondary)]'
                            }`}
                          >
                            {enabled ? 'روشن' : 'خاموش'}
                          </button>
                        </div>
                        <input
                          type="range"
                          min={0}
                          max={1}
                          step={0.01}
                          disabled={!enabled}
                          value={vol}
                          onChange={(e) => {
                            const nextVol = parseFloat(e.target.value);
                            setState((p) => ({
                              ...p,
                              soundChannelVolume: {
                                ...p.soundChannelVolume,
                                [sound.id]: nextVol,
                              },
                            }));
                          }}
                          className="mt-2.5 w-full accent-[var(--accent-gold)] disabled:opacity-40"
                        />
                      </div>
                    );
                  });
                })()}
              </div>
            </div>
          </section>
        )}

        {secondaryView === 'book_detail' && selectedBook && (
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <button
                onClick={() => setSecondaryView(null)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                aria-label="بازگشت"
              >
                <ChevronLeft className="h-5 w-5 rotate-180" />
              </button>
              <button
                onClick={() => setConfirmDeleteBook(selectedBook)}
                className="flex items-center gap-1 rounded-xl border border-[var(--border-hairline)] px-3 py-2 text-xs text-[var(--accent-danger)]"
              >
                <Trash2 className="h-4 w-4" />
                <span>حذف کتاب</span>
              </button>
            </div>

            <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-6">
              <div className="flex flex-col gap-5 sm:flex-row sm:items-center">
                <div className="book-cover h-40 w-28 shrink-0 overflow-hidden rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] flex items-center justify-center">
                  {selectedBook.coverDataUrl ? (
                    <img src={selectedBook.coverDataUrl} alt={selectedBook.title} className="h-full w-full object-cover" />
                  ) : (
                    <BookOpen className="h-8 w-8 text-[var(--accent-gold)]" />
                  )}
                </div>
                <div className="flex-1 space-y-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <h1 className="text-xl font-bold">{selectedBook.title}</h1>
                    {selectedBook.format === 'pdf' && (
                      <span className="rounded-md bg-[var(--accent-gold)] px-2 py-0.5 text-[11px] font-bold text-[var(--bg-canvas)]">
                        PDF
                      </span>
                    )}
                  </div>
                  <p className="text-sm text-[var(--text-secondary)]">{selectedBook.author || 'نویسنده ثبت نشده'}</p>
                  <div className="text-xs text-[var(--accent-gold)]">
                    {STATUS_LABELS[selectedBook.status]} {selectedBook.genre ? `· ${selectedBook.genre}` : ''}
                  </div>
                  {selectedBook.format === 'pdf' && selectedBook.pdfFileName && (
                    <div className="text-xs text-[var(--text-secondary)]">
                      {selectedBook.pdfFileName} · {formatBytesFa(selectedBook.pdfFileSizeBytes ?? 0, state.persianDigits)}
                    </div>
                  )}
                  <div className="pt-2">
                    <div className="h-2 w-full overflow-hidden rounded-full bg-[var(--bg-elevated)]">
                      <div
                        className="h-full bg-[var(--accent-gold)]"
                        style={{
                          width: `${
                            selectedBook.totalPages > 0
                              ? Math.min(100, Math.round((selectedBook.currentPage / selectedBook.totalPages) * 100))
                              : 0
                          }%`,
                        }}
                      />
                    </div>
                    <div className="tabular-nums mt-1.5 text-xs text-[var(--text-secondary)]">
                      صفحه {n(selectedBook.currentPage)} از {n(selectedBook.totalPages)}
                    </div>
                  </div>
                  <div className="flex flex-wrap gap-2 pt-2">
                    {selectedBook.format === 'pdf' && selectedBook.pdfStorageKey && (
                      <button
                        onClick={() => setSecondaryView('pdf_reader')}
                        className="inline-flex items-center gap-1.5 rounded-xl bg-[var(--accent-gold)] px-4 py-2 text-xs font-semibold text-[var(--bg-canvas)]"
                      >
                        <FileText className="h-4 w-4" />
                        <span>مطالعه آفلاین PDF</span>
                      </button>
                    )}
                    <button
                      onClick={() => {
                        setTimerBookId(selectedBook.id);
                        setSecondaryView(null);
                        setActiveTab('timer');
                      }}
                      className={`rounded-xl px-4 py-2 text-xs font-semibold ${
                        selectedBook.format === 'pdf'
                          ? 'border border-[var(--border-hairline)] bg-[var(--bg-elevated)] text-[var(--text-primary)]'
                          : 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                      }`}
                    >
                      ادامه مطالعه با تایمر
                    </button>
                    <button
                      onClick={() => {
                        setState((p) => ({
                          ...p,
                          books: p.books.map((b) =>
                            b.id === selectedBook.id
                              ? { ...b, status: b.status === 'completed' ? 'currently_reading' : 'completed' }
                              : b
                          ),
                        }));
                      }}
                      className="rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-4 py-2 text-xs"
                    >
                      {selectedBook.status === 'completed' ? 'شروع مجدد' : 'علامت تکمیل'}
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </section>
        )}

        {secondaryView === 'pdf_reader' && selectedBook && (
          <section className="space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-4 py-3">
              <div className="flex items-center gap-3 min-w-0">
                <button
                  onClick={() => handleClosePdfReader(selectedBook)}
                  className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)]"
                  aria-label="ذخیره و بازگشت"
                >
                  <ChevronLeft className="h-5 w-5 rotate-180" />
                </button>
                <div className="min-w-0">
                  <div className="truncate font-bold text-sm">{selectedBook.title}</div>
                  <div className="tabular-nums text-xs text-[var(--accent-gold)]">
                    صفحه {n(pdfReaderPage)} از {n(Math.max(1, selectedBook.totalPages))} (
                    {n(Math.min(100, Math.round((pdfReaderPage / Math.max(1, selectedBook.totalPages)) * 100)))}٪)
                  </div>
                </div>
              </div>
              <div className="flex items-center gap-2">
                <span className="tabular-nums text-xs text-[var(--text-secondary)]">
                  {formatClock(pdfReaderSeconds, state.persianDigits)}
                </span>
                <button
                  onClick={() => setPdfReaderPage((p) => Math.max(1, p - 1))}
                  disabled={pdfReaderPage <= 1}
                  className="rounded-lg border border-[var(--border-hairline)] px-2.5 py-1 text-xs disabled:opacity-40"
                >
                  قبل
                </button>
                <button
                  onClick={() => setPdfReaderPage((p) => Math.min(Math.max(1, selectedBook.totalPages), p + 1))}
                  disabled={pdfReaderPage >= Math.max(1, selectedBook.totalPages)}
                  className="rounded-lg bg-[var(--accent-gold)] px-2.5 py-1 text-xs font-semibold text-[var(--bg-canvas)] disabled:opacity-40"
                >
                  بعد
                </button>
              </div>
            </div>

            <div className="h-[72vh] overflow-hidden rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]">
              {pdfLoadError ? (
                <div className="flex h-full flex-col items-center justify-center gap-3 p-6 text-center">
                  <p className="text-sm text-[var(--accent-danger)]">{pdfLoadError}</p>
                  <button
                    onClick={() => handleClosePdfReader(selectedBook)}
                    className="rounded-xl bg-[var(--accent-gold)] px-4 py-2 text-xs font-semibold text-[var(--bg-canvas)]"
                  >
                    بازگشت به جزئیات کتاب
                  </button>
                </div>
              ) : pdfObjectUrl ? (
                <object
                  data={`${pdfObjectUrl}#page=${pdfReaderPage}`}
                  type="application/pdf"
                  className="h-full w-full"
                >
                  <iframe
                    src={`${pdfObjectUrl}#page=${pdfReaderPage}`}
                    title={selectedBook.title}
                    className="h-full w-full border-0"
                  />
                </object>
              ) : (
                <div className="flex h-full items-center justify-center text-sm text-[var(--text-secondary)]">
                  در حال آماده‌سازی سند PDF...
                </div>
              )}
            </div>
          </section>
        )}

        {/* PRIMARY TABS */}
        {!secondaryView && activeTab === 'home' && (
          <div className="space-y-6">
            {/* Hero Banner & Top Controls */}
            <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4 sm:p-5">
              <div
                onClick={() => setPageTurnTrigger((c) => c + 1)}
                style={{
                  borderColor: activeWorld.envTokens.borderHairline,
                  backgroundColor: activeWorld.envTokens.bgCanvas,
                }}
                className="relative h-40 w-full cursor-pointer overflow-hidden rounded-2xl border sm:h-48"
              >
                {!heroImgFailed && (
                  <img
                    key={activeWorld.heroImg}
                    src={activeWorld.heroImg}
                    alt={activeWorld.heroAlt}
                    referrerPolicy="no-referrer"
                    onError={() => setHeroImgFailed(true)}
                    className="h-full w-full object-cover transition-opacity duration-500"
                  />
                )}
                <HeroAtmosphereOverlay
                  worldId={state.readingWorld}
                  timePhase={timePhase}
                  animationIntensity={state.animationIntensity}
                  particlesEnabled={state.particlesEnabled}
                  lightingEffectsEnabled={state.lightingEffectsEnabled}
                  rainIntensity={state.rainIntensity}
                />
                <div
                  className="absolute inset-0"
                  style={{
                    background: activeWorld.isDarkSurface
                      ? `linear-gradient(to top, ${activeWorld.envTokens.bgCanvas}ea 0%, ${activeWorld.envTokens.bgCanvas}68 55%, rgba(0,0,0,0.16) 100%)`
                      : `linear-gradient(to top, ${activeWorld.envTokens.bgSurface}f0 0%, ${activeWorld.envTokens.bgSurface}78 55%, rgba(0,0,0,0.04) 100%)`,
                  }}
                />
                <div className="absolute inset-x-0 bottom-0 flex flex-wrap items-center justify-between gap-3 p-4">
                  <button
                    onClick={() => openTab('profile')}
                    className="flex items-center gap-3 text-right"
                  >
                    <div
                      className="flex h-12 w-12 items-center justify-center overflow-hidden rounded-full border"
                      style={{
                        borderColor: activeWorld.envTokens.accentGold,
                        backgroundColor: activeWorld.envTokens.bgSurface,
                      }}
                    >
                      {activeProfile?.avatarDataUrl ? (
                        <img
                          src={activeProfile.avatarDataUrl}
                          alt={activeProfile.displayName}
                          className="h-full w-full object-cover"
                        />
                      ) : (
                        <User className="h-5 w-5" style={{ color: activeWorld.envTokens.accentGold }} />
                      )}
                    </div>
                    <div>
                      <div className="text-lg font-bold" style={{ color: activeWorld.envTokens.textPrimary }}>
                        {activeProfile ? `سلام، ${activeProfile.displayName}` : 'سلام!'}
                      </div>
                      <div className="text-xs" style={{ color: activeWorld.envTokens.textSecondary }}>
                        {activeProfile ? todayJalali : 'به دنیای کتاب‌ها خوش آمدید'}
                      </div>
                    </div>
                  </button>

                  <div className="flex items-center gap-2">
                    <button
                      onClick={(e) => {
                        e.stopPropagation();
                        setSecondaryView('aurelius');
                      }}
                      style={{
                        borderColor: activeWorld.envTokens.borderHairline,
                        backgroundColor: activeWorld.isDarkSurface
                          ? `${activeWorld.envTokens.bgSurface}cc`
                          : `${activeWorld.envTokens.bgSurface}e6`,
                        color: activeWorld.envTokens.accentGold,
                      }}
                      className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl border backdrop-blur-sm"
                      aria-label="اورلیوس"
                      title="همراه مطالعه اورلیوس"
                    >
                      <Sparkles className="h-4 w-4" />
                    </button>
                    {!isThemeLocked && (
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          handleToggleTheme();
                        }}
                        style={{
                          borderColor: activeWorld.envTokens.borderHairline,
                          backgroundColor: activeWorld.isDarkSurface
                            ? `${activeWorld.envTokens.bgSurface}cc`
                            : `${activeWorld.envTokens.bgSurface}e6`,
                          color: activeWorld.envTokens.accentGold,
                        }}
                        className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl border backdrop-blur-sm"
                        aria-label="تغییر پوسته"
                      >
                        {state.theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
                      </button>
                    )}
                  </div>
                </div>
              </div>

              {/* Search trigger */}
              <button
                onClick={() => setSecondaryView('search')}
                className="mt-4 flex w-full items-center gap-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-4 py-3 text-right text-sm text-[var(--text-secondary)]"
              >
                <Search className="h-4 w-4" />
                <span>جستجو در کتاب‌ها، یادداشت‌ها و ...</span>
              </button>

              {/* Quick Actions */}
              <div className="mt-4 grid grid-cols-4 gap-2.5">
                {(
                  [
                    ['library', 'کتابخانه', Library],
                    ['timer', 'تایمر مطالعه', Clock],
                    ['notebook', 'دفترچه', Edit3],
                    ['profile', 'پروفایل', User],
                  ] as const
                ).map(([tab, label, Icon]) => (
                  <button
                    key={tab}
                    onClick={() => openTab(tab)}
                    className="flex flex-col items-center justify-center gap-1.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] py-3 text-xs font-medium hover:border-[var(--accent-gold)]/50"
                  >
                    <Icon className="h-5 w-5 text-[var(--accent-gold)]" />
                    <span className="truncate">{label}</span>
                  </button>
                ))}
              </div>
            </div>

            {profileBooks.length === 0 ? (
              <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-6 py-12 text-center">
                <OpenBookWindowArt className="mx-auto mb-4 h-44 w-52" />
                <h1 className="text-xl font-bold">هنوز کتابی اضافه نکرده‌اید</h1>
                <p className="mx-auto mt-2 max-w-md text-sm text-[var(--text-secondary)]">
                  اولین کتاب خود را به کتابخانه اضافه کنید تا مسیر مطالعه، آمار واقعی و دفترچه یادداشت شما شکل بگیرد.
                </p>
                <button
                  onClick={() => setShowAddBook(true)}
                  className="mt-6 inline-flex items-center gap-2 rounded-full bg-[var(--accent-gold)] px-6 py-3 text-sm font-semibold text-[var(--bg-canvas)]"
                >
                  <Plus className="h-4 w-4" />
                  <span>افزودن کتاب</span>
                </button>
              </div>
            ) : (
              <div className="grid gap-6 lg:grid-cols-3">
                <div className="space-y-6 lg:col-span-2">
                  {currentReadingBook && (
                    <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
                      <div className="flex flex-col gap-5 sm:flex-row sm:items-center">
                        <div className="book-cover h-40 w-28 shrink-0 overflow-hidden rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] flex items-center justify-center">
                          {currentReadingBook.coverDataUrl ? (
                            <img
                              src={currentReadingBook.coverDataUrl}
                              alt={currentReadingBook.title}
                              className="h-full w-full object-cover"
                            />
                          ) : (
                            <BookOpen className="h-8 w-8 text-[var(--accent-gold)]" />
                          )}
                        </div>
                        <div className="flex-1 space-y-2.5">
                          <h2 className="text-xl font-bold">{currentReadingBook.title}</h2>
                          <p className="text-sm text-[var(--text-secondary)]">{currentReadingBook.author}</p>
                          <div className="h-2 w-full overflow-hidden rounded-full bg-[var(--bg-elevated)]">
                            <div
                              className="h-full bg-[var(--accent-gold)]"
                              style={{
                                width: `${
                                  currentReadingBook.totalPages > 0
                                    ? Math.min(
                                        100,
                                        Math.round((currentReadingBook.currentPage / currentReadingBook.totalPages) * 100)
                                      )
                                    : 0
                                }%`,
                              }}
                            />
                          </div>
                          <div className="tabular-nums text-xs text-[var(--text-secondary)]">
                            صفحه {n(currentReadingBook.currentPage)} از {n(currentReadingBook.totalPages)}
                          </div>
                          <button
                            onClick={() => {
                              setTimerBookId(currentReadingBook.id);
                              openTab('timer');
                            }}
                            className="inline-flex items-center gap-2 rounded-full bg-[var(--accent-gold)] px-5 py-2 text-xs font-semibold text-[var(--bg-canvas)]"
                          >
                            <span>ادامه مطالعه</span>
                            <ChevronLeft className="h-4 w-4" />
                          </button>
                        </div>
                      </div>
                    </div>
                  )}

                  {/* Recently Added Books */}
                  <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
                    <div className="mb-3 flex items-center justify-between">
                      <h3 className="font-bold">کتاب‌های اخیر اضافه شده</h3>
                      <button onClick={() => openTab('library')} className="text-xs text-[var(--accent-gold)]">
                        مشاهده همه
                      </button>
                    </div>
                    <div className="grid grid-cols-3 gap-3 sm:grid-cols-4">
                      {profileBooks.slice(0, 4).map((b) => (
                        <button
                          key={b.id}
                          onClick={() => {
                            setSelectedBookId(b.id);
                            setSecondaryView('book_detail');
                          }}
                          className="text-right"
                        >
                          <div className="book-cover aspect-[2/3] overflow-hidden rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] flex items-center justify-center">
                            {b.coverDataUrl ? (
                              <img src={b.coverDataUrl} alt={b.title} className="h-full w-full object-cover" />
                            ) : (
                              <BookOpen className="h-6 w-6 text-[var(--accent-gold)]" />
                            )}
                          </div>
                          <div className="mt-1.5 truncate text-xs font-medium">{b.title}</div>
                        </button>
                      ))}
                    </div>
                  </div>
                </div>

                {/* Daily Summary & Recent Activity */}
                <div className="space-y-6">
                  <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
                    <h3 className="mb-4 font-bold">خلاصه امروز</h3>
                    <div className="grid grid-cols-3 gap-2 text-center">
                      <div>
                        <div className="tabular-nums text-lg font-bold text-[var(--accent-gold)]">{n(stats.pagesToday)}</div>
                        <div className="text-[11px] text-[var(--text-secondary)]">صفحه امروز</div>
                      </div>
                      <div>
                        <div className="tabular-nums text-lg font-bold text-[var(--accent-gold)]">
                          {formatDurationFa(stats.secondsToday, state.persianDigits)}
                        </div>
                        <div className="text-[11px] text-[var(--text-secondary)]">مدت مطالعه</div>
                      </div>
                      <div>
                        <div className="tabular-nums text-lg font-bold text-[var(--accent-gold)]">{n(stats.streakDays)} روز</div>
                        <div className="text-[11px] text-[var(--text-secondary)]">رشته مطالعه</div>
                      </div>
                    </div>
                  </div>

                  {profileDiary.length > 0 && (
                    <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
                      <h3 className="mb-3 font-bold">فعالیت‌های اخیر</h3>
                      <div className="space-y-2.5">
                        {profileDiary.slice(0, 4).map((entry) => (
                          <div key={entry.id} className="border-b border-[var(--border-hairline)] pb-2 last:border-b-0 last:pb-0">
                            <div className="text-xs font-medium">{entry.title}</div>
                          </div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        )}

        {!secondaryView && activeTab === 'library' && (
          <div className="space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2.5">
                <BookOpen className="h-5 w-5 text-[var(--accent-gold)]" />
                <h1 className="text-xl font-bold">کتابخانه</h1>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <button
                  onClick={() => setLibraryView((v) => (v === 'grid' ? 'list' : 'grid'))}
                  className="rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-3 py-2 text-xs text-[var(--text-secondary)]"
                >
                  {libraryView === 'grid' ? 'نمای فهرستی' : 'نمای شبکه‌ای'}
                </button>
                <button
                  onClick={() => setShowImportPdf(true)}
                  className="flex items-center gap-1.5 rounded-xl border border-[var(--accent-gold)]/60 bg-[var(--bg-surface)] px-3.5 py-2 text-xs font-semibold text-[var(--accent-gold)]"
                >
                  <FileText className="h-4 w-4" />
                  <span>وارد کردن PDF</span>
                </button>
                <button
                  onClick={() => setShowAddBook(true)}
                  className="flex items-center gap-1.5 rounded-xl bg-[var(--accent-gold)] px-4 py-2 text-xs font-semibold text-[var(--bg-canvas)]"
                >
                  <Plus className="h-4 w-4" />
                  <span>افزودن کتاب</span>
                </button>
              </div>
            </div>

            <div
              role="tablist"
              aria-label="فیلتر کتابخانه"
              className="grid grid-cols-5 gap-1 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-1"
            >
              {(
                [
                  ['all', 'همه', 'همه کتاب‌ها'],
                  ['reading', 'مطالعه', 'در حال مطالعه'],
                  ['completed', 'تمام‌شده', 'کتاب‌های تمام‌شده'],
                  ['pdf', 'PDF', 'کتاب‌های پی‌دی‌اف'],
                  ['favorites', 'علاقه', 'علاقه‌مندی‌ها'],
                ] as const
              ).map(([key, label, fullLabel]) => {
                const isSelected = libraryFilter === key;
                return (
                  <button
                    key={key}
                    role="tab"
                    aria-selected={isSelected}
                    aria-label={fullLabel}
                    title={fullLabel}
                    onClick={() => setLibraryFilter(key)}
                    className={`flex h-10 items-center justify-center truncate rounded-lg px-1 text-[11px] sm:text-xs font-medium transition-colors ${
                      isSelected
                        ? 'bg-[var(--accent-gold)] font-semibold text-[var(--bg-canvas)]'
                        : 'text-[var(--text-primary)] hover:bg-[var(--bg-elevated)]/70'
                    }`}
                  >
                    <span className="truncate">{label}</span>
                  </button>
                );
              })}
            </div>

            {filteredBooks.length === 0 ? (
              <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-6 py-12 text-center">
                <EmptyShelfArmchairArt className="mx-auto mb-4 h-44 w-52" />
                <h2 className="text-lg font-bold">کتابخانه شما خالی است</h2>
                <p className="mt-1.5 text-sm text-[var(--text-secondary)]">برای شروع، اولین کتاب خود را اضافه کنید یا فایل PDF وارد کنید</p>
                <div className="mt-5 flex flex-wrap justify-center gap-2.5">
                  <button
                    onClick={() => setShowAddBook(true)}
                    className="inline-flex items-center gap-2 rounded-full bg-[var(--accent-gold)] px-6 py-2.5 text-sm font-semibold text-[var(--bg-canvas)]"
                  >
                    <Plus className="h-4 w-4" />
                    <span>افزودن کتاب</span>
                  </button>
                  <button
                    onClick={() => setShowImportPdf(true)}
                    className="inline-flex items-center gap-2 rounded-full border border-[var(--accent-gold)] px-5 py-2.5 text-sm font-semibold text-[var(--accent-gold)]"
                  >
                    <FileText className="h-4 w-4" />
                    <span>وارد کردن PDF</span>
                  </button>
                </div>
              </div>
            ) : libraryView === 'grid' ? (
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-5">
                {filteredBooks.map((b) => (
                  <button
                    key={b.id}
                    onClick={() => {
                      setSelectedBookId(b.id);
                      setSecondaryView('book_detail');
                    }}
                    className="app-card relative rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-3 text-right hover:border-[var(--accent-gold)]/50"
                  >
                    <div className="book-cover relative aspect-[2/3] overflow-hidden rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] flex items-center justify-center">
                      {b.coverDataUrl ? (
                        <img src={b.coverDataUrl} alt={b.title} className="h-full w-full object-cover" />
                      ) : (
                        <BookOpen className="h-7 w-7 text-[var(--accent-gold)]" />
                      )}
                      {b.format === 'pdf' && (
                        <span className="absolute left-2 top-2 rounded-md bg-[var(--accent-gold)] px-1.5 py-0.5 text-[10px] font-bold text-[var(--bg-canvas)]">
                          PDF
                        </span>
                      )}
                    </div>
                    <div className="mt-2 truncate text-sm font-semibold">{b.title}</div>
                    <div className="truncate text-xs text-[var(--text-secondary)]">{b.author || 'بدون نویسنده'}</div>
                  </button>
                ))}
              </div>
            ) : (
              <div className="space-y-3">
                {filteredBooks.map((b) => (
                  <button
                    key={b.id}
                    onClick={() => {
                      setSelectedBookId(b.id);
                      setSecondaryView('book_detail');
                    }}
                    className="flex w-full items-center justify-between rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4 text-right"
                  >
                    <div>
                      <div className="flex items-center gap-2 font-semibold">
                        <span>{b.title}</span>
                        {b.format === 'pdf' && (
                          <span className="rounded bg-[var(--accent-gold)]/20 px-1.5 py-0.5 text-[10px] font-bold text-[var(--accent-gold)]">
                            PDF
                          </span>
                        )}
                      </div>
                      <div className="text-xs text-[var(--text-secondary)]">{b.author || 'بدون نویسنده'}</div>
                    </div>
                    <span className="text-xs text-[var(--accent-gold)]">{STATUS_LABELS[b.status]}</span>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}

        {!secondaryView && activeTab === 'timer' && (
          <div className="mx-auto max-w-lg space-y-6 py-2 text-center">
            <div>
              <h1 className="text-xl font-bold">تایمر مطالعه</h1>
              <button
                onClick={() => setSecondaryView('reading_room')}
                className="mt-1 inline-flex items-center gap-1.5 text-xs font-medium text-[var(--accent-gold)] hover:underline"
              >
                <Volume2 className="h-3.5 w-3.5" />
                <span>
                  {activeWorld.isImmersiveWorldActive
                    ? `فضای فعال: ${activeWorld.titleFa} · ${activeWorld.effectiveTimeLabelFa}`
                    : `حالت عادی · ${activeWorld.badgeFa}`}
                </span>
              </button>
            </div>

            <div className="relative mx-auto flex h-64 w-64 items-center justify-center">
              <div
                aria-hidden="true"
                className="pointer-events-none absolute inset-0 rounded-full blur-xl transition-colors duration-500"
                style={{ backgroundColor: 'var(--world-glow)' }}
              />
              <div className="relative flex h-60 w-60 flex-col items-center justify-center rounded-full border-4 border-[var(--accent-gold)] bg-[var(--bg-surface)]">
                <BookOpen className="mb-2 h-7 w-7 text-[var(--accent-gold)]" />
                <div className="tabular-nums text-4xl font-bold tracking-wider">
                  {formatClock(timerSeconds, state.persianDigits)}
                </div>
                <div className="mt-1 text-xs text-[var(--text-secondary)]">
                  {pomodoroMode ? 'حالت پومودورو (۲۵ دقیقه)' : 'دقیقه : ثانیه'}
                </div>
              </div>
            </div>

            <div className="flex items-center justify-center gap-6">
              <button
                onClick={() => {
                  setTimerRunning(false);
                  setTimerSeconds(0);
                }}
                className="flex h-12 w-12 items-center justify-center rounded-full border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                aria-label="بازنشانی"
              >
                <RotateCcw className="h-5 w-5" />
              </button>

              <button
                onClick={() => setTimerRunning((r) => !r)}
                className="flex h-16 w-16 items-center justify-center rounded-full bg-[var(--accent-gold)] text-[var(--bg-canvas)]"
                aria-label={timerRunning ? 'توقف موقت' : 'شروع'}
              >
                {timerRunning ? <Pause className="h-7 w-7" /> : <Play className="h-7 w-7" />}
              </button>

              <button
                onClick={() => {
                  setTimerRunning(false);
                  if (timerSeconds > 0) setPendingSessionConfirm(true);
                }}
                className="flex h-12 w-12 items-center justify-center rounded-full border border-[var(--border-hairline)] bg-[var(--bg-surface)]"
                aria-label="پایان و ثبت"
              >
                <Square className="h-5 w-5" />
              </button>
            </div>

            <div className="inline-flex items-center gap-3 rounded-full border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-5 py-2.5 text-xs">
              <span>حالت پومودورو</span>
              <button
                onClick={() => setPomodoroMode((m) => !m)}
                className={`rounded-full px-3 py-1 font-semibold ${
                  pomodoroMode ? 'bg-[var(--accent-gold)] text-[var(--bg-canvas)]' : 'bg-[var(--bg-elevated)] text-[var(--text-secondary)]'
                }`}
              >
                {pomodoroMode ? 'روشن' : 'خاموش'}
              </button>
            </div>

            <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 text-right">
              <div className="font-semibold">جلسه مطالعه جدید</div>
              <p className="mt-1 text-xs text-[var(--text-secondary)]">
                شروع کنید و لذت ببرید! پس از اتمام تایمر، اطلاعات جلسه با تایید شما ذخیره می‌شود.
              </p>
              {profileBooks.length > 0 && (
                <select
                  value={timerBookId}
                  onChange={(e) => setTimerBookId(e.target.value)}
                  className="mt-3 w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2 text-xs outline-none"
                >
                  <option value="">مطالعه آزاد (بدون کتاب)</option>
                  {profileBooks.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.title}
                    </option>
                  ))}
                </select>
              )}
            </div>
          </div>
        )}

        {!secondaryView && activeTab === 'notebook' && (
          <div className="space-y-5">
            <div className="flex items-center justify-between">
              <h1 className="text-xl font-bold">دفترچه</h1>
              <button
                onClick={() => setShowCreateNote(true)}
                className="flex items-center gap-1.5 rounded-xl bg-[var(--accent-gold)] px-4 py-2 text-xs font-semibold text-[var(--bg-canvas)]"
              >
                <Plus className="h-4 w-4" />
                <span>ثبت یادداشت</span>
              </button>
            </div>

            <div
              role="tablist"
              aria-label="فیلتر دفترچه"
              className="grid grid-cols-5 gap-1 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-1"
            >
              {(
                [
                  ['all', 'همه', 'همه یادداشت‌ها'],
                  ['personal_note', 'یادداشت', 'یادداشت شخصی'],
                  ['favorite_quotation', 'نقل‌قول', 'نقل‌قول محبوب'],
                  ['idea_reflection', 'ایده', 'ایده و برداشت'],
                  ['review', 'نقد', 'نقد و بررسی'],
                ] as const
              ).map(([key, label, fullLabel]) => {
                const isSelected = noteFilter === key;
                return (
                  <button
                    key={key}
                    role="tab"
                    aria-selected={isSelected}
                    aria-label={fullLabel}
                    title={fullLabel}
                    onClick={() => setNoteFilter(key)}
                    className={`flex h-10 items-center justify-center truncate rounded-lg px-1 text-[11px] sm:text-xs font-medium transition-colors ${
                      isSelected
                        ? 'bg-[var(--accent-gold)] font-semibold text-[var(--bg-canvas)]'
                        : 'text-[var(--text-primary)] hover:bg-[var(--bg-elevated)]/70'
                    }`}
                  >
                    <span className="truncate">{label}</span>
                  </button>
                );
              })}
            </div>

            {filteredNotes.length === 0 ? (
              <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-6 py-12 text-center">
                <QuillAndInkArt className="mx-auto mb-4 h-44 w-52" />
                <h2 className="text-lg font-bold">دفترچه شما خالی است</h2>
                <p className="mt-1.5 text-sm text-[var(--text-secondary)]">اولین یادداشت یا نقل‌قول خود را ثبت کنید</p>
                <button
                  onClick={() => setShowCreateNote(true)}
                  className="mt-5 inline-flex items-center gap-2 rounded-full bg-[var(--accent-gold)] px-6 py-2.5 text-sm font-semibold text-[var(--bg-canvas)]"
                >
                  <Plus className="h-4 w-4" />
                  <span>ثبت یادداشت</span>
                </button>
              </div>
            ) : (
              <div className="grid gap-3 md:grid-cols-2">
                {filteredNotes.map((note) => (
                  <div key={note.id} className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-semibold text-[var(--accent-gold)]">{NOTE_TYPE_LABELS[note.type]}</span>
                      <button
                        onClick={() =>
                          setState((p) => ({
                            ...p,
                            notes: p.notes.map((x) => (x.id === note.id ? { ...x, isTrashed: true } : x)),
                          }))
                        }
                        className="text-[var(--text-secondary)] hover:text-[var(--accent-danger)]"
                        aria-label="حذف یادداشت"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                    <p className="mt-2 text-sm leading-7">{note.content}</p>
                    {(note.bookTitle || note.authorName) && (
                      <div className="mt-2 text-xs text-[var(--text-secondary)]">
                        {[note.bookTitle, note.authorName].filter(Boolean).join(' · ')}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {!secondaryView && activeTab === 'profile' && (
          <div className={profileStyle === 'modern' ? 'space-y-4' : 'space-y-6'}>
            <div className="flex items-center justify-between">
              <h1 className="text-xl font-bold">پروفایل</h1>
              <button
                onClick={() => setShowCreateProfile(true)}
                className={`flex items-center gap-1.5 border border-[var(--border-hairline)] px-3.5 py-2 text-xs font-medium text-[var(--accent-gold)] ${
                  profileStyle === 'modern'
                    ? 'rounded-lg bg-[var(--bg-surface)]'
                    : 'rounded-xl bg-[var(--bg-surface)]'
                }`}
              >
                <UserPlus className="h-4 w-4" />
                <span>پروفایل جدید</span>
              </button>
            </div>

            {profileStyle === 'modern' ? (
              <>
                {/* Modern / Minimal Profile Presentation */}
                <div className="rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5">
                  <div className="flex items-center justify-between gap-4">
                    <div className="flex items-center gap-3.5">
                      <div className="flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-full border border-[var(--border-hairline)] bg-[var(--bg-elevated)]">
                        {activeProfile?.avatarDataUrl ? (
                          <img
                            src={activeProfile.avatarDataUrl}
                            alt={activeProfile.displayName}
                            className="h-full w-full object-cover"
                          />
                        ) : (
                          <User className="h-7 w-7 text-[var(--accent-gold)]" />
                        )}
                      </div>
                      <div className="text-right">
                        <h2 className="text-lg font-bold text-[var(--text-primary)]">
                          {activeProfile?.displayName || 'کاربر عزیز'}
                        </h2>
                        <p className="mt-0.5 text-xs text-[var(--text-secondary)]">
                          {activeProfile?.nickname || 'کتابخانه شخصی شما'}
                        </p>
                        {activeProfile && (
                          <div className="mt-1 text-[11px] font-medium text-[var(--accent-gold)]">
                            مدرن (مینیمال)
                          </div>
                        )}
                      </div>
                    </div>

                    {activeProfile && (
                      <button
                        onClick={() => setEditingProfile(activeProfile)}
                        className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-[var(--border-hairline)] text-[var(--text-primary)] hover:border-[var(--accent-gold)]"
                        aria-label="ویرایش پروفایل"
                      >
                        <Edit3 className="h-4 w-4" />
                      </button>
                    )}
                  </div>

                  <div className="mt-4 border-t border-[var(--border-hairline)] pt-3">
                    {!activeProfile ? (
                      <button
                        onClick={() => setShowCreateProfile(true)}
                        className="w-full rounded-lg bg-[var(--accent-gold)] py-2 text-xs font-semibold text-[var(--bg-canvas)]"
                      >
                        ساخت پروفایل شخصی
                      </button>
                    ) : (
                      <div className="flex items-center justify-between text-xs">
                        <button
                          onClick={() => setEditingProfile(activeProfile)}
                          className="font-medium text-[var(--accent-gold)] hover:underline"
                        >
                          ویرایش پروفایل و عکس
                        </button>
                        <button
                          onClick={() => setConfirmDeleteProfile(activeProfile)}
                          className="font-medium text-[var(--accent-danger)] hover:underline"
                        >
                          حذف پروفایل
                        </button>
                      </div>
                    )}
                  </div>
                </div>

                {/* Modern Minimal Stat Strip */}
                <div className="grid grid-cols-3 divide-x divide-x-reverse divide-[var(--border-hairline)] rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] py-3.5 text-center">
                  <div className="px-2">
                    <div className="tabular-nums text-lg font-bold text-[var(--text-primary)]">{n(stats.totalBooks)}</div>
                    <div className="mt-0.5 text-[11px] text-[var(--text-secondary)]">کتاب‌ها</div>
                  </div>
                  <div className="px-2">
                    <div className="tabular-nums text-lg font-bold text-[var(--text-primary)]">
                      {n(stats.unlockedKeys.length)}
                    </div>
                    <div className="mt-0.5 text-[11px] text-[var(--text-secondary)]">دستاوردها</div>
                  </div>
                  <div className="px-2">
                    <div className="tabular-nums text-lg font-bold text-[var(--text-primary)]">{n(stats.totalPages)}</div>
                    <div className="mt-0.5 text-[11px] text-[var(--text-secondary)]">صفحات</div>
                  </div>
                </div>

                {state.profiles.length > 0 && (
                  <div className="space-y-2">
                    <div className="px-1 text-xs font-medium text-[var(--text-secondary)]">پروفایل‌های ذخیره‌شده</div>
                    <div className="divide-y divide-[var(--border-hairline)] overflow-hidden rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]">
                      {state.profiles.map((prof) => {
                        const isCurrent = prof.id === activeProfile?.id;
                        return (
                          <div
                            key={prof.id}
                            className="flex items-center justify-between px-4 py-3 transition-colors hover:bg-[var(--bg-elevated)]/60"
                          >
                            <button
                              onClick={() => setState((p) => ({ ...p, activeProfileId: prof.id }))}
                              className="flex flex-1 items-center gap-3 text-right"
                            >
                              <span className="flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-full border border-[var(--border-hairline)] bg-[var(--bg-elevated)]">
                                {prof.avatarDataUrl ? (
                                  <img src={prof.avatarDataUrl} alt="" className="h-full w-full object-cover" />
                                ) : (
                                  <User className="h-4 w-4 text-[var(--accent-gold)]" />
                                )}
                              </span>
                              <div>
                                <div className="text-sm font-medium text-[var(--text-primary)]">{prof.displayName}</div>
                                <div className="text-[11px] text-[var(--text-secondary)]">
                                  {prof.nickname
                                    ? `${prof.nickname} · ${prof.style === 'modern' ? 'مدرن (مینیمال)' : 'جادویی (جلد چرمی)'}`
                                    : prof.style === 'modern'
                                      ? 'مدرن (مینیمال)'
                                      : 'جادویی (جلد چرمی)'}
                                </div>
                              </div>
                            </button>
                            <div className="flex items-center gap-2">
                              {isCurrent && (
                                <span className="inline-flex items-center gap-1.5 text-xs font-medium text-[var(--accent-gold)]">
                                  <span className="h-1.5 w-1.5 rounded-full bg-[var(--accent-gold)]" />
                                  فعال
                                </span>
                              )}
                              <button
                                onClick={() => setEditingProfile(prof)}
                                className="p-1.5 text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                                aria-label="ویرایش پروفایل"
                              >
                                <Edit3 className="h-4 w-4" />
                              </button>
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}

                <div className="divide-y divide-[var(--border-hairline)] overflow-hidden rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)]">
                  {(
                    [
                      ['goals', 'اهداف، چالش‌ها و دستاوردها', Target],
                      ['stats', 'آمار و تحلیل‌های مطالعه', BarChart3],
                      ['aurelius', 'اورلیوس (همراه مطالعه آفلاین)', Sparkles],
                      ['reading_room', 'اتاق مطالعه و فضای صوتی', Volume2],
                      ['settings', 'تنظیمات و پشتیبان‌گیری', Settings],
                    ] as const
                  ).map(([view, label, Icon]) => (
                    <button
                      key={view}
                      onClick={() => setSecondaryView(view)}
                      className="flex w-full items-center justify-between px-4 py-3.5 text-right transition-colors hover:bg-[var(--bg-elevated)]/60"
                    >
                      <div className="flex items-center gap-3">
                        <Icon className="h-[18px] w-[18px] text-[var(--accent-gold)]" />
                        <span className="text-sm font-medium">{label}</span>
                      </div>
                      <ChevronLeft className="h-4 w-4 text-[var(--text-secondary)]" />
                    </button>
                  ))}
                </div>
              </>
            ) : (
              <>
                {/* Magical / Leather-bound Profile Presentation */}
                <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-6 text-center">
                  <div className="profile-avatar-ring mx-auto flex h-20 w-20 items-center justify-center overflow-hidden rounded-full border-2 border-[var(--accent-gold)] bg-[var(--bg-elevated)]">
                    {activeProfile?.avatarDataUrl ? (
                      <img
                        src={activeProfile.avatarDataUrl}
                        alt={activeProfile.displayName}
                        className="h-full w-full object-cover"
                      />
                    ) : (
                      <User className="h-9 w-9 text-[var(--accent-gold)]" />
                    )}
                  </div>
                  <h2 className="mt-3 text-lg font-bold">{activeProfile?.displayName || 'کاربر عزیز'}</h2>
                  <p className="mt-1 text-xs text-[var(--text-secondary)]">
                    {activeProfile?.nickname || 'به کتابخانه شخصی خود خوش آمدید'}
                  </p>
                  {activeProfile && (
                    <div className="mt-2 inline-flex items-center gap-1.5 rounded-xl border border-[var(--accent-gold)]/45 bg-[var(--bg-elevated)] px-2.5 py-1 text-[11px] font-medium text-[var(--accent-gold)]">
                      <BookOpen className="h-3.5 w-3.5" />
                      <span>نمای جادویی (جلد چرمی)</span>
                    </div>
                  )}
                  {!activeProfile ? (
                    <button
                      onClick={() => setShowCreateProfile(true)}
                      className="mt-4 rounded-full border border-[var(--accent-gold)] px-5 py-2 text-xs font-semibold text-[var(--accent-gold)]"
                    >
                      ساخت اولین پروفایل
                    </button>
                  ) : (
                    <div className="mt-3 flex justify-center gap-2">
                      <button
                        onClick={() => setEditingProfile(activeProfile)}
                        className="rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3.5 py-1.5 text-xs font-medium text-[var(--accent-gold)]"
                      >
                        ویرایش پروفایل و عکس
                      </button>
                      <button
                        onClick={() => setConfirmDeleteProfile(activeProfile)}
                        className="rounded-xl border border-[var(--border-hairline)] px-3.5 py-1.5 text-xs font-medium text-[var(--accent-danger)]"
                      >
                        حذف پروفایل
                      </button>
                    </div>
                  )}

                  <div className="mt-5 grid grid-cols-3 gap-3">
                    <div className="rounded-xl border border-[var(--border-magical)] bg-[var(--bg-elevated)] py-3">
                      <BookOpen className="mx-auto mb-1 h-4 w-4 text-[var(--accent-gold)]" />
                      <div className="tabular-nums text-base font-bold text-[var(--accent-gold)]">{n(stats.totalBooks)}</div>
                      <div className="text-[11px] text-[var(--text-secondary)]">کتاب‌ها</div>
                    </div>
                    <div className="rounded-xl border border-[var(--border-magical)] bg-[var(--bg-elevated)] py-3">
                      <Award className="mx-auto mb-1 h-4 w-4 text-[var(--accent-gold)]" />
                      <div className="tabular-nums text-base font-bold text-[var(--accent-gold)]">
                        {n(stats.unlockedKeys.length)}
                      </div>
                      <div className="text-[11px] text-[var(--text-secondary)]">دستاوردها</div>
                    </div>
                    <div className="rounded-xl border border-[var(--border-magical)] bg-[var(--bg-elevated)] py-3">
                      <FileText className="mx-auto mb-1 h-4 w-4 text-[var(--accent-gold)]" />
                      <div className="tabular-nums text-base font-bold text-[var(--accent-gold)]">{n(stats.totalPages)}</div>
                      <div className="text-[11px] text-[var(--text-secondary)]">صفحات</div>
                    </div>
                  </div>
                </div>

                {state.profiles.length > 0 && (
                  <div className="app-card rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4">
                    <div className="mb-2 text-xs font-semibold text-[var(--text-secondary)]">پروفایل‌های ذخیره‌شده (ایزوله)</div>
                    <div className="flex flex-wrap gap-2">
                      {state.profiles.map((prof) => (
                        <button
                          key={prof.id}
                          onClick={() => setState((p) => ({ ...p, activeProfileId: prof.id }))}
                          className={`flex items-center gap-2 rounded-xl border px-3 py-1.5 text-xs font-medium ${
                            prof.id === activeProfile?.id
                              ? 'border-[var(--accent-gold)] bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                              : 'border-[var(--border-hairline)] bg-[var(--bg-elevated)]'
                          }`}
                        >
                          <span className="flex h-5 w-5 items-center justify-center overflow-hidden rounded-full bg-black/20">
                            {prof.avatarDataUrl ? (
                              <img src={prof.avatarDataUrl} alt="" className="h-full w-full object-cover" />
                            ) : (
                              <User className="h-3 w-3" />
                            )}
                          </span>
                          <span>{prof.displayName}</span>
                          <span className="text-[10px] opacity-80">
                            ({prof.style === 'modern' ? 'مدرن' : 'جادویی'})
                          </span>
                        </button>
                      ))}
                    </div>
                  </div>
                )}

                <div className="grid gap-3 md:grid-cols-2">
                  {(
                    [
                      ['goals', 'اهداف، چالش‌ها و دستاوردها', Target],
                      ['stats', 'آمار و تحلیل‌های مطالعه', BarChart3],
                      ['aurelius', 'اورلیوس (همراه مطالعه آفلاین)', Sparkles],
                      ['reading_room', 'اتاق مطالعه و فضای صوتی', Volume2],
                      ['settings', 'تنظیمات و پشتیبان‌گیری', Settings],
                    ] as const
                  ).map(([view, label, Icon]) => (
                    <button
                      key={view}
                      onClick={() => setSecondaryView(view)}
                      className="app-card flex items-center justify-between rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-4 text-right hover:border-[var(--accent-gold)]/50"
                    >
                      <div className="flex items-center gap-3">
                        <Icon className="h-5 w-5 text-[var(--accent-gold)]" />
                        <span className="text-sm font-medium">{label}</span>
                      </div>
                      <ChevronLeft className="h-4 w-4 text-[var(--text-secondary)]" />
                    </button>
                  ))}
                </div>
              </>
            )}
          </div>
        )}
      </main>

      {/* Mobile Fixed 5-Tab Bottom Navigation Bar */}
      <nav className="fixed bottom-0 left-0 right-0 z-40 border-t border-[var(--border-hairline)] bg-[var(--bg-surface)]/95 backdrop-blur-md md:hidden">
        <div className="grid h-16 grid-cols-5 items-center">
          {(
            [
              ['home', 'خانه', Home],
              ['library', 'کتابخانه', Library],
              ['timer', 'مطالعه', BookOpen],
              ['notebook', 'دفترچه', Edit3],
              ['profile', 'پروفایل', User],
            ] as const
          ).map(([tab, label, Icon]) => {
            const active = activeTab === tab && !secondaryView;
            return (
              <button
                key={tab}
                onClick={() => openTab(tab)}
                className={`flex min-h-[44px] flex-col items-center justify-center gap-0.5 text-[11px] font-medium ${
                  active ? 'text-[var(--accent-gold)]' : 'text-[var(--text-secondary)]'
                }`}
              >
                <Icon className="h-5 w-5" />
                <span>{label}</span>
              </button>
            );
          })}
        </div>
      </nav>

      {/* Session Confirmation Modal */}
      {pendingSessionConfirm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <form
            onSubmit={handleConfirmSession}
            className="w-full max-w-md rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 shadow-xl"
          >
            <div className="mb-3 flex items-center gap-2 text-lg font-bold">
              <CheckCircle2 className="h-5 w-5 text-[var(--accent-gold)]" />
              <span>تایید و ثبت جلسه مطالعه</span>
            </div>
            <p className="mb-4 text-xs text-[var(--text-secondary)]">
              مدت زمان ثبت‌شده: {formatClock(timerSeconds, state.persianDigits)}
            </p>
            <div className="space-y-3 text-sm">
              <input
                type="number"
                min={0}
                value={sessionPagesInput}
                onChange={(e) => setSessionPagesInput(e.target.value)}
                placeholder="تعداد صفحات خوانده‌شده"
                className="tabular-nums w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 outline-none"
              />
              <textarea
                rows={2}
                value={sessionNoteInput}
                onChange={(e) => setSessionNoteInput(e.target.value)}
                placeholder="یادداشت کوتاه جلسه (اختیاری)"
                className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 outline-none"
              />
            </div>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setPendingSessionConfirm(false)}
                className="rounded-xl px-4 py-2 text-sm text-[var(--text-secondary)]"
              >
                لغو
              </button>
              <button
                type="submit"
                className="rounded-xl bg-[var(--accent-gold)] px-5 py-2 text-sm font-semibold text-[var(--bg-canvas)]"
              >
                ثبت نهایی
              </button>
            </div>
          </form>
        </div>
      )}

      {showAddBook && <AddBookModal onClose={() => setShowAddBook(false)} onSave={handleAddBook} />}
      {showImportPdf && (
        <ImportPdfModal
          persianDigits={state.persianDigits}
          existingPdfHashes={profileBooks.map((b) => b.pdfHash).filter(Boolean) as string[]}
          onClose={() => setShowImportPdf(false)}
          onImport={handleImportPdfBook}
        />
      )}
      {showCreateNote && <CreateNoteModal onClose={() => setShowCreateNote(false)} onSave={handleSaveNote} />}
      {showCreateProfile && (
        <CreateProfileModal
          mode="create"
          existingNames={state.profiles.map((p) => p.displayName)}
          onClose={() => setShowCreateProfile(false)}
          onSave={handleCreateProfile}
        />
      )}
      {editingProfile && (
        <CreateProfileModal
          mode="edit"
          initialProfile={editingProfile}
          existingNames={state.profiles.map((p) => p.displayName)}
          onClose={() => setEditingProfile(null)}
          onSave={(name, nick, style, avatar) =>
            handleUpdateProfile(editingProfile.id, name, nick, style, avatar)
          }
        />
      )}
      {confirmDeleteProfile && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-md rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 shadow-xl">
            <h3 className="text-lg font-bold text-[var(--text-primary)]">حذف پروفایل</h3>
            <p className="mt-2 text-sm leading-6 text-[var(--text-secondary)]">
              با حذف پروفایل «{confirmDeleteProfile.displayName}»، تمام کتاب‌ها، فایل‌های PDF واردشده، یادداشت‌ها و جلسات مطالعه مربوط به این پروفایل حذف خواهند شد. آیا مطمئن هستید؟
            </p>
            <div className="mt-5 flex justify-end gap-2">
              <button
                onClick={() => setConfirmDeleteProfile(null)}
                className="rounded-xl px-4 py-2 text-sm text-[var(--text-secondary)]"
              >
                انصراف
              </button>
              <button
                onClick={() => handleDeleteProfileConfirmed(confirmDeleteProfile)}
                className="rounded-xl bg-[var(--accent-danger)] px-4 py-2 text-sm font-semibold text-white"
              >
                حذف پروفایل
              </button>
            </div>
          </div>
        </div>
      )}
      {confirmDeleteBook && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-md rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 shadow-xl">
            <h3 className="text-lg font-bold text-[var(--text-primary)]">حذف کتاب از کتابخانه</h3>
            <p className="mt-2 text-sm leading-6 text-[var(--text-secondary)]">
              {confirmDeleteBook.format === 'pdf'
                ? `آیا از حذف «${confirmDeleteBook.title}» مطمئن هستید؟ تنها نسخه داخلی ذخیره شده در برنامه حذف می‌شود و فایل اصلی در دستگاه شما باقی می‌ماند.`
                : `آیا از حذف «${confirmDeleteBook.title}» از کتابخانه مطمئن هستید؟`}
            </p>
            <div className="mt-5 flex justify-end gap-2">
              <button
                onClick={() => setConfirmDeleteBook(null)}
                className="rounded-xl px-4 py-2 text-sm text-[var(--text-secondary)]"
              >
                انصراف
              </button>
              <button
                onClick={() => handleDeleteBookConfirmed(confirmDeleteBook)}
                className="rounded-xl bg-[var(--accent-danger)] px-4 py-2 text-sm font-semibold text-white"
              >
                حذف کتاب
              </button>
            </div>
          </div>
        </div>
      )}
      {showCreateGoal && <CreateGoalModal onClose={() => setShowCreateGoal(false)} onSave={handleAddGoal} />}
    </div>
  );
}
