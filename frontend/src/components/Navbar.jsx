import { Link, useNavigate } from 'react-router-dom';
import { ShoppingCart } from 'lucide-react';

import { useCart } from '../context/CartContext';
import { useAuth } from '../context/AuthContext';

function Navbar() {
  const { cartCount } = useCart();
  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();

  const isAdmin = user?.role?.toUpperCase() === 'ADMIN';

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <nav className="navbar">
      <Link to="/" className="logo">
        Shop<span>Sphere</span>
      </Link>

      <div className="nav-links">
        <Link to="/">Home</Link>
        <Link to="/products">Products</Link>

        {isAuthenticated && !isAdmin && (
          <>
            <Link to="/profile">My Profile</Link>
            <Link to="/orders">My Orders</Link>
          </>
        )}

        {isAuthenticated && isAdmin && (
          <Link to="/admin">Admin Dashboard</Link>
        )}
      </div>

      <div className="nav-actions">
        {isAuthenticated ? (
          <>
            <span className="welcome-user">
              Welcome, {user?.name || user?.fullName || user?.email}
            </span>

            <button
              type="button"
              className="login-btn"
              onClick={handleLogout}
            >
              Logout
            </button>
          </>
        ) : (
          <Link to="/login" className="login-btn">
            Login
          </Link>
        )}

        {!isAdmin && (
          <Link to="/cart" className="cart-btn">
            <ShoppingCart size={18} aria-hidden="true" />
            {' '}Cart ({cartCount})
          </Link>
        )}
      </div>
    </nav>
  );
}

export default Navbar;
