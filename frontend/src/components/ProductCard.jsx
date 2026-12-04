import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ShoppingCart } from 'lucide-react';
import { useCart } from '../context/CartContext';

function ProductCard({ product }) {
  const { addToCart } = useCart();
  const [adding, setAdding] = useState(false);

  const outOfStock =
    product.availableStock !== undefined &&
    Number(product.availableStock) <= 0;

  const handleAddToCart = async () => {
    if (adding || outOfStock) return;

    try {
      setAdding(true);
      await addToCart(product);
      alert(`${product.name} added to cart successfully!`);
    } catch (error) {
      alert(error.message || 'Unable to add product to cart.');
    } finally {
      setAdding(false);
    }
  };

  return (
    <div className="product-card">
      <Link to={`/products/${product.id}`}>
        <img
          src={product.image}
          alt={product.name}
          className="product-image"
          loading="lazy"
        />
      </Link>

      <div className="product-info">
        <h3>{product.name}</h3>
        <p>{product.category}</p>

        <div className="product-bottom">
          <strong>
            {'\u20B9'}{Number(product.price || 0).toLocaleString('en-IN')}
          </strong>

          <button
            type="button"
            className="add-button"
            onClick={handleAddToCart}
            disabled={adding || outOfStock}
          >
            <ShoppingCart size={17} />
            {adding ? 'Adding...' : outOfStock ? 'Out of Stock' : 'Add'}
          </button>
        </div>
      </div>
    </div>
  );
}

export default ProductCard;
