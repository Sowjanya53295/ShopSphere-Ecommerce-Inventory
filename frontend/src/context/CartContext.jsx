
import {
  createContext,
  useContext,
  useEffect,
  useState,
  useCallback
} from 'react';

import {
  getCart,
  addToCartAPI,
  updateCartItemAPI,
  removeCartItemAPI,
  clearCartAPI
} from '../services/cartService';

import { useAuth } from './AuthContext';

const CartContext = createContext(null);

export function CartProvider({ children }) {
  const { isAuthenticated } = useAuth();

  const [cartItems, setCartItems] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  // Load saved cart from backend
  const loadCart = useCallback(async () => {
    if (!isAuthenticated) {
      setCartItems([]);
      setError('');
      return;
    }

    try {
      setLoading(true);
      setError('');

      const data = await getCart();

      if (!Array.isArray(data)) {
        throw new Error('Invalid cart response received from server.');
      }

      setCartItems(data);
      return data;
    } catch (err) {
      setError(err.message || 'Unable to load cart.');
      throw err;
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    loadCart().catch(() => {
      // The error is already stored in context.
    });
  }, [loadCart]);

  // Add product
  const addToCart = async (product) => {
    if (!isAuthenticated) {
      throw new Error('Please login before adding products to your cart.');
    }

    try {
      setError('');
      await addToCartAPI(product.id, 1);
      await loadCart();
    } catch (err) {
      setError(err.message || 'Unable to add product.');
      throw err;
    }
  };

  // Increase quantity
  const increaseQuantity = async (itemId) => {
    const item = cartItems.find(item => item.id === itemId);
    if (!item) return;

    try {
      setError('');
      await updateCartItemAPI(itemId, item.quantity + 1);
      await loadCart();
    } catch (err) {
      setError(err.message || 'Unable to update quantity.');
      throw err;
    }
  };

  // Decrease quantity
  const decreaseQuantity = async (itemId) => {
    const item = cartItems.find(item => item.id === itemId);
    if (!item) return;

    if (item.quantity <= 1) {
      await removeFromCart(itemId);
      return;
    }

    try {
      setError('');
      await updateCartItemAPI(itemId, item.quantity - 1);
      await loadCart();
    } catch (err) {
      setError(err.message || 'Unable to update quantity.');
      throw err;
    }
  };

  // Remove one item
  const removeFromCart = async (itemId) => {
    try {
      setError('');
      await removeCartItemAPI(itemId);
      await loadCart();
    } catch (err) {
      setError(err.message || 'Unable to remove product.');
      throw err;
    }
  };

  // Clear complete cart
  const clearCart = async () => {
    try {
      setError('');
      await clearCartAPI();
      setCartItems([]);
    } catch (err) {
      setError(err.message || 'Unable to clear cart.');
      throw err;
    }
  };

  const cartCount = cartItems.reduce(
    (total, item) => total + Number(item.quantity || 0),
    0
  );

  const cartTotal = cartItems.reduce(
    (total, item) =>
      total + Number(
        item.totalPrice ?? Number(item.price) * Number(item.quantity)
      ),
    0
  );

  return (
    <CartContext.Provider
      value={{
        cartItems,
        cartCount,
        cartTotal,
        loading,
        error,
        addToCart,
        increaseQuantity,
        decreaseQuantity,
        removeFromCart,
        clearCart,
        loadCart
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const context = useContext(CartContext);

  if (!context) {
    throw new Error('useCart must be used inside CartProvider');
  }

  return context;
}
