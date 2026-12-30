import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { api } from '../api/client';
import { useAuth } from './AuthContext';

const CartContext = createContext(null);

const EMPTY_CART = { items: [], totalItems: 0, totalAmount: 0 };

export function CartProvider({ children }) {
  const { user } = useAuth();
  const [cart, setCart] = useState(EMPTY_CART);
  const [loading, setLoading] = useState(false);

  const fetchCart = useCallback(async () => {
    if (!user) {
      setCart(EMPTY_CART);
      return;
    }
    setLoading(true);
    try {
      const { data } = await api.get('/api/v1/cart');
      setCart(data || EMPTY_CART);
    } catch {
      setCart(EMPTY_CART);
    } finally {
      setLoading(false);
    }
  }, [user]);

  useEffect(() => {
    fetchCart();
  }, [fetchCart]);

  const addItem = async (variantId, quantity = 1) => {
    const { data } = await api.post('/api/v1/cart/items', { variantId, quantity });
    setCart(data || EMPTY_CART);
    return data;
  };

  const updateItem = async (variantId, quantity) => {
    const { data } = await api.put(`/api/v1/cart/items/${variantId}`, { quantity });
    setCart(data || EMPTY_CART);
    return data;
  };

  const removeItem = async (variantId) => {
    const { data } = await api.delete(`/api/v1/cart/items/${variantId}`);
    setCart(data || EMPTY_CART);
    return data;
  };

  const clearCart = async () => {
    await api.delete('/api/v1/cart');
    setCart(EMPTY_CART);
  };

  return (
    <CartContext.Provider
      value={{
        cart,
        loading,
        fetchCart,
        addItem,
        updateItem,
        removeItem,
        clearCart,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used inside CartProvider');
  return ctx;
}
