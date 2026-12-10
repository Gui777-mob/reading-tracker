// The ONLY module that touches localStorage. Every function is async and the
// interface is storage-agnostic: in Delivery 2 only this file is rewritten to
// call the REST API. Errors use the API shape { status, message, errors }.
import { STORAGE_KEY, AUTH_STORAGE_KEY, SEED_URL, COLLECTIONS } from './constants.js';
import { ApiError, badRequest, notFound, conflict } from './errors.js';
import { T } from './strings.js';

let seedLoading = null;

// ---- Local multi-user auth store (FR-16; replaced by /api/auth/* in API integration) ----
const DEFAULT_USER = { id: 1, username: 'reader', displayName: 'Default Reader', password: 'reader123' };

function readAuthState() {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed?.users) && parsed.currentUsername) return parsed;
    }
  } catch { /* fall back to default */ }
  const initial = { users: [DEFAULT_USER], currentUsername: DEFAULT_USER.username };
  try { localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(initial)); } catch { /* ignore */ }
  return initial;
}

function writeAuthState(state) {
  try {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(state));
  } catch {
    throw new ApiError(500, T.errors.storageWrite, []);
  }
}

function activeStorageKey() {
  const auth = readAuthState();
  return auth.currentUsername === DEFAULT_USER.username
    ? STORAGE_KEY
    : `${STORAGE_KEY}.${auth.currentUsername}`;
}

export async function getCurrentUser() {
  const auth = readAuthState();
  const user = auth.users.find((u) => u.username === auth.currentUsername) ?? DEFAULT_USER;
  return { id: user.id, username: user.username, displayName: user.displayName };
}

export async function login({ username, password }) {
  const u = String(username ?? '').trim().toLowerCase();
  const p = String(password ?? '');
  const errors = [];
  if (!u) errors.push({ field: 'username', message: 'Username is required.' });
  if (!p) errors.push({ field: 'password', message: 'Password is required.' });
  if (errors.length) throw badRequest(errors);

  const auth = readAuthState();
  const found = auth.users.find((x) => x.username.toLowerCase() === u && x.password === p);
  if (!found) throw new ApiError(401, 'Invalid username or password.', []);
  auth.currentUsername = found.username;
  writeAuthState(auth);
  return { id: found.id, username: found.username, displayName: found.displayName };
}

export async function register({ username, displayName, password }) {
  const u = String(username ?? '').trim().toLowerCase();
  const d = String(displayName ?? '').trim() || u;
  const p = String(password ?? '');
  const errors = [];
  if (!u) errors.push({ field: 'username', message: 'Username is required.' });
  else if (!/^[a-z0-9._-]{3,50}$/.test(u)) errors.push({ field: 'username', message: 'Username must be 3-50 characters (letters, numbers, ., _, -).' });
  if (p.length < 6) errors.push({ field: 'password', message: 'Password must be at least 6 characters.' });
  if (errors.length) throw badRequest(errors);

  const auth = readAuthState();
  if (auth.users.some((x) => x.username.toLowerCase() === u)) {
    throw conflict(`Username "${u}" is already taken.`, [{ field: 'username', message: `Username "${u}" is already taken.` }]);
  }
  const created = { id: nextId(auth.users), username: u, displayName: d, password: p };
  auth.users.push(created);
  auth.currentUsername = created.username;
  writeAuthState(auth);

  const seed = await fetchSeed();
  writeDb({ countries: seed.countries, authors: [], themes: [], books: [], readings: [] });
  return { id: created.id, username: created.username, displayName: created.displayName };
}

export async function logout() {
  const auth = readAuthState();
  auth.currentUsername = DEFAULT_USER.username;
  writeAuthState(auth);
  return getCurrentUser();
}

const hasShape = (db) => COLLECTIONS.every((k) => Array.isArray(db?.[k]));

function readDb() {
  try {
    const raw = localStorage.getItem(activeStorageKey());
    if (raw === null) return null;
    const db = JSON.parse(raw);
    return hasShape(db) ? db : null;
  } catch {
    return null; // missing, unreadable or corrupted: fall back to the seed
  }
}

function writeDb(db) {
  try {
    localStorage.setItem(activeStorageKey(), JSON.stringify(db));
  } catch {
    throw new ApiError(500, T.errors.storageWrite, []);
  }
}

async function fetchSeed() {
  let res;
  try {
    res = await fetch(SEED_URL, { cache: 'no-store' });
  } catch {
    throw new ApiError(500, T.errors.seedLoad, []);
  }
  if (!res.ok) throw new ApiError(500, T.errors.seedLoad, []);
  const seed = await res.json();
  if (!hasShape(seed)) throw new ApiError(500, T.errors.seedShape, []);
  return seed;
}

