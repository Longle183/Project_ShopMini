import React from 'react';
import { Link } from 'react-router-dom';
import { FALLBACK_IMAGE, formatVnd } from '../api/client';

export default function ProductCard({ product }) {
  return (
    <Link to={`/products/${product.id}`} className="product-card">
      <div className="product-thumb-wrap">
        <img
          src={product.thumbnailUrl || FALLBACK_IMAGE}
          alt={product.name}
          className="product-thumb"
          loading="lazy"
          onError={(e) => {
            e.currentTarget.onerror = null;
            e.currentTarget.src = FALLBACK_IMAGE;
          }}
        />
      </div>
      <div className="product-body">
        <div className="product-meta">
          {product.categoryName && <span className="badge badge-primary">{product.categoryName}</span>}
          {product.brandName && <span className="badge badge-muted">{product.brandName}</span>}
        </div>
        <h3 className="product-name">{product.name}</h3>
        <div className="product-price">{formatVnd(product.basePrice)}</div>
      </div>
    </Link>
  );
}
