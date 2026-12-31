// Real-time Weekly Hot Sale schedule in Vietnam Time (UTC+7):
// - Active sale window: Friday 23:59:00 -> Sunday 23:59:00 (48 hours)
// - Upcoming window: Sunday 23:59:00 -> next Friday 23:59:00 (auto-rotates to new random products)

// Anchor: 2026-01-02 23:59:00 UTC+7 (Friday) = 2026-01-02 16:59:00 UTC
const FRIDAY_2359_VN_ANCHOR_MS = Date.UTC(2026, 0, 2, 16, 59, 0);
const WEEK_MS = 7 * 24 * 60 * 60 * 1000;
const SALE_DURATION_MS = 2 * 24 * 60 * 60 * 1000; // 48 hours (Fri 23:59 -> Sun 23:59)

export function getHotSaleState(nowMs = Date.now()) {
  const elapsed = nowMs - FRIDAY_2359_VN_ANCHOR_MS;
  const weekIndex = Math.floor(elapsed / WEEK_MS);
  const offsetInWeek = ((elapsed % WEEK_MS) + WEEK_MS) % WEEK_MS;
  const isActive = offsetInWeek < SALE_DURATION_MS;
  const remainingMs = isActive ? SALE_DURATION_MS - offsetInWeek : WEEK_MS - offsetInWeek;
  const totalSeconds = Math.max(0, Math.floor(remainingMs / 1000));

  const days = Math.floor(totalSeconds / 86400);
  const hours = Math.floor((totalSeconds % 86400) / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  const seconds = totalSeconds % 60;

  // When Sunday 23:59 passes, rotationSeed advances immediately to next week's random selection
  const rotationSeed = isActive ? weekIndex : weekIndex + 1;

  return {
    isActive,
    rotationSeed,
    days: String(days).padStart(2, '0'),
    hours: String(hours).padStart(2, '0'),
    minutes: String(minutes).padStart(2, '0'),
    seconds: String(seconds).padStart(2, '0'),
  };
}

// Deterministic PRNG (Mulberry32) so every user sees the same weekly random rotation
function mulberry32(seed) {
  let a = seed >>> 0;
  return function next() {
    a |= 0;
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

export function pickWeeklyHotSaleProducts(products = [], rotationSeed = 1, count = 4) {
  if (!Array.isArray(products) || products.length === 0) return [];
  const pool = [...products].sort((a, b) => Number(a.id) - Number(b.id));
  const rand = mulberry32(rotationSeed * 2654435761);

  for (let i = pool.length - 1; i > 0; i -= 1) {
    const j = Math.floor(rand() * (i + 1));
    [pool[i], pool[j]] = [pool[j], pool[i]];
  }

  return pool.slice(0, Math.min(count, pool.length)).map((product, idx) => {
    // Deterministic Hot Sale discount (8% - 15%) for each selected weekend product
    const discountPercent = 8 + Math.floor(rand() * 8);
    const basePrice = Number(product.basePrice || 0);
    const hotSalePrice = Math.max(
      0,
      Math.round((basePrice * (100 - discountPercent)) / 100 / 1000) * 1000
    );
    return {
      product,
      hotSaleMeta: {
        slot: idx + 1,
        discountPercent,
        hotSalePrice,
      },
    };
  });
}
