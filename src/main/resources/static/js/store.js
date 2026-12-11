// The ONLY module that talks to the backend REST API.
// Every function is async and errors use the API shape { status, message, errors }.
import { ApiError } from './errors.js';

async function apiFetch(url, options = {}) {
  const { headers, ...rest } = options;
  const res = await fetch(url, {
    credentials: 'same-origin',
    headers: { 'Content-Type': 'application/json', ...headers },
    ...rest,
  });

  if (res.status === 204) return null;

  const text = await res.text();
  let body = null;
  if (text) {
    try {
      body = JSON.parse(text);
    } catch {
      /* non-JSON response body */
    }
  }

  if (!res.ok) {
    throw new ApiError(
        body?.status ?? res.status,
        body?.message ?? 'Request failed',
        body?.errors ?? [],
    );
  }

  return body;
}

// ---- Auth (FR-16) ------------------------------------------------------
export async function getCurrentUser() {
  return apiFetch('/api/auth/me');
}

export async function login(credentials) {
  return apiFetch('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify(credentials),
  });
}

export async function register(payload) {
  return apiFetch('/api/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export async function logout() {
  await apiFetch('/api/auth/logout', { method: 'POST' });
  return getCurrentUser();
}

// ---- Reads -------------------------------------------------------------
export async function getCountries() {
  return apiFetch('/api/countries');
}

export async function getAuthors() {
  return apiFetch('/api/authors');
}

export async function getThemes() {
  return apiFetch('/api/themes');
}

export async function getBooks() {
  return apiFetch('/api/books');
}

export async function getReadings() {
  return apiFetch('/api/readings');
}

export async function getAllData() {
  const [countries, authors, themes, books, readings] = await Promise.all([
    getCountries(),
    getAuthors(),
    getThemes(),
    getBooks(),
    getReadings(),
  ]);
  return { countries, authors, themes, books, readings };
}

// ---- Authors -----------------------------------------------------------
export async function saveAuthor(author) {
  const isNew = author.id === null || author.id === undefined;
  return apiFetch(isNew ? '/api/authors' : `/api/authors/${author.id}`, {
    method: isNew ? 'POST' : 'PUT',
    body: JSON.stringify(author),
  });
}

export async function deleteAuthor(id) {
  await apiFetch(`/api/authors/${id}`, { method: 'DELETE' });
}

// ---- Books -------------------------------------------------------------
export async function saveBook(book) {
  const isNew = book.id === null || book.id === undefined;
  return apiFetch(isNew ? '/api/books' : `/api/books/${book.id}`, {
    method: isNew ? 'POST' : 'PUT',
    body: JSON.stringify(book),
  });
}

export async function deleteBook(id) {
  await apiFetch(`/api/books/${id}`, { method: 'DELETE' });
}

// ---- Readings ----------------------------------------------------------
export async function saveReading(reading) {
  const isNew = reading.id === null || reading.id === undefined;
  return apiFetch(isNew ? `/api/books/${reading.bookId}/readings` : `/api/readings/${reading.id}`, {
    method: isNew ? 'POST' : 'PUT',
    body: JSON.stringify(reading),
  });
}

export async function deleteReading(id) {
  await apiFetch(`/api/readings/${id}`, { method: 'DELETE' });
}

// ---- Themes ------------------------------------------------------------
export async function saveTheme(theme) {
  return apiFetch('/api/themes', {
    method: 'POST',
    body: JSON.stringify(theme),
  });
}

export async function deleteTheme(id) {
  await apiFetch(`/api/themes/${id}`, { method: 'DELETE' });
}

// ---- Reset -------------------------------------------------------------
export async function resetData() {
  await apiFetch('/api/reset', { method: 'POST' });
}