import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';

import { useAuth } from '../context/AuthContext';

import {
  getCustomerOrders,
  cancelOrder
} from '../services/orderService';

function formatCurrency(value) {
  return `\u20B9${Number(value || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })}`;
}

function Orders() {
  const { user } = useAuth();

  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [cancellingId, setCancellingId] = useState(null);

  const fetchOrders = useCallback(async () => {
    try {
      setLoading(true);
      setError('');

      const data = await getCustomerOrders();
      setOrders(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || 'Unable to load orders.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (user) {
      fetchOrders();
    } else {
      setLoading(false);
    }
  }, [user, fetchOrders]);

  const handleCancelOrder = async (orderId) => {
    const confirmed = window.confirm(
      'Are you sure you want to cancel this order?'
    );

    if (!confirmed) return;

    try {
      setCancellingId(orderId);
      setError('');

      await cancelOrder(orderId);
      await fetchOrders();
    } catch (err) {
      setError(err.message || 'Unable to cancel order.');
    } finally {
      setCancellingId(null);
    }
  };

  if (loading) {
    return (
      <div className="page-container">
        <h2>Loading your orders...</h2>
      </div>
    );
  }

  if (!user) {
    return (
      <div className="page-container">
        <h2>Please login to view your orders.</h2>
        <Link to="/login">Login</Link>
      </div>
    );
  }

  return (
    <div className="page-container">
      <h2>My Orders</h2>

      {error && (
        <p className="error-message" role="alert">
          {error}
        </p>
      )}

      {orders.length === 0 ? (
        <div>
          <p>You have not placed any orders yet.</p>
          <Link to="/products">Continue Shopping</Link>
        </div>
      ) : (
        <div className="orders-list">
          {orders.map((order) => (
            <div className="order-card" key={order.id}>
              <h3>Order #{order.id}</h3>

              <p>
                <strong>Date:</strong>{' '}
                {order.createdAt
                  ? new Date(order.createdAt).toLocaleString('en-IN')
                  : 'Not available'}
              </p>

              <p>
                <strong>Status:</strong> {order.status}
              </p>

              <p>
                <strong>Total:</strong> {formatCurrency(order.totalAmount)}
              </p>

              <p>
                <strong>Payment:</strong>{' '}
                {order.paymentMethod || 'N/A'}
              </p>

              <p>
                <strong>Delivery:</strong>{' '}
                {[
                  order.addressLine,
                  order.city,
                  order.state,
                  order.postalCode,
                  order.country
                ].filter(Boolean).join(', ') || 'Not available'}
              </p>

              <h4>Products</h4>

              {Array.isArray(order.items) && order.items.length > 0 ? (
                order.items.map((item) => (
                  <div key={item.id ?? item.productId}>
                    <p>
                      {item.productName} × {item.quantity}
                    </p>
                  </div>
                ))
              ) : (
                <p>No products found.</p>
              )}

              <Link to={`/orders/${order.id}`}>
                View Order Details
              </Link>

              {order.status === 'PLACED' && (
                <button
                  type="button"
                  onClick={() => handleCancelOrder(order.id)}
                  disabled={cancellingId === order.id}
                >
                  {cancellingId === order.id
                    ? 'Cancelling...'
                    : 'Cancel Order'}
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default Orders;
