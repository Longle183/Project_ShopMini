import React, { useEffect, useMemo, useState, useCallback } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import ProductCard from '../components/ProductCard';
import { getHotSaleState, pickWeeklyHotSaleProducts } from '../utils/hotSale';

const HERO_SLIDES = [
  {
    id: 'iphone',
    tabTitle: 'IPHONE 16 PRO MAX',
    tabSub: 'Chính hãng VN/A · Titan',
    eyebrow: 'FLAGSHIP MỚI NHẤT',
    title: 'iPhone 16 Pro Max Chính Hãng',
    desc: 'Khung Titan bền bỉ, chip A18 Pro mạnh mẽ. Nhập mã SHOPMINI10 giảm thêm 10% tối đa 500.000 ₫.',
    ctaText: 'Xem điện thoại',
    searchKeyword: 'iPhone',
    gradient: 'linear-gradient(135deg, #0f172a 0%, #1e3a8a 55%, #0284c7 100%)',
    image: 'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?auto=format&fit=crop&w=600&q=80',
  },
  {
    id: 'macbook',
    tabTitle: 'MACBOOK AIR M3',
    tabSub: 'Pin 18 giờ · Siêu mỏng',
    eyebrow: 'ƯU ĐÃI LAPTOP',
    title: 'MacBook Air M3 13 inch',
    desc: 'Hiệu năng bứt phá cho học tập & lập trình. Trả góp 0%, giao nhanh 2 giờ nội thành.',
    ctaText: 'Xem laptop',
    searchKeyword: 'MacBook',
    gradient: 'linear-gradient(135deg, #0f172a 0%, #1e3a8a 60%, #2563eb 100%)',
    image: 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80',
  },
  {
    id: 'galaxy',
    tabTitle: 'GALAXY S24 ULTRA',
    tabSub: 'Quyền năng Galaxy AI',
    eyebrow: 'DEAL HOT SAMSUNG',
    title: 'Samsung Galaxy S24 Ultra',
    desc: 'Camera zoom 5x sắc nét, bút S Pen tích hợp, giá ưu đãi đặc biệt cuối tuần.',
    ctaText: 'Khám phá ngay',
    searchKeyword: 'Samsung',
    gradient: 'linear-gradient(135deg, #312e81 0%, #5b21b6 55%, #9333ea 100%)',
    image: 'https://images.unsplash.com/photo-1610945415295-d9bbf067e59c?auto=format&fit=crop&w=600&q=80',
  },
  {
    id: 'sony',
    tabTitle: 'SONY WH-1000XM5',
    tabSub: 'Chống ồn đỉnh cao',
    eyebrow: 'ÂM THANH CHÍNH HÃNG',
    title: 'Tai nghe Sony & AirPods Pro 2',
    desc: 'Âm thanh sống động, chống ồn chủ động hàng đầu. Nhập GIAM50K giảm ngay 50.000 ₫.',
    ctaText: 'Xem phụ kiện',
    searchKeyword: 'Tai nghe',
    gradient: 'linear-gradient(135deg, #0f172a 0%, #1e293b 55%, #0f766e 100%)',
    image: 'https://images.unsplash.com/photo-1618366712010-f4ae9c647dcb?auto=format&fit=crop&w=600&q=80',
  },
];

function useWeeklyHotSale() {
  const [saleState, setSaleState] = useState(() => getHotSaleState());

  useEffect(() => {
    const timer = setInterval(() => {
      setSaleState(getHotSaleState());
    }, 1000);
    return () => clearInterval(timer);
  }, []);

  return saleState;
}

