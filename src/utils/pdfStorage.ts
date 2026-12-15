const DB_NAME = 'ketabkhaneh_pdf_blobs_v1';
const STORE_NAME = 'pdf_files';

function openPdfDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, 1);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

export async function savePdfBlob(key: string, blob: Blob): Promise<void> {
  const db = await openPdfDb();
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    tx.objectStore(STORE_NAME).put(blob, key);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

export async function loadPdfBlob(key: string): Promise<Blob | null> {
  const db = await openPdfDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readonly');
    const req = tx.objectStore(STORE_NAME).get(key);
    req.onsuccess = () => resolve((req.result as Blob | undefined) ?? null);
    req.onerror = () => reject(req.error);
  });
}

export async function deletePdfBlob(key?: string): Promise<void> {
  if (!key) return;
  try {
    const db = await openPdfDb();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite');
      tx.objectStore(STORE_NAME).delete(key);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch {
    // Ignore cleanup errors cleanly
  }
}

export async function inspectAndHashPdfFile(file: File): Promise<{
  isValid: boolean;
  error?: string;
  hash: string;
  estimatedPages: number;
}> {
  const buffer = await file.arrayBuffer();
  const bytes = new Uint8Array(buffer);
  if (bytes.length < 5) {
    return { isValid: false, error: 'فایل انتخاب‌شده معتبر نیست یا خالی است.', hash: '', estimatedPages: 0 };
  }
  const header = String.fromCharCode(bytes[0], bytes[1], bytes[2], bytes[3]);
  if (header !== '%PDF') {
    return {
      isValid: false,
      error: 'ساختار فایل انتخاب‌شده با استاندارد PDF مطابقت ندارد.',
      hash: '',
      estimatedPages: 0,
    };
  }

  let hash = '';
  if (crypto?.subtle) {
    const digest = await crypto.subtle.digest('SHA-256', buffer);
    hash = Array.from(new Uint8Array(digest))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  } else {
    hash = `${file.name}_${file.size}_${file.lastModified}`;
  }

  // Lightweight offline PDF page marker scan (/Type /Page excluding /Pages)
  let estimatedPages = 0;
  try {
    const text = new TextDecoder('latin1').decode(bytes);
    const matches = text.match(/\/Type\s*\/Page\b(?!s)/g);
    estimatedPages = matches ? matches.length : 1;
  } catch {
    estimatedPages = 1;
  }

  return {
    isValid: true,
    hash,
    estimatedPages: Math.max(1, estimatedPages),
  };
}

export function formatBytesFa(bytes: number, persianDigits: boolean): string {
  const digits = (v: string) =>
    persianDigits ? v.replace(/\d/g, (d) => '۰۱۲۳۴۵۶۷۸۹'[Number(d)]) : v;
  if (bytes <= 0) return `${digits('0')} کیلوبایت`;
  const mb = bytes / (1024 * 1024);
  if (mb >= 1) return `${digits(mb.toFixed(1))} مگابایت`;
  const kb = Math.max(1, Math.round(bytes / 1024));
  return `${digits(String(kb))} کیلوبایت`;
}
