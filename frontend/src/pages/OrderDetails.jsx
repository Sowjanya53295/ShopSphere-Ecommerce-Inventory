import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getOrderById } from '../services/orderService';
import { getPaymentsByOrderId } from '../services/paymentService';
import Loader from '../components/Loader';

function formatCurrency(value) {
  return `\u20B9${Number(value || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })}`;
}

function formatDate(value) {
  return value ? new Date(value).toLocaleString('en-IN') : 'Not available';
}

function getStatusColor(status) {
  switch (String(status || '').toUpperCase()) {
    case 'SUCCESS':
      return '#15803d';
    case 'PENDING':
      return '#b45309';
    case 'FAILED':
      return '#b91c1c';
    default:
      return '#475569';
  }
}

function OrderDetails() {
  const { orderId } = useParams();

  const [order, setOrder] = useState(null);
  const [payments, setPayments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [paymentLoading, setPaymentLoading] = useState(false);
  const [error, setError] = useState('');
  const [paymentError, setPaymentError] = useState('');

  useEffect(() => {
    let active = true;

    async function loadOrder() {
      try {
        setLoading(true);
        setError('');

        const data = await getOrderById(orderId);

        if (active) {
          setOrder(data);
        }
      } catch (err) {
        if (active) {
          setError(err.message || 'Unable to load order details.');
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    if (orderId) {
      loadOrder();
    } else {
      setError('Order ID is missing.');
      setLoading(false);
    }

    return () => {
      active = false;
    };
  }, [orderId]);

  useEffect(() => {
    let active = true;

    async function loadPayments() {
      try {
        setPaymentLoading(true);
        setPaymentError('');

        const data = await getPaymentsByOrderId(orderId);

        if (active) {
          const records = Array.isArray(data) ? data : [];

          records.sort(
            (a, b) =>
              Number(b.attemptNumber || 0) -
              Number(a.attemptNumber || 0)
          );

          setPayments(records);
        }
      } catch (err) {
        if (active) {
          setPaymentError(
            err.message || 'Unable to load payment history.'
          );
        }
      } finally {
        if (active) {
          setPaymentLoading(false);
        }
      }
    }

    if (orderId) {
      loadPayments();
    }

    return () => {
      active = false;
    };
  }, [orderId]);

  if (loading) {
    return <Loader />;
  }

  if (error) {
    return (
      <div className="simple-page">
        <h1>Order Details</h1>
        <p role="alert" style={{ color: 'red' }}>{error}</p>
        <Link to="/orders">Back to My Orders</Link>
      </div>
    );
  }

  if (!order) {
    return (
      <div className="simple-page">
        <h1>Order Not Found</h1>
        <Link to="/orders">Back to My Orders</Link>
      </div>
    );
  }

  const items = Array.isArray(order.items) ? order.items : [];

  const addressParts = [
    order.customerName,
    order.phoneNumber,
    order.addressLine,
    [order.city, order.state, order.postalCode, order.country]
      .filter(Boolean)
      .join(', ')
  ].filter(Boolean);

  const hasAddress = addressParts.length > 0;

  return (
    <div className="simple-page">
      <h1>Order Details</h1>

      <section>
        <h2>Order Information</h2>
        <p><strong>Order ID:</strong> {order.id}</p>
        <p><strong>Status:</strong> {order.status || 'Not available'}</p>
        <p>
          <strong>Order Date:</strong>{' '}
          {formatDate(order.createdAt)}
        </p>
        <p>
          <strong>Payment Method:</strong>{' '}
          {order.paymentMethod || 'Not available'}
        </p>
        <p><strong>Total Amount:</strong> {formatCurrency(order.totalAmount)}</p>
      </section>

      <section style={{ marginTop: '25px' }}>
        <h2>Payment History</h2>

        {paymentLoading ? (
          <p>Loading payment history...</p>
        ) : paymentError ? (
          <p role="alert" style={{ color: 'red' }}>
            Payment history unavailable: {paymentError}
          </p>
        ) : payments.length === 0 ? (
          <p>No payment records found for this order.</p>
        ) : (
          <div>
            {payments.map((payment) => (
              <div
                key={payment.id}
                style={{
                  padding: '15px',
                  marginBottom: '12px',
                  border: '1px solid #ddd',
                  borderRadius: '8px'
                }}
              >
                <h3>Payment Attempt #{payment.attemptNumber}</h3>

                <p>
                  <strong>Status:</strong>{' '}
                  <span
                    style={{
                      color: getStatusColor(payment.paymentStatus),
                      fontWeight: 'bold'
                    }}
                  >
                    {payment.paymentStatus || 'Not available'}
                  </span>
                </p>

                <p>
                  <strong>Method:</strong>{' '}
                  {payment.paymentMethod || 'Not available'}
                </p>

                <p>
                  <strong>Amount:</strong>{' '}
                  {formatCurrency(payment.amount)}
                </p>

                <p>
                  <strong>Transaction Reference:</strong>{' '}
                  {payment.transactionId || 'Not available'}
                </p>

                <p>
                  <strong>Created:</strong>{' '}
                  {formatDate(payment.createdAt)}
                </p>

                <p>
                  <strong>Last Updated:</strong>{' '}
                  {formatDate(payment.updatedAt)}
                </p>

                {String(payment.paymentStatus).toUpperCase() === 'PENDING' && (
                  <p style={{ color: '#b45309' }}>
                    This payment is pending. Do not retry until its status
                    has been reconciled.
                  </p>
                )}
              </div>
            ))}
          </div>
        )}

        <p style={{ fontSize: '13px', color: '#666' }}>
          Payment records are displayed for information only.
          Transaction references do not independently prove bank settlement.
        </p>
      </section>

      <section style={{ marginTop: '25px' }}>
        <h2>Delivery Address</h2>

        {hasAddress ? (
          addressParts.map((part, index) => (
            <p key={index}>{part}</p>
          ))
        ) : (
          <p>Delivery address not available for this order.</p>
        )}
      </section>

      <section style={{ marginTop: '25px' }}>
        <h2>Order Items</h2>

        {items.length === 0 ? (
          <p>No items found for this order.</p>
        ) : (
          <div>
            {items.map((item) => (
              <div
                key={item.id ?? item.productId}
                style={{
                  padding: '15px 0',
                  borderBottom: '1px solid #ddd'
                }}
              >
                <h3>{item.productName || 'Product not available'}</h3>
                <p>Quantity: {item.quantity ?? 'Not available'}</p>
                <p>Price: {formatCurrency(item.price)}</p>
                <p>Subtotal: {formatCurrency(item.subtotal)}</p>
              </div>
            ))}
          </div>
        )}
      </section>

      <p style={{ marginTop: '25px' }}>
        <Link to="/orders">Back to My Orders</Link>
      </p>
    </div>
  );
}

export default OrderDetails;
