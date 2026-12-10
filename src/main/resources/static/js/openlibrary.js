// FR-14: Autofill book metadata from the public Open Library Search API using native fetch.
const OPEN_LIBRARY_SEARCH_URL = 'https://openlibrary.org/search.json';

export async function searchOpenLibrary(query, limit = 5) {
  const q = String(query ?? '').trim();
  if (!q) return [];
  const url = `${OPEN_LIBRARY_SEARCH_URL}?q=${encodeURIComponent(q)}&limit=${limit}&fields=title,author_name,first_publish_year`;
  const res = await fetch(url);
  if (!res.ok) throw new Error(`Open Library returned ${res.status}`);
  const payload = await res.json();
  const docs = Array.isArray(payload?.docs) ? payload.docs : [];
  return docs.map((d) => ({
    title: d.title ?? '',
    authors: Array.isArray(d.author_name) ? d.author_name : [],
    publicationYear: Number.isInteger(d.first_publish_year) ? d.first_publish_year : null,
  })).filter((item) => item.title);
}
