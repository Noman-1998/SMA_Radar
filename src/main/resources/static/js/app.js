// =============================================
//  SMA Radar — Frontend Logic
// =============================================

let searchDebounceTimer = null;
let isRefreshing = false;

// ── Filter form submit ──────────────────────
function submitFilter() {
    document.getElementById('filterForm').submit();
}

// ── All checkbox handling ───────────────────
function handleAllCheck(checkbox) {
    if (checkbox.checked) {
        // Uncheck others when ALL is selected
        document.querySelectorAll('input[name="h4"], input[name="daily"], input[name="weekly"], input[name="monthly"]')
            .forEach(cb => {
                cb.checked = false;
                cb.closest('.custom-check').classList.remove('checked');
            });
    }
    submitFilter();
}

// ── Search with debounce ────────────────────
function debounceSearch(input) {
    const clearBtn = document.getElementById('clearSearch');
    if (clearBtn) {
        clearBtn.classList.toggle('d-none', !input.value.trim());
    }

    clearTimeout(searchDebounceTimer);
    searchDebounceTimer = setTimeout(() => {
        submitFilter();
    }, 400);
}

function clearSearch() {
    const searchInput = document.querySelector('input[name="search"]');
    if (searchInput) {
        searchInput.value = '';
    }
    const clearBtn = document.getElementById('clearSearch');
    if (clearBtn) clearBtn.classList.add('d-none');
    submitFilter();
}

// ── Sorting ─────────────────────────────────
function sortBy(field) {
    const form = document.getElementById('filterForm');
    const currentSortBy = form.querySelector('input[name="sortBy"]').value;
    const currentSortDir = form.querySelector('input[name="sortDir"]').value;

    let newDir = 'desc';
    if (currentSortBy === field) {
        newDir = currentSortDir === 'asc' ? 'desc' : 'asc';
    }

    form.querySelector('input[name="sortBy"]').value = field;
    form.querySelector('input[name="sortDir"]').value = newDir;
    form.submit();
}

// ── Manual Refresh ───────────────────────────
async function triggerRefresh() {
    if (isRefreshing) return;
    isRefreshing = true;

    const overlay = document.getElementById('loadingOverlay');
    const refreshBtn = document.getElementById('refreshBtn');
    const refreshIcon = document.getElementById('refreshIcon');

    if (overlay) overlay.classList.add('visible');
    if (refreshBtn) refreshBtn.classList.add('loading');
    if (refreshIcon) refreshIcon.style.animation = 'spin 0.6s linear infinite';

    // Safety timeout — never stay stuck longer than 90 seconds
    const safetyTimer = setTimeout(() => {
        hideLoading();
        showToast('⚠ Refresh timed out. Try again.', 'error');
    }, 90000);

    try {
        const response = await fetch('/api/v1/refresh', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' }
        });

        clearTimeout(safetyTimer);
        const data = await response.json();

        if (data.success) {
            showToast('✓ Data refreshed from ' + (data.dataSource || 'API'), 'success');
            setTimeout(() => window.location.reload(), 600);
        } else {
            showToast('⚠ Refresh failed: ' + (data.error || 'Unknown error'), 'error');
            hideLoading();
        }
    } catch (err) {
        clearTimeout(safetyTimer);
        showToast('⚠ Network error. Please try again.', 'error');
        hideLoading();
    }
}

function hideLoading() {
    isRefreshing = false;
    const overlay = document.getElementById('loadingOverlay');
    const refreshBtn = document.getElementById('refreshBtn');
    const refreshIcon = document.getElementById('refreshIcon');

    if (overlay) overlay.classList.remove('visible');
    if (refreshBtn) refreshBtn.classList.remove('loading');
    if (refreshIcon) refreshIcon.style.animation = '';
}

// ── Toast notifications ──────────────────────
function showToast(message, type = 'success') {
    const existing = document.getElementById('appToast');
    if (existing) existing.remove();

    const toast = document.createElement('div');
    toast.id = 'appToast';
    toast.style.cssText = `
        position: fixed;
        bottom: 24px;
        right: 24px;
        padding: 12px 20px;
        border-radius: 6px;
        font-family: 'Space Mono', monospace;
        font-size: 12px;
        letter-spacing: 0.05em;
        z-index: 9998;
        max-width: 340px;
        animation: slideInToast 0.25s ease;
        ${type === 'success'
            ? 'background: rgba(0,255,136,0.12); color: #00ff88; border: 1px solid rgba(0,255,136,0.25);'
            : 'background: rgba(255,59,107,0.12); color: #ff3b6b; border: 1px solid rgba(255,59,107,0.25);'
        }
    `;
    toast.textContent = message;
    document.body.appendChild(toast);

    setTimeout(() => {
        toast.style.animation = 'fadeOutToast 0.25s ease forwards';
        setTimeout(() => toast.remove(), 250);
    }, 3500);
}

// ── Inject toast animations ──────────────────
const style = document.createElement('style');
style.textContent = `
    @keyframes slideInToast {
        from { opacity: 0; transform: translateX(20px); }
        to { opacity: 1; transform: translateX(0); }
    }
    @keyframes fadeOutToast {
        to { opacity: 0; transform: translateX(20px); }
    }
    @keyframes spin {
        to { transform: rotate(360deg); }
    }
`;
document.head.appendChild(style);

// ── Auto-refresh every 15 minutes ───────────
let autoRefreshMinutes = 15;
setTimeout(() => {
    console.log('[SMARadar] Auto-refresh triggered');
    window.location.reload();
}, autoRefreshMinutes * 60 * 1000);

// ── Countdown timer in footer ────────────────
(function startCountdown() {
    let secondsLeft = autoRefreshMinutes * 60;
    const footer = document.querySelector('.app-footer');
    if (!footer) return;

    const countdownSpan = document.createElement('span');
    countdownSpan.id = 'refreshCountdown';
    countdownSpan.style.cssText = 'color: var(--text-muted); margin-left: 8px;';
    footer.appendChild(countdownSpan);

    setInterval(() => {
        secondsLeft--;
        if (secondsLeft <= 0) secondsLeft = autoRefreshMinutes * 60;
        const m = Math.floor(secondsLeft / 60).toString().padStart(2, '0');
        const s = (secondsLeft % 60).toString().padStart(2, '0');
        countdownSpan.textContent = `· Next auto-refresh in ${m}:${s}`;
    }, 1000);
})();

// ── Init ─────────────────────────────────────
document.addEventListener('DOMContentLoaded', () => {
    console.log('[SMARadar] Scanner loaded');

    // Always hide overlay on fresh page load
    const overlay = document.getElementById('loadingOverlay');
    if (overlay) overlay.classList.remove('visible');
    isRefreshing = false;

    // Sync checkbox visual state on load
    document.querySelectorAll('.custom-check input[type="checkbox"]').forEach(cb => {
        const label = cb.closest('.custom-check');
        if (cb.checked) {
            label.classList.add('checked');
        }
        cb.addEventListener('change', () => {
            label.classList.toggle('checked', cb.checked);
        });
    });

    // Keyboard shortcut: R to refresh
    document.addEventListener('keydown', (e) => {
        if (e.key === 'r' && !e.ctrlKey && !e.metaKey &&
            document.activeElement.tagName !== 'INPUT') {
            triggerRefresh();
        }
    });

    // Focus search on '/'
    document.addEventListener('keydown', (e) => {
        if (e.key === '/' && document.activeElement.tagName !== 'INPUT') {
            e.preventDefault();
            document.querySelector('input[name="search"]')?.focus();
        }
    });
});