import { Link } from 'react-router-dom';
import { useCart } from '../context/CartContext';

function getProductImage(name = '') {
  const productName = name.toLowerCase();

  if (/headphone|earphone/.test(productName))
    return 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=700';

  if (/power\s*bank|powerbank/.test(productName))
    return 'https://www.digifon.ng/cdn/shop/articles/4_4.png?v=1722348540';

  if (/bluetooth\s*speaker|speaker/.test(productName))
    return 'https://www.gca-global.com/smart_editor/upload/202604171651362029299041.jpg';

  if (/webcam/.test(productName))
    return 'https://i.ebayimg.com/images/g/pC8AAeSwm~Fqurog/s-l960.jpg';

  if (/external\s*ssd|\bssd\b/.test(productName))
    return 'https://www.clove.co.uk/cdn/shop/files/5e118a3c28dc53bf0f7c8d809f659716_4f608287-3ebc-434b-b78d-15707544e41f_2048x.jpg?v=1717672599';

  if (/desk\s*lamp|led\s*lamp/.test(productName))
    return 'https://www.luzete.es/30464-large_default/lampara-de-mesa-led-65w-3000-6500k-blanca-thelma.jpg';

  if (/electric\s*kettle|kettle/.test(productName))
    return 'https://www.vishalmegamart.com/dw/image/v2/BGHT_PRD/on/demandware.static/-/Sites-vmm-gm-master-catalog/default/dw48124c56/images/large/1265006441.jpg?sh=900&sw=900';

  if (/mixer\s*grinder|mixer|grinder/.test(productName))
    return 'https://vguard.com/cdn/shop/files/Hero01_323fdadf-a360-4e8d-9353-e5a554cf9d16.jpg?v=1723789987';

  if (/air\s*fryer/.test(productName))
    return 'https://pngpix.com/images/hd/versatile-cooking-options-air-fryer-png-06272024-1dzqwcmwhsaqnqb1.jpg';

  if (/bedsheet|bed\s*sheet/.test(productName))
    return 'https://img.drz.lazcdn.com/static/bd/p/c5805368fcc9123ca0319ea7d25474ce.jpg_960x960q80.jpg_.webp';

  if (/t-shirt|tshirt/.test(productName))
    return 'https://www.foildirect.de/media/10/0f/7d/1680630086/st2100-whi.jpg';

  if (/running\s*shoes|shoes/.test(productName))
    return 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=700';

  if (/water\s*bottle|bottle/.test(productName))
    return 'https://img.drz.lazcdn.com/static/bd/p/f62a47bcd5a2aad3714451658228efea.jpg_720x720q80.jpg';

  if (/travel\s*suitcase|suitcase|luggage/.test(productName))
    return 'https://cdn.shopify.com/s/files/1/0553/4203/9248/files/2_d207a5e2-c7d6-4e65-aa31-c25d4015b17f.jpg?v=1736601457';

  if (/handbag/.test(productName))
    return 'https://images.unsplash.com/photo-1584917865442-de89df76afd3?w=700';

  if (/laptop|notebook/.test(productName))
    return 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=700';

  if (/iphone\s*16/.test(productName))
    return 'https://www.proshop.de/Images/915x900/3298410_d8d92df00c5d.png';

  if (/samsung.*tab|galaxy\s*tab|tablet/.test(productName))
    return 'https://www.price.com.hk/space/product/605000/605995_54bee6_0.png';
  if (/mobile|smartphone|\bphone\b/.test(productName))
    return 'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=700';

  if (/mouse/.test(productName))
    return 'https://images.unsplash.com/photo-1527814050087-3793815479db?w=700';

  if (/keyboard/.test(productName))
    return 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=700';

  if (/watch/.test(productName))
    return 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=700';

  if (/charger/.test(productName))
    return 'https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=700';

  if (/backpack/.test(productName))
    return 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=700';

  if (/floral\s*kurti|women'?s\s*floral\s*kurti/.test(productName)) {
    return 'https://yanchi.in/cdn/shop/files/pure-fine-cotton-print-kurti-622441.jpg?v=1750161548';
  }

  return 'https://images.unsplash.com/photo-1498049794561-7780e7231661?w=700';
}