export default function HomePage() {
  const { user } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [brands, setBrands] = useState([]);
  const [brandId, setBrandId] = useState('');
  const [sortBy, setSortBy] = useState('default');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [activeSlide, setActiveSlide] = useState(0);
  const [copiedCode, setCopiedCode] = useState('');

  const keyword = searchParams.get('keyword') || '';
  const categoryId = searchParams.get('categoryId') || '';
  const hotSale = useWeeklyHotSale();

  useEffect(() => {
    const interval = setInterval(() => {
      setActiveSlide((prev) => (prev + 1) % HERO_SLIDES.length);
    }, 5500);
    return () => clearInterval(interval);
  }, []);

  useEffect(() => {
    Promise.all([
      api.get('/api/v1/categories', { skipAuth: true }),
      api.get('/api/v1/brands', { skipAuth: true }),
    ])
      .then(([catRes, brandRes]) => {
        setCategories(catRes.data || []);
        setBrands(brandRes.data || []);
      })
      .catch(() => {});
  }, []);

  const fetchProducts = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = new URLSearchParams();
      params.set('page', String(page));
      params.set('size', '12');
      if (keyword.trim()) params.set('keyword', keyword.trim());
      if (categoryId) params.set('categoryId', categoryId);
      if (brandId) params.set('brandId', brandId);

      const { data } = await api.get(`/api/v1/products?${params.toString()}`, { skipAuth: true });
      setProducts(data?.content || []);
      setTotalPages(data?.totalPages || 0);
      setTotalElements(data?.totalElements || 0);
    } catch (err) {
      setError(err.message || 'Không thể tải danh sách sản phẩm');
    } finally {
      setLoading(false);
    }
  }, [page, keyword, categoryId, brandId]);

  useEffect(() => {
    fetchProducts();
  }, [fetchProducts]);

  const sortedProducts = useMemo(() => {
    const list = [...products];
    if (sortBy === 'price_asc') {
      list.sort((a, b) => Number(a.basePrice || 0) - Number(b.basePrice || 0));
    } else if (sortBy === 'price_desc') {
      list.sort((a, b) => Number(b.basePrice || 0) - Number(a.basePrice || 0));
    }
    return list;
  }, [products, sortBy]);

  const flashSaleItems = useMemo(
    () => pickWeeklyHotSaleProducts(products, hotSale.rotationSeed, 4),
    [products, hotSale.rotationSeed]
  );

  const selectCategory = (id) => {
    const next = new URLSearchParams(searchParams);
    if (id) next.set('categoryId', String(id));
    else next.delete('categoryId');
    setSearchParams(next);
    setPage(0);
  };

  const applySlideSearch = (kw) => {
    const next = new URLSearchParams();
    next.set('keyword', kw);
    setSearchParams(next);
    setBrandId('');
    setPage(0);
  };

  const handleReset = () => {
    setSearchParams({});
    setBrandId('');
    setSortBy('default');
    setPage(0);
  };

  const handleCopyCode = (code) => {
    if (navigator.clipboard) {
      navigator.clipboard.writeText(code).catch(() => {});
    }
    setCopiedCode(code);
    setTimeout(() => setCopiedCode(''), 2000);
  };

  const currentSlide = HERO_SLIDES[activeSlide];
  const isFiltering = Boolean(keyword || categoryId || brandId);

  return (
    <div>
      {/* Mobile quick category strip (visible when sidebar hides on mobile) */}
      {!keyword && categories.length > 0 && (
        <div className="mobile-cat-strip">
          <button
            type="button"
            className={`filter-pill${!categoryId ? ' active' : ''}`}
            onClick={() => selectCategory('')}
          >
            Tất cả
          </button>
          {categories.map((cat) => (
            <button
              key={`mob-${cat.id}`}
              type="button"
              className={`filter-pill${String(categoryId) === String(cat.id) ? ' active' : ''}`}
              onClick={() => selectCategory(cat.id)}
            >
              {cat.name}
            </button>
          ))}
        </div>
      )}

      {!keyword && (
        <section className="cps-hero-grid">
          {/* Cột trái: Menu danh mục */}
          <aside className="cps-cat-sidebar">
            <div className="cps-cat-sidebar-title">Danh mục nổi bật</div>
            <button
              type="button"
              className={`cps-cat-item${!categoryId ? ' active' : ''}`}
              onClick={() => selectCategory('')}
            >
              <span className="cps-cat-item-left">
                <span className="cps-cat-icon">★</span>
                <span>Tất cả sản phẩm</span>
              </span>
              <span>›</span>
            </button>
            {categories.map((cat) => (
              <button
                key={cat.id}
                type="button"
                className={`cps-cat-item${String(categoryId) === String(cat.id) ? ' active' : ''}`}
                onClick={() => selectCategory(cat.id)}
              >
                <span className="cps-cat-item-left">
                  <span className="cps-cat-icon">▪</span>
                  <span>{cat.name}</span>
                </span>
                <span>›</span>
              </button>
            ))}
          </aside>

          {/* Cột giữa: Slider có thanh tab + 3 mini-banner */}
          <div className="cps-hero-center">
            <div className="cps-slider-card">
              <div className="cps-slider-tabs">
                {HERO_SLIDES.map((slide, idx) => (
                  <button
                    key={slide.id}
                    type="button"
                    className={`cps-slider-tab${activeSlide === idx ? ' active' : ''}`}
                    onClick={() => setActiveSlide(idx)}
                  >
                    <div className="cps-slider-tab-title">{slide.tabTitle}</div>
                    <div className="cps-slider-tab-sub">{slide.tabSub}</div>
                  </button>
                ))}
              </div>

              <div className="cps-slide-stage" style={{ background: currentSlide.gradient }}>
                <div className="cps-slide-content">
                  <span className="cps-slide-eyebrow">{currentSlide.eyebrow}</span>
                  <h2>{currentSlide.title}</h2>
                  <p>{currentSlide.desc}</p>
                  <button
                    type="button"
                    className="cps-slide-cta"
                    onClick={() => applySlideSearch(currentSlide.searchKeyword)}
                  >
                    {currentSlide.ctaText} →
                  </button>
                </div>
                <div className="cps-slide-visual">
                  <img src={currentSlide.image} alt={currentSlide.title} />
                </div>
              </div>
            </div>

            <div className="cps-mini-banners">
              <button
                type="button"
                className="cps-mini-banner"
                onClick={() => selectCategory(categories[0]?.id || '')}
              >
                <span className="cps-mini-banner-tag">ĐIỆN THOẠI HOT</span>
                <span className="cps-mini-banner-title">Lên đời Flagship 2026</span>
                <span className="cps-mini-banner-sub">Trả góp 0% · Giao nhanh 2H</span>
              </button>
              <button
                type="button"
                className="cps-mini-banner"
                onClick={() => selectCategory(categories[1]?.id || '')}
              >
                <span className="cps-mini-banner-tag">LAPTOP SINH VIÊN</span>
                <span className="cps-mini-banner-title">MacBook &amp; Galaxy Book</span>
                <span className="cps-mini-banner-sub">Giảm thêm đến 500.000 ₫</span>
              </button>
              <button
                type="button"
                className="cps-mini-banner"
                onClick={() => selectCategory(categories[2]?.id || '')}
              >
                <span className="cps-mini-banner-tag">PHỤ KIỆN CHÍNH HÃNG</span>
                <span className="cps-mini-banner-title">Tai nghe · Loa Bluetooth</span>
                <span className="cps-mini-banner-sub">Bảo hành 1 đổi 1 12 tháng</span>
              </button>
            </div>
          </div>

          {/* Cột phải: Thành viên + Voucher copy nhanh */}
          <aside className="cps-hero-right">
            <div className="cps-member-card">
              <div className="cps-member-header">
                <div className="cps-member-avatar">
                  {user ? (user.fullName || user.email || 'U').charAt(0).toUpperCase() : 'SM'}
                </div>
                <div>
                  <div style={{ fontWeight: 800, fontSize: '0.9rem' }}>
                    {user ? `Xin chào, ${user.fullName || user.email}` : 'Thành viên Shop Mini'}
                  </div>
                  <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                    {user ? 'Tích điểm & nhận mã ưu đãi riêng' : 'Đăng nhập để nhận ưu đãi 10%'}
                  </div>
                </div>
              </div>
              {user ? (
                <div style={{ display: 'flex', gap: 8 }}>
                  <Link to="/orders" className="btn btn-primary btn-sm" style={{ flex: 1 }}>
                    Đơn hàng
                  </Link>
                  <Link to="/profile" className="btn btn-secondary btn-sm" style={{ flex: 1 }}>
                    Hồ sơ
                  </Link>
                </div>
              ) : (
                <div style={{ display: 'flex', gap: 8 }}>
                  <Link to="/login" className="btn btn-primary btn-sm" style={{ flex: 1 }}>
                    Đăng nhập
                  </Link>
                  <Link to="/register" className="btn btn-outline-primary btn-sm" style={{ flex: 1 }}>
                    Đăng ký
                  </Link>
                </div>
              )}
            </div>

            <div className="cps-voucher-card">
              <div>
                <div className="cps-voucher-code">SHOPMINI10</div>
                <div className="cps-voucher-desc">Giảm 10% tối đa 500k (đơn từ 500k)</div>
              </div>
              <button
                type="button"
                className="cps-copy-btn"
                onClick={() => handleCopyCode('SHOPMINI10')}
              >
                {copiedCode === 'SHOPMINI10' ? 'Đã chép ✓' : 'Chép mã'}
              </button>
            </div>

            <div className="cps-voucher-card">
              <div>
                <div className="cps-voucher-code">GIAM50K</div>
                <div className="cps-voucher-desc">Giảm thẳng 50.000 ₫ (đơn từ 300k)</div>
              </div>
              <button
                type="button"
                className="cps-copy-btn"
                onClick={() => handleCopyCode('GIAM50K')}
              >
                {copiedCode === 'GIAM50K' ? 'Đã chép ✓' : 'Chép mã'}
              </button>
            </div>

            <div className="cps-member-card" style={{ background: 'var(--blue-soft)', borderColor: '#bfdbfe' }}>
              <div style={{ fontWeight: 800, fontSize: '0.84rem', color: 'var(--blue)' }}>
                ⚡ Giao nhanh 2 giờ · Thanh toán linh hoạt
              </div>
              <div style={{ fontSize: '0.75rem', color: 'var(--text-secondary)', marginTop: 4 }}>
                Hỗ trợ COD toàn quốc &amp; thanh toán Online xác nhận tức thì.
              </div>
            </div>
          </aside>
        </section>
      )}

      {/* HOT SALE CUỐI TUẦN (Theo thời gian thực: 23:59 Thứ 6 -> 23:59 Chủ Nhật) */}
      {!isFiltering && !loading && flashSaleItems.length > 0 && (
        <section className="flash-sale-box">
          <div className="flash-sale-header">
            <div>
              <div className="flash-sale-title">
                <span>🔥 HOT SALE CUỐI TUẦN</span>
                <span
                  style={{
                    fontSize: '0.72rem',
                    fontWeight: 800,
                    padding: '3px 9px',
                    borderRadius: 999,
                    background: hotSale.isActive ? '#22c55e' : 'rgba(255,255,255,0.18)',
                    color: '#fff',
                    textTransform: 'none',
                  }}
                >
                  {hotSale.isActive ? 'Đang diễn ra' : 'Sắp mở bán (23:59 T6 – 23:59 CN)'}
                </span>
              </div>
              <div style={{ fontSize: '0.78rem', color: 'rgba(255,255,255,0.86)', marginTop: 4 }}>
                {hotSale.isActive
                  ? 'Giảm giá trực tiếp từ 23:59 Thứ 6 đến 23:59 Chủ Nhật · Hết giờ tự đổi sản phẩm tuần mới!'
                  : 'Sản phẩm Hot Sale tuần tới đã sẵn sàng — tự động mở giảm giá lúc 23:59 Thứ 6!'}
              </div>
            </div>
            <div className="flash-countdown">
              <span>{hotSale.isActive ? 'KẾT THÚC SAU:' : 'BẮT ĐẦU SAU:'}</span>
              <span className="countdown-box" title="Ngày">{hotSale.days}d</span>
              <span>:</span>
              <span className="countdown-box" title="Giờ">{hotSale.hours}</span>
              <span>:</span>
              <span className="countdown-box" title="Phút">{hotSale.minutes}</span>
              <span>:</span>
              <span className="countdown-box" title="Giây">{hotSale.seconds}</span>
            </div>
          </div>
          <div className="flash-sale-grid">
            {flashSaleItems.map(({ product, hotSaleMeta }) => (
              <ProductCard
                key={`hot-${hotSale.rotationSeed}-${product.id}`}
                product={product}
                hotSale={{
                  isActive: hotSale.isActive,
                  discountPercent: hotSaleMeta.discountPercent,
                  hotSalePrice: hotSaleMeta.hotSalePrice,
                }}
              />
            ))}
          </div>
        </section>
      )}

      {/* Thanh lọc thương hiệu dạng Pill + Sắp xếp */}
      <section className="catalog-toolbar">
        <div className="catalog-toolbar-top">
          <h2>
            {keyword
              ? `Kết quả tìm kiếm cho "${keyword}"`
              : categoryId
                ? categories.find((c) => String(c.id) === String(categoryId))?.name || 'Sản phẩm'
                : 'Sản phẩm nổi bật'}
            <span style={{ fontWeight: 500, fontSize: '0.88rem', color: 'var(--text-muted)', marginLeft: 8, textTransform: 'none' }}>
              ({totalElements} sản phẩm)
            </span>
          </h2>

          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
            <select
              id="sort-select"
              name="sortBy"
              className="select"
              style={{ width: 'auto', padding: '7px 12px', fontSize: '0.84rem' }}
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value)}
            >
              <option value="default">Sắp xếp: Nổi bật</option>
              <option value="price_asc">Giá: Thấp → Cao</option>
              <option value="price_desc">Giá: Cao → Thấp</option>
            </select>

            {isFiltering && (
              <button type="button" className="btn btn-secondary btn-sm" onClick={handleReset}>
                Xóa bộ lọc
              </button>
            )}
          </div>
        </div>

        <div className="pill-row">
          <span style={{ fontSize: '0.8rem', fontWeight: 700, color: 'var(--text-muted)' }}>
            Thương hiệu:
          </span>
          <button
            type="button"
            className={`filter-pill${!brandId ? ' active' : ''}`}
            onClick={() => {
              setBrandId('');
              setPage(0);
            }}
          >
            Tất cả
          </button>
          {brands.map((b) => (
            <button
              key={b.id}
              type="button"
              className={`filter-pill${String(brandId) === String(b.id) ? ' active' : ''}`}
              onClick={() => {
                setBrandId(String(b.id));
                setPage(0);
              }}
            >
              {b.name}
            </button>
          ))}
        </div>
      </section>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <div className="empty-state">Đang tải sản phẩm...</div>
      ) : sortedProducts.length === 0 ? (
        <div className="card empty-state">
          <p>Không tìm thấy sản phẩm phù hợp với bộ lọc hiện tại.</p>
          <button type="button" className="btn btn-primary" onClick={handleReset}>
            Xem tất cả sản phẩm
          </button>
        </div>
      ) : (
        <>
          <div className="product-grid">
            {sortedProducts.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>

          {totalPages > 1 && (
            <div className="pagination">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
              >
                ← Trang trước
              </button>
              <span style={{ fontWeight: 600, fontSize: '0.9rem' }}>
                Trang {page + 1} / {totalPages}
              </span>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Trang sau →
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
