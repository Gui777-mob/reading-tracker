// Computed views for FR-10 (Books by century), FR-11 (Authors by nationality), and FR-12 (Statistics).
// Pure functions over the store data; handles incomplete records cleanly per Section 13.
import { STATUS } from './constants.js';
import { byText } from './utils.js';

function ordinalSuffix(n) {
  const mod100 = n % 100;
  if (mod100 >= 11 && mod100 <= 13) return 'th';
  switch (n % 10) {
    case 1: return 'st';
    case 2: return 'nd';
    case 3: return 'rd';
    default: return 'th';
  }
}

export function centuryOrder(year) {
  if (year < 0) return -Math.floor((Math.abs(year) - 1) / 100) - 1;
  return Math.floor((year - 1) / 100) + 1;
}

export function formatCenturyLabel(order) {
  const abs = Math.abs(order);
  const suffix = ordinalSuffix(abs);
  return order < 0 ? `${abs}${suffix} century BC` : `${abs}${suffix} century`;
}

// FR-10: Books grouped by century of original publication, sorted by year inside each group.
export function buildBooksByCentury(data) {
  const authors = new Map(data.authors.map((a) => [a.id, a.name]));
  const grouped = new Map();
  const unknown = [];

  for (const b of data.books) {
    const item = {
      id: b.id,
      title: b.title,
      authors: (b.authorIds ?? []).map((id) => authors.get(id)).filter(Boolean),
      publicationYear: b.publicationYear,
    };
    if (b.publicationYear === null || b.publicationYear === undefined) {
      unknown.push(item);
    } else {
      const order = centuryOrder(b.publicationYear);
      if (!grouped.has(order)) grouped.set(order, []);
      grouped.get(order).push(item);
    }
  }

  const groups = [...grouped.entries()]
    .sort((a, b) => a[0] - b[0])
    .map(([order, books]) => ({
      centuryLabel: formatCenturyLabel(order),
      centuryOrder: order,
      books: books.sort((a, b) => (a.publicationYear - b.publicationYear) || byText(a.title, b.title)),
    }));

  if (unknown.length) {
    groups.push({
      centuryLabel: 'Unknown century',
      centuryOrder: null,
      books: unknown.sort((a, b) => byText(a.title, b.title)),
    });
  }
  return groups;
}

function computeAge(birthISO, deathISO) {
  if (!birthISO) return null;
  const [by, bm, bd] = birthISO.split('-').map(Number);
  const end = deathISO ? deathISO.split('-').map(Number) : (() => {
    const now = new Date();
    return [now.getFullYear(), now.getMonth() + 1, now.getDate()];
  })();
  let age = end[0] - by;
  if (end[1] < bm || (end[1] === bm && end[2] < bd)) age -= 1;
  return Math.max(0, age);
}

// FR-11: Authors grouped by nationality, showing dates, age, and books with >= 1 Read reading.
export function buildAuthorsByNationality(data) {
  const countries = new Map(data.countries.map((c) => [c.id, c.name]));
  const readBookIds = new Set(data.readings.filter((r) => r.status === STATUS.READ).map((r) => r.bookId));

  const readBooksByAuthor = new Map();
  for (const b of data.books) {
    if (!readBookIds.has(b.id) || !(b.authorIds?.length)) continue;
    for (const authorId of b.authorIds) {
      if (!readBooksByAuthor.has(authorId)) readBooksByAuthor.set(authorId, []);
      readBooksByAuthor.get(authorId).push(b.title);
    }
  }

  const byCountry = new Map();
  const unknown = [];
  for (const a of data.authors) {
    const item = {
      id: a.id,
      name: a.name,
      birthDate: a.birthDate,
      deathDate: a.deathDate,
      age: computeAge(a.birthDate, a.deathDate),
      alive: !a.deathDate,
      readBookTitles: (readBooksByAuthor.get(a.id) ?? []).slice().sort(byText),
    };
    const countryName = a.countryId != null ? countries.get(a.countryId) : null;
    if (!countryName) {
      unknown.push(item);
    } else {
      if (!byCountry.has(countryName)) byCountry.set(countryName, []);
      byCountry.get(countryName).push(item);
    }
  }

  const groups = [...byCountry.entries()]
    .sort((a, b) => byText(a[0], b[0]))
    .map(([countryName, authors]) => ({
      countryName,
      authors: authors.sort((a, b) => byText(a.name, b.name)),
    }));

  if (unknown.length) {
    groups.push({
      countryName: 'Unknown',
      authors: unknown.sort((a, b) => byText(a.name, b.name)),
    });
  }
  return groups;
}

