import { useState, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';

import { useCart } from '../context/CartContext';
import { useAuth } from '../context/AuthContext';

import { placeOrder } from '../services/orderService';
import {
  authorizePayment,
  initiatePayment
} from '../services/paymentService';

function Checkout() {
  const navigate = useNavigate();
  const { user } = useAuth();

  const {
    cartItems,
    cartCount,
    cartTotal,
    loading
  } = useCart();

  const idempotencyKeyRef = useRef(null);

  const [formData, setFormData] = useState({
    customerName: user?.name || '',
    phoneNumber: '',
    addressLine: '',
    city: '',
    state: '',
    postalCode: '',
    country: 'India',
    paymentMethod: 'COD'
  });

  const [simulatePaymentFailure, setSimulatePaymentFailure] =
    useState(false);

  const [placingOrder, setPlacingOrder] = useState(false);
  const [error, setError] = useState('');

  const handleChange = (e) => {
    const { name, value } = e.target;

    setFormData((previousData) => ({
      ...previousData,
      [name]: value
    }));

    if (name === 'paymentMethod' && value === 'COD') {
      setSimulatePaymentFailure(false);
    }
  };

  const handlePlaceOrder = async (e) => {
    e.preventDefault();

    if (placingOrder) return;

    if (!user?.email) {
      setError('Please login before placing an order.');
      return;
    }

    if (cartItems.length === 0) {
      setError('Your cart is empty.');
      return;
    }

    if (!/^[0-9]{10}$/.test(formData.phoneNumber)) {
      setError('Enter a valid 10-digit phone number.');
      return;
    }

    if (!/^[0-9]{6}$/.test(formData.postalCode)) {
      setError('Enter a valid 6-digit PIN code.');
      return;
    }

    if (
      !formData.customerName.trim() ||
      !formData.addressLine.trim() ||
      !formData.city.trim() ||
      !formData.state.trim() ||
      !formData.country.trim()
    ) {
      setError('Please complete all delivery details.');
      return;
    }

    try {
      setPlacingOrder(true);
      setError('');

      if (!idempotencyKeyRef.current) {
        idempotencyKeyRef.current = crypto.randomUUID();
      }

      // Step 1: Authorize online payment BEFORE creating the order.
      if (formData.paymentMethod !== 'COD') {
        const authorization = await authorizePayment({
          amount: cartTotal,
          paymentMethod: formData.paymentMethod,
          simulateFailure: simulatePaymentFailure
        });

        if (
          authorization?.authorizationStatus?.toUpperCase() !==
          'AUTHORIZED'
        ) {
          setError(
            authorization?.message ||
            'Payment was declined. No order was created.'
          );
          return;
        }
      }

      // Step 2: Create the order only after successful authorization.
      const orderData = {
        customerName: formData.customerName.trim(),
        phoneNumber: formData.phoneNumber.trim(),
        addressLine: formData.addressLine.trim(),
        city: formData.city.trim(),
        state: formData.state.trim(),
        postalCode: formData.postalCode.trim(),
        country: formData.country.trim(),
        paymentMethod: formData.paymentMethod
      };

      const order = await placeOrder(
        orderData,
        idempotencyKeyRef.current
      );

      if (!order?.id) {
        throw new Error(
          'Order response did not contain an order ID.'
        );
      }

      // COD does not require a separate payment request.
      if (formData.paymentMethod === 'COD') {
        navigate(`/order-success/${order.id}`);
        return;
      }

      // Step 3: Save payment against the created order.
      if (
        order.totalAmount === null ||
        order.totalAmount === undefined ||
        Number(order.totalAmount) <= 0
      ) {
        navigate(`/orders/${order.id}`, {
          state: {
            paymentMessage:
              'Your order was created, but its amount could not be verified. Please check the order details.'
          }
        });
        return;
      }

      try {
        const payment = await initiatePayment({
          orderId: order.id,
          amount: order.totalAmount,
          paymentMethod: formData.paymentMethod
        });

        if (
          payment?.paymentStatus?.toUpperCase() === 'SUCCESS'
        ) {
          navigate(`/order-success/${order.id}`);
          return;
        }

        navigate(`/orders/${order.id}`, {
          state: {
            paymentMessage:
              `Your order was created. Payment status: ${payment?.paymentStatus || 'UNKNOWN'}. Check the payment details before taking further action.`
          }
        });

      } catch (paymentError) {
        // Do not retry blindly. The payment request may have reached
        // the backend even if the frontend did not receive a response.
        navigate(`/orders/${order.id}`, {
          state: {
            paymentMessage:
              'Your order was created, but the payment result could not be confirmed. Do not submit another payment yet. Check the payment history for this order.'
          }
        });
      }

    } catch (err) {
      setError(err.message || 'Unable to place your order.');

      if (
        err.message?.includes('Previous checkout attempt failed')
      ) {
        idempotencyKeyRef.current = null;
      }

    } finally {
      setPlacingOrder(false);
    }
  };

  if (loading) {
    return (
      <div className="checkout-page">
        <h2>Loading checkout...</h2>
      </div>
    );
  }

  if (cartItems.length === 0) {
    return (
      <div className="checkout-page">
        <h1>Your cart is empty</h1>
        <p>Add products before proceeding to checkout.</p>
        <Link to="/products">Continue Shopping</Link>
      </div>
    );
  }

  return (
    <div className="checkout-page">
      <h1>Checkout</h1>

      <p>Enter your delivery details to complete your order.</p>

      {error && (
        <p style={{ color: 'red', marginBottom: '15px' }}>
          {error}
        </p>
      )}

      <div className="checkout-container">
        <form
          className="checkout-form"
          onSubmit={handlePlaceOrder}
        >
          <h2>Delivery Information</h2>

          <label>Customer Name</label>
          <input
            type="text"
            name="customerName"
            placeholder="Enter your full name"
            value={formData.customerName}
            onChange={handleChange}
            maxLength="100"
            required
          />

          <label>Email Address</label>
          <input
            type="email"
            value={user?.email || ''}
            readOnly
          />

          <label>Phone Number</label>
          <input
            type="tel"
            name="phoneNumber"
            placeholder="Enter 10-digit mobile number"
            value={formData.phoneNumber}
            onChange={handleChange}
            maxLength="10"
            pattern="[0-9]{10}"
            required
          />

          <label>Address</label>
          <textarea
            name="addressLine"
            placeholder="House number, street, area"
            value={formData.addressLine}
            onChange={handleChange}
            maxLength="255"
            rows="3"
            required
          />

          <label>City</label>
          <input
            type="text"
            name="city"
            placeholder="Enter city"
            value={formData.city}
            onChange={handleChange}
            required
          />

          <label>State</label>
          <input
            type="text"
            name="state"
            placeholder="Enter state"
            value={formData.state}
            onChange={handleChange}
            required
          />

          <label>PIN Code</label>
          <input
            type="text"
            name="postalCode"
            placeholder="Enter 6-digit PIN code"
            value={formData.postalCode}
            onChange={handleChange}
            maxLength="6"
            pattern="[0-9]{6}"
            required
          />

          <label>Country</label>
          <input
            type="text"
            name="country"
            value={formData.country}
            onChange={handleChange}
            required
          />

          <h2>Payment Method</h2>

          <div className="payment-option">
            <label>
              <input
                type="radio"
                name="paymentMethod"
                value="COD"
                checked={formData.paymentMethod === 'COD'}
                onChange={handleChange}
              />
              Cash on Delivery (COD)
            </label>
          </div>

          <div className="payment-option">
            <label>
              <input
                type="radio"
                name="paymentMethod"
                value="UPI"
                checked={formData.paymentMethod === 'UPI'}
                onChange={handleChange}
              />
              UPI
            </label>
          </div>

          <div className="payment-option">
            <label>
              <input
                type="radio"
                name="paymentMethod"
                value="CARD"
                checked={formData.paymentMethod === 'CARD'}
                onChange={handleChange}
              />
              Credit / Debit Card
            </label>
          </div>

          <div className="payment-option">
            <label>
              <input
                type="radio"
                name="paymentMethod"
                value="NET_BANKING"
                checked={formData.paymentMethod === 'NET_BANKING'}
                onChange={handleChange}
              />
              Net Banking
            </label>
          </div>

          {formData.paymentMethod !== 'COD' && (
            <div className="payment-option">
              <label>
                <input
                  type="checkbox"
                  checked={simulatePaymentFailure}
                  onChange={(e) =>
                    setSimulatePaymentFailure(e.target.checked)
                  }
                />
                Simulate payment decline (demo testing only)
              </label>
            </div>
          )}

          <p>
            {formData.paymentMethod === 'COD'
              ? 'Pay when your order is delivered.'
              : 'Demo payment only: this project simulates payment processing and does not transfer real money.'}
          </p>

          <button
            type="submit"
            disabled={placingOrder}
          >
            {placingOrder
              ? 'Processing...'
              : formData.paymentMethod === 'COD'
                ? 'Place Order'
                : 'Authorize Payment & Place Order'}
          </button>
        </form>

        <div className="checkout-summary">
          <h2>Order Summary</h2>

          <p>
            Total Items: <strong>{cartCount}</strong>
          </p>

          <p>
            Total Products: <strong>{cartItems.length}</strong>
          </p>

          {cartItems.map((item) => (
            <div className="checkout-item" key={item.id}>
              <div>
                <h3>{item.productName}</h3>
                <p>Quantity: {item.quantity}</p>
              </div>

              <strong>
                {'\u20B9'}
                {(
                  Number(item.price) * item.quantity
                ).toLocaleString('en-IN')}
              </strong>
            </div>
          ))}

          <h3>
            Total Amount: {'\u20B9'}
            {Number(cartTotal).toLocaleString('en-IN')}
          </h3>

          <Link to="/cart">Back to Cart</Link>
        </div>
      </div>
    </div>
  );
}

export default Checkout;