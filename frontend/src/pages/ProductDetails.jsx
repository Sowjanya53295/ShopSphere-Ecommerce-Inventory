import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';

import { apiRequest } from '../services/api';
import { getAvailableStock } from '../services/inventoryService';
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

function formatPrice(price) {
  return '\u20B9' + Number(price).toLocaleString('en-IN');
}

function ProductDetails() {
  const { id } = useParams();
  const { addToCart } = useCart();

  const [product, setProduct] = useState(null);
  const [availableStock, setAvailableStock] = useState(null);
  const [loading, setLoading] = useState(true);
  const [adding, setAdding] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  useEffect(() => {
    let active = true;

    async function fetchProductDetails() {
      try {
        setLoading(true);
        setError('');
        setMessage('');
        setProduct(null);
        setAvailableStock(null);

        const productData = await apiRequest(`/api/products/${id}`);

        if (!active) return;

        if (!productData || !productData.id) {
          throw new Error('Product not found.');
        }

        setProduct(productData);

        try {
          const stockData = await getAvailableStock(id);

          if (!active) return;

          const stock = Number(stockData);

          if (!Number.isFinite(stock) || stock < 0) {
            throw new Error('Invalid stock response.');
          }

          setAvailableStock(stock);
        } catch {
          if (active) {
            setAvailableStock(null);
          }
        }
      } catch (err) {
        if (active) {
          setError(err.message || 'Unable to load product details.');
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    fetchProductDetails();

    return () => {
      active = false;
    };
  }, [id]);

  const handleAddToCart = async () => {
    if (!product || availableStock === null || availableStock <= 0) {
      return;
    }

    try {
      setAdding(true);
      setMessage('');

      await addToCart(product);

      setMessage('Product added to cart successfully!');
    } catch (err) {
      setMessage(err.message || 'Unable to add product to cart.');
    } finally {
      setAdding(false);
    }
  };

  if (loading) {
    return (
      <div className="simple-page">
        <h2>Loading product details...</h2>
      </div>
    );
  }

  if (error || !product) {
    return (
      <div className="simple-page">
        <h2>Unable to load product</h2>
        <p>{error || 'Product not found.'}</p>
        <Link to="/products">Back to Products</Link>
      </div>
    );
  }

  const image = product.image || getProductImage(product.name);

  return (
    <div className="simple-page">
      <Link to="/products">{'\u2190'} Back to Products</Link>

      <div
        className="product-details-layout"
        style={{
          display: 'flex',
          flexWrap: 'wrap',
          gap: '32px',
          marginTop: '24px',
          alignItems: 'flex-start'
        }}
      >
        <div style={{ flex: '1 1 300px' }}>
          <img
            src={image}
            alt={product.name}
            style={{
              width: '100%',
              maxWidth: '500px',
              borderRadius: '12px',
              objectFit: 'cover'
            }}
          />
        </div>

        <div style={{ flex: '1 1 300px' }}>
          <h1>{product.name}</h1>

          <p>{product.description || 'No description available.'}</p>

          <h2>{formatPrice(product.price)}</h2>

          <p>
            Available stock:{' '}
            {availableStock === null
              ? 'Stock information unavailable'
              : availableStock}
          </p>

          {availableStock === 0 && (
            <p>Currently out of stock.</p>
          )}

          {availableStock === null && (
            <p>
              Stock could not be verified. Please try again later.
            </p>
          )}

          <button
            onClick={handleAddToCart}
            disabled={
              adding ||
              availableStock === null ||
              availableStock <= 0
            }
          >
            {adding
              ? 'Adding...'
              : availableStock === 0
                ? 'Out of Stock'
                : availableStock === null
                  ? 'Stock Unavailable'
                  : 'Add to Cart'}
          </button>

          {message && <p role="status">{message}</p>}

          <p>
            <Link to="/cart">View Cart</Link>
          </p>
        </div>
      </div>
    </div>
  );
}

export default ProductDetails;