// First access: fetch seed.json and save it. Later accesses read localStorage only.
async function loadDb() {
  const db = readDb();
  if (db) return db;
  if (!seedLoading) {
    seedLoading = fetchSeed().then((seed) => { writeDb(seed); return seed; }).finally(() => { seedLoading = null; });
  }
  return structuredClone(await seedLoading);
}

const nextId = (list) => list.reduce((max, x) => Math.max(max, x.id), 0) + 1;
const sameName = (a, b) => String(a ?? '').trim().toLowerCase() === String(b ?? '').trim().toLowerCase();

function upsert(list, entity, label) {
  if (entity.id === null || entity.id === undefined) {
    const created = { ...entity, id: nextId(list) };
    list.push(created);
    return created;
  }
  const i = list.findIndex((x) => x.id === entity.id);
  if (i < 0) throw notFound(T.errors.notFound(label, entity.id));
  list[i] = { ...entity };
  return list[i];
}

// ---- Reads -------------------------------------------------------------
export async function getAuthors() { return (await loadDb()).authors; }
export async function getBooks() { return (await loadDb()).books; }
export async function getReadings() { return (await loadDb()).readings; }
export async function getThemes() { return (await loadDb()).themes; }
export async function getCountries() { return (await loadDb()).countries; }
export async function getAllData() { return await loadDb(); }

// ---- Authors -----------------------------------------------------------
export async function saveAuthor(author) {
  const db = await loadDb();
  if (db.authors.some((a) => a.id !== author.id && sameName(a.name, author.name))) {
    const message = T.errors.authorDuplicate(String(author.name).trim());
    throw conflict(message, [{ field: 'name', message }]);
  }
  const saved = upsert(db.authors, author, 'Author');
  writeDb(db);
  return structuredClone(saved);
}

export async function deleteAuthor(id) {
  const db = await loadDb();
  const author = db.authors.find((a) => a.id === id);
  if (!author) throw notFound(T.errors.notFound('Author', id));
  const linked = db.books.filter((b) => b.authorIds.includes(id));
  if (linked.length) {
    const message = T.errors.authorLinked(author.name, linked.map((b) => b.title));
    throw conflict(message, [{ field: 'id', message }]);
  }
  db.authors = db.authors.filter((a) => a.id !== id);
  writeDb(db);
}

// ---- Books -------------------------------------------------------------
export async function saveBook(book) {
  const db = await loadDb();
  const errors = [];
  if ((book.authorIds ?? []).some((id) => !db.authors.some((a) => a.id === id))) errors.push({ field: 'authorIds', message: T.errors.unknownAuthor });
  if ((book.themeIds ?? []).some((id) => !db.themes.some((t) => t.id === id))) errors.push({ field: 'themes', message: T.errors.unknownTheme });
  if (errors.length) throw badRequest(errors);
  const saved = upsert(db.books, book, 'Book');
  writeDb(db);
  return structuredClone(saved);
}

// Deleting a book also deletes all of its readings.
export async function deleteBook(id) {
  const db = await loadDb();
  if (!db.books.some((b) => b.id === id)) throw notFound(T.errors.notFound('Book', id));
  db.books = db.books.filter((b) => b.id !== id);
  db.readings = db.readings.filter((r) => r.bookId !== id);
  writeDb(db);
}

// ---- Readings ----------------------------------------------------------
export async function saveReading(reading) {
  const db = await loadDb();
  if (!db.books.some((b) => b.id === reading.bookId)) throw notFound(T.errors.notFound('Book', reading.bookId));
  const saved = upsert(db.readings, reading, 'Reading');
  writeDb(db);
  return structuredClone(saved);
}

export async function deleteReading(id) {
  const db = await loadDb();
  if (!db.readings.some((r) => r.id === id)) throw notFound(T.errors.notFound('Reading', id));
  db.readings = db.readings.filter((r) => r.id !== id);
  writeDb(db);
}

// ---- Themes ------------------------------------------------------------
export async function saveTheme(theme) {
  const db = await loadDb();
  if (db.themes.some((t) => t.id !== theme.id && sameName(t.name, theme.name))) {
    const message = T.errors.themeDuplicate(String(theme.name).trim());
    throw conflict(message, [{ field: 'themes', message }]);
  }
  const saved = upsert(db.themes, { ...theme, name: String(theme.name).trim() }, 'Theme');
  writeDb(db);
  return structuredClone(saved);
}

export async function deleteTheme(id) { // used to roll back a failed multi-step save
  const db = await loadDb();
  db.themes = db.themes.filter((t) => t.id !== id);
  writeDb(db);
}

// ---- Reset -------------------------------------------------------------
export async function resetData() {
  try { localStorage.removeItem(activeStorageKey()); } catch { /* ignored: overwritten below */ }
  const seed = await fetchSeed();
  writeDb(seed);
}
