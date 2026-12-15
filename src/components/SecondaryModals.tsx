import React, { useState } from 'react';
import { X, Upload, Sparkles, Search, User, FileText, Trash2, BookOpen, SlidersHorizontal, CheckCircle2 } from 'lucide-react';
import { BookFormat, GoalType, NoteType } from '../types';
import { formatBytesFa, inspectAndHashPdfFile, savePdfBlob } from '../utils/pdfStorage';

export const AddBookModal: React.FC<{
  onClose: () => void;
  onSave: (data: {
    title: string;
    author: string;
    totalPages: number;
    genre: string;
    isbn: string;
    format: BookFormat;
    coverDataUrl?: string;
  }) => void;
}> = ({ onClose, onSave }) => {
  const [title, setTitle] = useState('');
  const [author, setAuthor] = useState('');
  const [pages, setPages] = useState('');
  const [genre, setGenre] = useState('');
  const [isbn, setIsbn] = useState('');
  const [format, setFormat] = useState<BookFormat>('printed');
  const [coverDataUrl, setCoverDataUrl] = useState<string | undefined>(undefined);

  const handleCoverUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') setCoverDataUrl(reader.result);
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    onSave({
      title: title.trim(),
      author: author.trim(),
      totalPages: Math.max(0, parseInt(pages || '0', 10) || 0),
      genre: genre.trim(),
      isbn: isbn.trim(),
      format,
      coverDataUrl,
    });
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
      <form
        onSubmit={handleSubmit}
        className="w-full max-w-md rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 shadow-xl"
      >
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-bold text-[var(--text-primary)]">افزودن کتاب جدید</h3>
          <button
            type="button"
            onClick={onClose}
            className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-elevated)]"
            aria-label="بستن"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="space-y-3 text-sm">
          <div>
            <label className="mb-1 block text-xs text-[var(--text-secondary)]">عنوان کتاب *</label>
            <input
              required
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="عنوان کتاب را وارد کنید"
              className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none focus:border-[var(--accent-gold)]"
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs text-[var(--text-secondary)]">نویسنده</label>
              <input
                value={author}
                onChange={(e) => setAuthor(e.target.value)}
                placeholder="نام نویسنده"
                className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none focus:border-[var(--accent-gold)]"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs text-[var(--text-secondary)]">تعداد صفحات</label>
              <input
                type="number"
                min={0}
                value={pages}
                onChange={(e) => setPages(e.target.value)}
                placeholder="۰"
                className="tabular-nums w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none focus:border-[var(--accent-gold)]"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs text-[var(--text-secondary)]">ژانر</label>
              <input
                value={genre}
                onChange={(e) => setGenre(e.target.value)}
                placeholder="مثلاً: ادبیات، تاریخ"
                className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none focus:border-[var(--accent-gold)]"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs text-[var(--text-secondary)]">شابک (ISBN)</label>
              <input
                value={isbn}
                onChange={(e) => setIsbn(e.target.value)}
                placeholder="اختیاری"
                className="tabular-nums w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none focus:border-[var(--accent-gold)]"
              />
            </div>
          </div>

          <div className="flex gap-2 pt-1">
            {(
              [
                ['printed', 'چاپی'],
                ['ebook', 'الکترونیک'],
                ['audiobook', 'صوتی'],
              ] as const
            ).map(([val, label]) => (
              <button
                key={val}
                type="button"
                onClick={() => setFormat(val)}
                className={`flex-1 rounded-xl border px-3 py-2 text-xs font-medium transition-colors ${
                  format === val
                    ? 'border-[var(--accent-gold)] bg-[var(--accent-gold)] text-[var(--bg-canvas)]'
                    : 'border-[var(--border-hairline)] bg-[var(--bg-elevated)] text-[var(--text-primary)]'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          <label className="flex cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-4 py-3 text-xs text-[var(--text-secondary)] hover:border-[var(--accent-gold)]">
            <Upload className="h-4 w-4 text-[var(--accent-gold)]" />
            <span>{coverDataUrl ? 'تصویر جلد انتخاب شد' : 'انتخاب تصویر جلد از دستگاه'}</span>
            <input type="file" accept="image/*" onChange={handleCoverUpload} className="hidden" />
          </label>
        </div>

        <div className="mt-5 flex justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="rounded-xl px-4 py-2 text-sm text-[var(--text-secondary)] hover:bg-[var(--bg-elevated)]"
          >
            انصراف
          </button>
          <button
            type="submit"
            disabled={!title.trim()}
            className="rounded-xl bg-[var(--accent-gold)] px-5 py-2 text-sm font-semibold text-[var(--bg-canvas)] disabled:opacity-40"
          >
            ذخیره کتاب
          </button>
        </div>
      </form>
    </div>
  );
};

export const CreateNoteModal: React.FC<{
  onClose: () => void;
  onSave: (data: { type: NoteType; content: string; bookTitle: string; authorName: string; tags: string[] }) => void;
}> = ({ onClose, onSave }) => {
  const [type, setType] = useState<NoteType>('personal_note');
  const [content, setContent] = useState('');
  const [bookTitle, setBookTitle] = useState('');
  const [authorName, setAuthorName] = useState('');
  const [tagsRaw, setTagsRaw] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!content.trim()) return;
    onSave({
      type,
      content: content.trim(),
      bookTitle: bookTitle.trim(),
      authorName: authorName.trim(),
      tags: tagsRaw
        .split('،')
        .flatMap((x) => x.split(','))
        .map((x) => x.trim())
        .filter(Boolean),
    });
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
      <form
        onSubmit={handleSubmit}
        className="w-full max-w-md rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 shadow-xl"
      >
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-bold text-[var(--text-primary)]">ثبت در دفترچه</h3>
          <button type="button" onClick={onClose} className="rounded-xl p-2 text-[var(--text-secondary)]" aria-label="بستن">
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className="space-y-3 text-sm">
          <div
            role="tablist"
            aria-label="نوع یادداشت"
            className="grid grid-cols-4 gap-1 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] p-1"
          >
            {(
              [
                ['personal_note', 'یادداشت', 'یادداشت شخصی'],
                ['favorite_quotation', 'نقل‌قول', 'نقل‌قول محبوب'],
                ['idea_reflection', 'ایده', 'ایده و برداشت'],
                ['review', 'نقد', 'نقد و بررسی'],
              ] as const
            ).map(([k, label, fullLabel]) => {
              const isSelected = type === k;
              return (
                <button
                  key={k}
                  type="button"
                  role="tab"
                  aria-selected={isSelected}
                  aria-label={fullLabel}
                  title={fullLabel}
                  onClick={() => setType(k)}
                  className={`flex h-9 items-center justify-center rounded-lg px-1 text-[11px] font-medium transition-colors ${
                    isSelected
                      ? 'bg-[var(--accent-gold)] font-semibold text-[var(--bg-canvas)]'
                      : 'text-[var(--text-primary)] hover:bg-[var(--bg-surface)]/70'
                  }`}
                >
                  <span className="truncate">{label}</span>
                </button>
              );
            })}
          </div>
          <textarea
            required
            rows={4}
            value={content}
            onChange={(e) => setContent(e.target.value)}
            placeholder={type === 'favorite_quotation' ? 'متن نقل‌قول را بنویسید...' : 'متن یادداشت را بنویسید...'}
            className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none focus:border-[var(--accent-gold)]"
          />
          <div className="grid grid-cols-2 gap-3">
            <input
              value={bookTitle}
              onChange={(e) => setBookTitle(e.target.value)}
              placeholder="نام کتاب (اختیاری)"
              className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2 text-[var(--text-primary)] outline-none"
            />
            <input
              value={authorName}
              onChange={(e) => setAuthorName(e.target.value)}
              placeholder="نویسنده"
              className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2 text-[var(--text-primary)] outline-none"
            />
          </div>
          <input
            value={tagsRaw}
            onChange={(e) => setTagsRaw(e.target.value)}
            placeholder="برچسب‌ها (مثلاً: فلسفه، امید)"
            className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2 text-[var(--text-primary)] outline-none"
          />
        </div>
        <div className="mt-5 flex justify-end gap-2">
          <button type="button" onClick={onClose} className="rounded-xl px-4 py-2 text-sm text-[var(--text-secondary)]">
            انصراف
          </button>
          <button
            type="submit"
            disabled={!content.trim()}
            className="rounded-xl bg-[var(--accent-gold)] px-5 py-2 text-sm font-semibold text-[var(--bg-canvas)] disabled:opacity-40"
          >
            ثبت
          </button>
        </div>
      </form>
    </div>
  );
};

export const CreateProfileModal: React.FC<{
  mode?: 'create' | 'edit';
  initialProfile?: {
    displayName: string;
    nickname: string;
    style: 'magical' | 'modern';
    avatarDataUrl?: string;
  };
  existingNames?: string[];
  onClose: () => void;
  onSave: (
    displayName: string,
    nickname: string,
    style: 'magical' | 'modern',
    avatarDataUrl?: string
  ) => void;
}> = ({ mode = 'create', initialProfile, existingNames = [], onClose, onSave }) => {
  const [displayName, setDisplayName] = useState(initialProfile?.displayName ?? '');
  const [nickname, setNickname] = useState(initialProfile?.nickname ?? '');
  const [style, setStyle] = useState<'magical' | 'modern'>(initialProfile?.style ?? 'magical');
  const [avatarDataUrl, setAvatarDataUrl] = useState<string | undefined>(initialProfile?.avatarDataUrl);
  const [error, setError] = useState<string | null>(null);

  const handlePhotoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setAvatarDataUrl(reader.result);
        setError(null);
      }
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = displayName.trim();
    if (trimmed.length < 2) {
      setError('نام نمایشی باید حداقل ۲ کاراکتر باشد.');
      return;
    }
    const isDuplicate = existingNames.some(
      (n) =>
        n.trim().toLowerCase() === trimmed.toLowerCase() &&
        (mode === 'create' || n.trim().toLowerCase() !== initialProfile?.displayName.trim().toLowerCase())
    );
    if (isDuplicate) {
      setError('پروفایلی با این نام نمایشی از قبل وجود دارد.');
      return;
    }
    onSave(trimmed, nickname.trim(), style, avatarDataUrl);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
      <form
        onSubmit={handleSubmit}
        className="w-full max-w-md rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 shadow-xl"
      >
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-bold text-[var(--text-primary)]">
            {mode === 'edit' ? 'ویرایش پروفایل' : 'ساخت پروفایل شخصی'}
          </h3>
          <button type="button" onClick={onClose} className="rounded-xl p-2 text-[var(--text-secondary)]" aria-label="بستن">
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="mb-4 flex flex-col items-center gap-2">
          <div className="flex h-20 w-20 items-center justify-center overflow-hidden rounded-full border-2 border-[var(--accent-gold)]/70 bg-[var(--bg-elevated)]">
            {avatarDataUrl ? (
              <img src={avatarDataUrl} alt="تصویر پروفایل" className="h-full w-full object-cover" />
            ) : (
              <User className="h-9 w-9 text-[var(--accent-gold)]" />
            )}
          </div>
          <div className="flex items-center gap-2">
            <label className="cursor-pointer rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-1.5 text-xs text-[var(--accent-gold)] hover:border-[var(--accent-gold)]">
              <span>{avatarDataUrl ? 'تغییر عکس' : 'انتخاب عکس پروفایل'}</span>
              <input type="file" accept="image/*" onChange={handlePhotoUpload} className="hidden" />
            </label>
            {avatarDataUrl && (
              <button
                type="button"
                onClick={() => setAvatarDataUrl(undefined)}
                className="inline-flex items-center gap-1 rounded-xl border border-[var(--border-hairline)] px-3 py-1.5 text-xs text-[var(--accent-danger)]"
              >
                <Trash2 className="h-3.5 w-3.5" />
                <span>حذف عکس</span>
              </button>
            )}
          </div>
        </div>

        <div className="space-y-3 text-sm">
          <input
            required
            value={displayName}
            onChange={(e) => {
              setDisplayName(e.target.value);
              setError(null);
            }}
            placeholder="نام نمایشی *"
            className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none focus:border-[var(--accent-gold)]"
          />
          <input
            value={nickname}
            onChange={(e) => setNickname(e.target.value)}
            placeholder="لقب یا شعار مطالعه (اختیاری)"
            className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none"
          />
          <div className="space-y-1.5 pt-1">
            <div className="text-xs text-[var(--text-secondary)]">ظاهر پروفایل (مستقل از پوسته روشن/تاریک)</div>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => setStyle('magical')}
                aria-pressed={style === 'magical'}
                className={`rounded-xl border p-2.5 text-right transition-colors ${
                  style === 'magical'
                    ? 'border-[var(--accent-gold)] bg-[var(--accent-gold)]/15 text-[var(--text-primary)]'
                    : 'border-[var(--border-hairline)] bg-[var(--bg-elevated)] text-[var(--text-primary)]'
                }`}
              >
                <div className="mb-1 flex items-center justify-between">
                  <BookOpen className="h-4 w-4 text-[var(--accent-gold)]" />
                  {style === 'magical' && <CheckCircle2 className="h-4 w-4 text-[var(--accent-gold)]" />}
                </div>
                <div className={`text-xs font-semibold ${style === 'magical' ? 'text-[var(--accent-gold)]' : ''}`}>
                  نمای جادویی (جلد چرمی)
                </div>
                <div className="mt-0.5 text-[10px] text-[var(--text-secondary)]">قاب دوتایی و شیرازه کلاسیک</div>
              </button>
              <button
                type="button"
                onClick={() => setStyle('modern')}
                aria-pressed={style === 'modern'}
                className={`rounded-xl border p-2.5 text-right transition-colors ${
                  style === 'modern'
                    ? 'border-[var(--accent-gold)] bg-[var(--accent-gold)]/15 text-[var(--text-primary)]'
                    : 'border-[var(--border-hairline)] bg-[var(--bg-elevated)] text-[var(--text-primary)]'
                }`}
              >
                <div className="mb-1 flex items-center justify-between">
                  <SlidersHorizontal className="h-4 w-4 text-[var(--accent-gold)]" />
                  {style === 'modern' && <CheckCircle2 className="h-4 w-4 text-[var(--accent-gold)]" />}
                </div>
                <div className={`text-xs font-semibold ${style === 'modern' ? 'text-[var(--accent-gold)]' : ''}`}>
                  نمای مدرن (مینیمال)
                </div>
                <div className="mt-0.5 text-[10px] text-[var(--text-secondary)]">چیدمان مینیمال و خطوط ساده</div>
              </button>
            </div>
          </div>
          {error && <p className="text-xs text-[var(--accent-danger)]">{error}</p>}
        </div>
        <div className="mt-5 flex justify-end gap-2">
          <button type="button" onClick={onClose} className="rounded-xl px-4 py-2 text-sm text-[var(--text-secondary)]">
            انصراف
          </button>
          <button
            type="submit"
            disabled={!displayName.trim()}
            className="rounded-xl bg-[var(--accent-gold)] px-5 py-2 text-sm font-semibold text-[var(--bg-canvas)] disabled:opacity-40"
          >
            {mode === 'edit' ? 'ذخیره تغییرات' : 'ایجاد پروفایل'}
          </button>
        </div>
      </form>
    </div>
  );
};

export const ImportPdfModal: React.FC<{
  persianDigits: boolean;
  existingPdfHashes: string[];
  onClose: () => void;
  onImport: (data: {
    title: string;
    author: string;
    genre: string;
    totalPages: number;
    coverDataUrl?: string;
    pdfStorageKey: string;
    pdfFileName: string;
    pdfFileSizeBytes: number;
    pdfHash: string;
  }) => void;
}> = ({ persianDigits, existingPdfHashes, onClose, onImport }) => {
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [pdfHash, setPdfHash] = useState('');
  const [estimatedPages, setEstimatedPages] = useState(1);
  const [title, setTitle] = useState('');
  const [author, setAuthor] = useState('');
  const [genre, setGenre] = useState('');
  const [coverDataUrl, setCoverDataUrl] = useState<string | undefined>(undefined);
  const [isProcessing, setIsProcessing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleFileSelect = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setIsProcessing(true);
    setError(null);
    try {
      const check = await inspectAndHashPdfFile(file);
      if (!check.isValid) {
        setError(check.error || 'فایل انتخاب‌شده معتبر نیست.');
        setSelectedFile(null);
        setIsProcessing(false);
        return;
      }
      if (existingPdfHashes.includes(check.hash)) {
        setError('این فایل PDF قبلاً به کتابخانه شما اضافه شده است.');
        setSelectedFile(null);
        setIsProcessing(false);
        return;
      }
      setSelectedFile(file);
      setPdfHash(check.hash);
      setEstimatedPages(check.estimatedPages);
      if (!title.trim()) {
        setTitle(file.name.replace(/\.pdf$/i, '').trim());
      }
    } catch {
      setError('خطا در خواندن فایل PDF انتخاب‌شده.');
    } finally {
      setIsProcessing(false);
    }
  };

  const handleCoverUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') setCoverDataUrl(reader.result);
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedFile || !title.trim()) {
      setError('ابتدا یک فایل PDF معتبر انتخاب کرده و عنوان کتاب را وارد کنید.');
      return;
    }
    setIsProcessing(true);
    setError(null);
    try {
      const storageKey = `pdf_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
      await savePdfBlob(storageKey, selectedFile);
      onImport({
        title: title.trim(),
        author: author.trim(),
        genre: genre.trim(),
        totalPages: estimatedPages,
        coverDataUrl,
        pdfStorageKey: storageKey,
        pdfFileName: selectedFile.name,
        pdfFileSizeBytes: selectedFile.size,
        pdfHash,
      });
    } catch {
      setError('ذخیره فایل PDF در حافظه مرورگر ممکن نشد.');
      setIsProcessing(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
      <form
        onSubmit={handleSubmit}
        className="w-full max-w-md rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 shadow-xl"
      >
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-bold text-[var(--text-primary)]">وارد کردن کتاب PDF</h3>
          <button type="button" onClick={onClose} className="rounded-xl p-2 text-[var(--text-secondary)]" aria-label="بستن">
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="space-y-3 text-sm">
          <label className="flex cursor-pointer items-center justify-between gap-3 rounded-xl border border-dashed border-[var(--accent-gold)]/60 bg-[var(--bg-elevated)] px-4 py-3 text-xs hover:border-[var(--accent-gold)]">
            <div className="flex items-center gap-2.5 overflow-hidden">
              <FileText className="h-5 w-5 shrink-0 text-[var(--accent-gold)]" />
              <div className="truncate">
                <div className="truncate font-medium text-[var(--text-primary)]">
                  {selectedFile ? selectedFile.name : 'انتخاب فایل PDF از دستگاه'}
                </div>
                {selectedFile && (
                  <div className="text-[11px] text-[var(--text-secondary)]">
                    حجم: {formatBytesFa(selectedFile.size, persianDigits)} · {estimatedPages} صفحه
                  </div>
                )}
              </div>
            </div>
            <span className="shrink-0 rounded-lg bg-[var(--accent-gold)]/15 px-2.5 py-1 text-[var(--accent-gold)]">
              انتخاب فایل
            </span>
            <input type="file" accept="application/pdf,.pdf" onChange={handleFileSelect} className="hidden" />
          </label>

          <input
            required
            value={title}
            onChange={(e) => {
              setTitle(e.target.value);
              setError(null);
            }}
            placeholder="عنوان کتاب *"
            className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none focus:border-[var(--accent-gold)]"
          />
          <div className="grid grid-cols-2 gap-3">
            <input
              value={author}
              onChange={(e) => setAuthor(e.target.value)}
              placeholder="نویسنده (اختیاری)"
              className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2 text-[var(--text-primary)] outline-none"
            />
            <input
              value={genre}
              onChange={(e) => setGenre(e.target.value)}
              placeholder="ژانر / موضوع"
              className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2 text-[var(--text-primary)] outline-none"
            />
          </div>

          <label className="flex cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-4 py-2.5 text-xs text-[var(--text-secondary)] hover:border-[var(--accent-gold)]">
            <Upload className="h-4 w-4 text-[var(--accent-gold)]" />
            <span>{coverDataUrl ? 'تصویر جلد انتخاب شد' : 'انتخاب تصویر جلد (اختیاری)'}</span>
            <input type="file" accept="image/*" onChange={handleCoverUpload} className="hidden" />
          </label>

          {error && <p className="text-xs text-[var(--accent-danger)]">{error}</p>}
        </div>

        <div className="mt-5 flex justify-end gap-2">
          <button
            type="button"
            disabled={isProcessing}
            onClick={onClose}
            className="rounded-xl px-4 py-2 text-sm text-[var(--text-secondary)]"
          >
            انصراف
          </button>
          <button
            type="submit"
            disabled={isProcessing || !selectedFile || !title.trim()}
            className="rounded-xl bg-[var(--accent-gold)] px-5 py-2 text-sm font-semibold text-[var(--bg-canvas)] disabled:opacity-40"
          >
            {isProcessing ? 'در حال پردازش...' : 'وارد کردن کتاب'}
          </button>
        </div>
      </form>
    </div>
  );
};

export const CreateGoalModal: React.FC<{
  onClose: () => void;
  onSave: (title: string, type: GoalType, targetValue: number) => void;
}> = ({ onClose, onSave }) => {
  const [title, setTitle] = useState('');
  const [type, setType] = useState<GoalType>('daily_pages');
  const [target, setTarget] = useState('20');

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
      <form
        onSubmit={(e) => {
          e.preventDefault();
          const num = parseInt(target, 10) || 20;
          onSave(title.trim() || 'هدف مطالعه', type, num);
        }}
        className="w-full max-w-md rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] p-5 shadow-xl"
      >
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-bold text-[var(--text-primary)]">ساخت هدف جدید</h3>
          <button type="button" onClick={onClose} className="rounded-xl p-2 text-[var(--text-secondary)]" aria-label="بستن">
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className="space-y-3 text-sm">
          <input
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="عنوان هدف (مثلاً: مطالعه روزانه)"
            className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none"
          />
          <select
            value={type}
            onChange={(e) => setType(e.target.value as GoalType)}
            className="w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none"
          >
            <option value="daily_pages">صفحات روزانه</option>
            <option value="daily_minutes">زمان مطالعه روزانه (دقیقه)</option>
            <option value="monthly_books">کتاب‌های ماهانه</option>
            <option value="annual_books">کتاب‌های سالانه</option>
          </select>
          <input
            type="number"
            min={1}
            value={target}
            onChange={(e) => setTarget(e.target.value)}
            placeholder="مقدار هدف"
            className="tabular-nums w-full rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-elevated)] px-3 py-2.5 text-[var(--text-primary)] outline-none"
          />
        </div>
        <div className="mt-5 flex justify-end gap-2">
          <button type="button" onClick={onClose} className="rounded-xl px-4 py-2 text-sm text-[var(--text-secondary)]">
            انصراف
          </button>
          <button
            type="submit"
            className="rounded-xl bg-[var(--accent-gold)] px-5 py-2 text-sm font-semibold text-[var(--bg-canvas)]"
          >
            ثبت هدف
          </button>
        </div>
      </form>
    </div>
  );
};


export const SearchAndAureliusIconRow: React.FC<{
  onSearch: () => void;
  onAurelius: () => void;
}> = ({ onSearch, onAurelius }) => (
  <div className="flex items-center gap-2">
    <button
      onClick={onAurelius}
      className="flex min-h-[42px] min-w-[42px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--accent-gold)]"
      aria-label="دستیار اورلیوس"
      title="اورلیوس"
    >
      <Sparkles className="h-4 w-4" />
    </button>
    <button
      onClick={onSearch}
      className="flex min-h-[42px] min-w-[42px] items-center justify-center rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--text-primary)]"
      aria-label="جستجوی سراسری"
      title="جستجو"
    >
      <Search className="h-4 w-4" />
    </button>
  </div>
);