function formatPrice(amount) {
  return '\u20B9' + Number(amount || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
}

function Cart() {
  const {
    cartItems,
    cartCount,
    cartTotal,
    loading,
    error,
    increaseQuantity,
    decreaseQuantity,
    removeFromCart,
    clearCart
  } = useCart();

  const handleIncrease = async (itemId) => {
    try {
      await increaseQuantity(itemId);
    } catch (err) {
      alert(err.message || 'Unable to increase quantity.');
    }
  };

  const handleDecrease = async (itemId) => {
    try {
      await decreaseQuantity(itemId);
    } catch (err) {
      alert(err.message || 'Unable to decrease quantity.');
    }
  };

  const handleRemove = async (itemId) => {
    try {
      await removeFromCart(itemId);
    } catch (err) {
      alert(err.message || 'Unable to remove product.');
    }
  };

  const handleClearCart = async () => {
    if (!window.confirm('Are you sure you want to clear your cart?')) {
      return;
    }

    try {
      await clearCart();
    } catch (err) {
      alert(err.message || 'Unable to clear cart.');
    }
  };

  if (loading) {
    return (
      <div className="cart-page">
        <h2>Loading your cart...</h2>
      </div>
    );
  }

  return (
    <div className="cart-page">
      <h1>My Shopping Cart</h1>

      {error && (
        <p role="alert" style={{ color: 'red' }}>
          {error}
        </p>
      )}

      {cartItems.length === 0 ? (
        <div className="empty-cart">
          <h2>Your cart is empty!</h2>
          <p>Add some products to continue shopping.</p>

          <Link to="/products" className="shop-now-btn">
            Continue Shopping
          </Link>
        </div>
      ) : (
        <div className="cart-layout">
          <div className="cart-items">
            {cartItems.map((item) => (
              <div className="cart-item" key={item.id}>
                <div className="cart-item-image">
                  <img
                    src={getProductImage(item.productName)}
                    alt={item.productName}
                  />
                </div>

                <div className="cart-item-details">
                  <h3>{item.productName}</h3>

                  <p>
                    Price: {formatPrice(item.price)}
                  </p>

                  <p>
                    Subtotal: {formatPrice(
                      item.totalPrice ??
                      Number(item.price) * Number(item.quantity)
                    )}
                  </p>

                  <div className="quantity-controls">
                    <button
                      type="button"
                      onClick={() => handleDecrease(item.id)}
                      aria-label={`Decrease quantity of ${item.productName}`}
                    >
                      -
                    </button>

                    <span>{item.quantity}</span>

                    <button
                      type="button"
                      onClick={() => handleIncrease(item.id)}
                      aria-label={`Increase quantity of ${item.productName}`}
                    >
                      +
                    </button>
                  </div>

                  <button
                    type="button"
                    className="remove-cart-btn"
                    onClick={() => handleRemove(item.id)}
                  >
                    Remove
                  </button>
                </div>
              </div>
            ))}

            <button
              type="button"
              className="clear-cart-btn"
              onClick={handleClearCart}
            >
              Clear Cart
            </button>
          </div>

          <div className="cart-summary">
            <h2>Order Summary</h2>

            <p>
              Total Items: <strong>{cartCount}</strong>
            </p>

            <p>
              Total Products: <strong>{cartItems.length}</strong>
            </p>

            <h3>Total: {formatPrice(cartTotal)}</h3>

            <Link to="/checkout" className="checkout-btn">
              Proceed to Checkout
            </Link>

            <Link to="/products" className="continue-shopping">
              Continue Shopping
            </Link>
          </div>
        </div>
      )}
    </div>
  );
}

export default Cart;