const avg = (arr) => arr.reduce((s, v) => s + v, 0) / arr.length;

// FR-12: Books read/year, avg grade/year, avg grade/nationality, avg grade/form, top 10 highest-graded books.
export function buildStatistics(data) {
  const books = new Map(data.books.map((b) => [b.id, b]));
  const authors = new Map(data.authors.map((a) => [a.id, a]));
  const countries = new Map(data.countries.map((c) => [c.id, c.name]));

  const readPerYear = new Map();
  const gradesByYear = new Map();
  const gradesByNationality = new Map();
  const gradesByForm = new Map();
  const bestPerBook = new Map();

  for (const r of data.readings) {
    if (r.status === STATUS.READ && r.yearRead != null) {
      readPerYear.set(r.yearRead, (readPerYear.get(r.yearRead) ?? 0) + 1);
    }
    if (r.grade != null) {
      if (r.yearRead != null) {
        if (!gradesByYear.has(r.yearRead)) gradesByYear.set(r.yearRead, []);
        gradesByYear.get(r.yearRead).push(r.grade);
      }
      const book = books.get(r.bookId);
      if (!book) continue;
      if (book.form) {
        if (!gradesByForm.has(book.form)) gradesByForm.set(book.form, []);
        gradesByForm.get(book.form).push(r.grade);
      }
      if (book.authorIds?.length) {
        const seenCountries = new Set();
        for (const aid of book.authorIds) {
          const author = authors.get(aid);
          const cname = author?.countryId != null ? countries.get(author.countryId) : null;
          if (cname) seenCountries.add(cname);
        }
        for (const cname of seenCountries) {
          if (!gradesByNationality.has(cname)) gradesByNationality.set(cname, []);
          gradesByNationality.get(cname).push(r.grade);
        }
      }
      const prev = bestPerBook.get(book.id);
      if (!prev || r.grade > prev.grade) {
        bestPerBook.set(book.id, {
          bookId: book.id,
          title: book.title,
          authors: (book.authorIds ?? []).map((id) => authors.get(id)?.name).filter(Boolean),
          grade: r.grade,
          yearRead: r.yearRead,
        });
      }
    }
  }

  return {
    booksReadPerYear: [...readPerYear.entries()]
      .sort((a, b) => a[0] - b[0])
      .map(([year, count]) => ({ year, count })),
    averageGradePerYear: [...gradesByYear.entries()]
      .sort((a, b) => a[0] - b[0])
      .map(([year, grades]) => ({ year, averageGrade: avg(grades), gradedCount: grades.length })),
    averageGradeByNationality: [...gradesByNationality.entries()]
      .map(([category, grades]) => ({ category, averageGrade: avg(grades), gradedCount: grades.length }))
      .sort((a, b) => (b.averageGrade - a.averageGrade) || byText(a.category, b.category)),
    averageGradeByForm: [...gradesByForm.entries()]
      .map(([category, grades]) => ({ category, averageGrade: avg(grades), gradedCount: grades.length }))
      .sort((a, b) => (b.averageGrade - a.averageGrade) || byText(a.category, b.category)),
    topRatedBooks: [...bestPerBook.values()]
      .sort((a, b) => (b.grade - a.grade) || byText(a.title, b.title))
      .slice(0, 10),
  };
}
