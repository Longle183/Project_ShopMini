import React, { useEffect, useState, useCallback } from 'react';
import { api } from '../api/client';
import ProductCard from '../components/ProductCard';

export default function HomePage() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [brands, setBrands] = useState([]);
  const [keyword, setKeyword] = useState('');
  const [searchInput, setSearchInput] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [brandId, setBrandId] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([
      api.get('/api/v1/categories', { skipAuth: true }),
      api.get('/api/v1/brands', { skipAuth: true }),
    ])
      .then(([catRes, brandRes]) => {
        setCategories(catRes.data || []);
        setBrands(brandRes.data || []);
      })
      .catch(() => {
        // Non-blocking filter load error
      });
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

  const handleSearch = (e) => {
    e.preventDefault();
    setPage(0);
    setKeyword(searchInput);
  };

  const handleReset = () => {
    setSearchInput('');
    setKeyword('');
    setCategoryId('');
    setBrandId('');
    setPage(0);
  };

  return (
    <div>
      <section className="hero">
        <div>
          <h1>Mua sắm tiện lợi cùng Shop Mini</h1>
          <p>
            Sản phẩm chính hãng, giá niêm yết rõ ràng bằng VNĐ, đặt hàng nhanh chóng với COD hoặc
            thanh toán trực tuyến an toàn.
          </p>
          <div className="hero-tags">
            <span className="hero-tag">Mã giảm 10%: SHOPMINI10</span>
            <span className="hero-tag">Giảm ngay 50.000 ₫: GIAM50K</span>
            <span className="hero-tag">Giao hàng toàn quốc</span>
          </div>
        </div>
      </section>

      <form className="filter-bar card" onSubmit={handleSearch}>
        <input
          type="text"
          className="input"
          placeholder="Tìm kiếm sản phẩm theo tên..."
          value={searchInput}
          onChange={(e) => setSearchInput(e.target.value)}
        />
        <select
          className="select"
          value={categoryId}
          onChange={(e) => {
            setCategoryId(e.target.value);
            setPage(0);
          }}
        >
          <option value="">Tất cả danh mục</option>
          {categories.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
        <select
          className="select"
          value={brandId}
          onChange={(e) => {
            setBrandId(e.target.value);
            setPage(0);
          }}
        >
          <option value="">Tất cả thương hiệu</option>
          {brands.map((b) => (
            <option key={b.id} value={b.id}>
              {b.name}
            </option>
          ))}
        </select>
        <div style={{ display: 'flex', gap: 8 }}>
          <button type="submit" className="btn btn-primary">
            Tìm kiếm
          </button>
          {(keyword || categoryId || brandId) && (
            <button type="button" className="btn btn-secondary" onClick={handleReset}>
              Xóa lọc
            </button>
          )}
        </div>
      </form>

      <div className="section-header">
        <h2>Danh sách sản phẩm</h2>
        <span style={{ color: 'var(--text-muted)', fontSize: '0.9rem' }}>
          {totalElements} sản phẩm
        </span>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <div className="empty-state">Đang tải sản phẩm...</div>
      ) : products.length === 0 ? (
        <div className="card empty-state">
          Không tìm thấy sản phẩm phù hợp. Hãy thử từ khóa hoặc bộ lọc khác.
        </div>
      ) : (
        <>
          <div className="product-grid">
            {products.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>

          {totalPages > 1 && (
            <div className="pagination">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={page <= 0}
                onClick={() => setPage((p) => p - 1)}
              >
                Trang trước
              </button>
              <span style={{ fontSize: '0.9rem', color: 'var(--text-muted)' }}>
                Trang {page + 1} / {totalPages}
              </span>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Trang sau
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
