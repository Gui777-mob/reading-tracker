// Chart rendering for FR-13 using Chart.js (loaded via CDN in index.html).
const activeCharts = new Map();

export function destroyCharts() {
  for (const chart of activeCharts.values()) {
    chart.destroy();
  }
  activeCharts.clear();
}

function mountChart(canvas, key, config) {
  if (typeof window.Chart !== 'function') return null;
  if (activeCharts.has(key)) {
    activeCharts.get(key).destroy();
    activeCharts.delete(key);
  }
  const chart = new window.Chart(canvas, config);
  activeCharts.set(key, chart);
  return chart;
}

export function renderBooksPerYearChart(canvas, data, label) {
  return mountChart(canvas, 'booksPerYear', {
    type: 'bar',
    data: {
      labels: data.map((d) => String(d.year)),
      datasets: [{
        label,
        data: data.map((d) => d.count),
        backgroundColor: '#1f3158',
        borderRadius: 6,
      }],
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      plugins: { legend: { display: false } },
      scales: { y: { beginAtZero: true, ticks: { precision: 0 } } },
    },
  });
}

export function renderAvgGradePerYearChart(canvas, data, label) {
  return mountChart(canvas, 'avgGradePerYear', {
    type: 'line',
    data: {
      labels: data.map((d) => String(d.year)),
      datasets: [{
        label,
        data: data.map((d) => Number(d.averageGrade.toFixed(2))),
        borderColor: '#c98a1b',
        backgroundColor: 'rgba(201, 138, 27, 0.18)',
        fill: true,
        tension: 0.25,
        pointRadius: 4,
      }],
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      plugins: { legend: { display: false } },
      scales: { y: { min: 0, max: 10 } },
    },
  });
}

export function renderAvgGradeByFormChart(canvas, data, label) {
  return mountChart(canvas, 'avgGradeByForm', {
    type: 'bar',
    data: {
      labels: data.map((d) => d.category),
      datasets: [{
        label,
        data: data.map((d) => Number(d.averageGrade.toFixed(2))),
        backgroundColor: '#276f50',
        borderRadius: 6,
      }],
    },
    options: {
      indexAxis: 'y',
      responsive: true,
      maintainAspectRatio: false,
      plugins: { legend: { display: false } },
      scales: { x: { min: 0, max: 10 } },
    },
  });
}
