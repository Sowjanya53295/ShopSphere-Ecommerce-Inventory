
import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';

import { getOrderById } from '../services/orderService';
import { useCart } from '../context/CartContext';

function formatPrice(amount) {
  return '\u20B9' + Number(amount || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
}

function OrderSuccess() {
  const { orderId } = useParams();
  const { loadCart } = useCart();

  const [order, setOrder] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;

    const fetchOrder = async () => {
      try {
        setLoading(true);
        setError('');

        const data = await getOrderById(orderId);

        if (!active) return;

        setOrder(data);
      } catch (err) {
        if (active) {
          setError(err.message || 'Unable to load order details.');
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }

      // Refresh cart separately. A cart failure must not hide the order.
      if (active) {
        try {
          await loadCart();
        } catch {
          // CartContext already stores the cart error.
        }
      }
    };

    if (orderId && /^[0-9]+$/.test(orderId)) {
      fetchOrder();
    } else {
      setError('Invalid order ID.');
      setLoading(false);
    }

    return () => {
      active = false;
    };
  }, [orderId, loadCart]);

  if (loading) {
    return (
      <div className="order-success-page">
        <h2>Loading order details...</h2>
      </div>
    );
  }

  if (error || !order) {
    return (
      <div className="order-success-page">
        <h1>Unable to load order</h1>
        <p style={{ color: 'red' }}>
          {error || 'Order not found.'}
        </p>
        <Link to="/orders">View My Orders</Link>
      </div>
    );
  }

  const isCancelled = order.status === 'CANCELLED';

  return (
    <div className="order-success-page">
      <div className="success-message">
        <h1>
          {isCancelled ? 'Order Cancelled' : 'Order Details'}
        </h1>

        <p>
          {isCancelled
            ? 'This order has been cancelled.'
            : 'Thank you for shopping with ShopSphere.'}
        </p>
      </div>

      <div className="order-details">
        <h2>Order Information</h2>

        <p><strong>Order ID:</strong> {order.id}</p>
        <p><strong>Email:</strong> {order.userEmail || 'Not available'}</p>
        <p>
          <strong>Order Status:</strong>{' '}
          <span className="order-status">{order.status}</span>
        </p>
        <p>
          <strong>Order Date:</strong>{' '}
          {order.createdAt
            ? new Date(order.createdAt).toLocaleString()
            : 'Not available'}
        </p>

        <h2>Delivery Address</h2>

        <p><strong>Name:</strong> {order.customerName || 'Not available'}</p>
        <p><strong>Phone:</strong> {order.phoneNumber || 'Not available'}</p>
        <p><strong>Address:</strong> {order.addressLine || 'Not available'}</p>
        <p><strong>City:</strong> {order.city || 'Not available'}</p>
        <p><strong>State:</strong> {order.state || 'Not available'}</p>
        <p><strong>PIN Code:</strong> {order.postalCode || 'Not available'}</p>
        <p><strong>Country:</strong> {order.country || 'Not available'}</p>

        <h2>Payment Information</h2>

        <p>
          <strong>Payment Method:</strong>{' '}
          {order.paymentMethod === 'COD'
            ? 'Cash on Delivery'
            : order.paymentMethod || 'Not available'}
        </p>

        <h2>Ordered Products</h2>

        {Array.isArray(order.items) && order.items.length > 0 ? (
          order.items.map((item) => (
            <div className="order-item" key={item.id ?? item.productId}>
              <h3>{item.productName || 'Product not available'}</h3>
              <p>Quantity: {item.quantity ?? 'Not available'}</p>
              <p>Price: {formatPrice(item.price)}</p>
              <p>Subtotal: {formatPrice(item.subtotal)}</p>
            </div>
          ))
        ) : (
          <p>No order items found.</p>
        )}

        <h2>
          Total Amount: {formatPrice(order.totalAmount)}
        </h2>
      </div>

      <div className="order-actions">
        <Link to="/products" className="shop-now-btn">
          Continue Shopping
        </Link>

        <Link to="/orders" className="view-orders-btn">
          View My Orders
        </Link>
      </div>
    </div>
  );
}

export default OrderSuccess;
