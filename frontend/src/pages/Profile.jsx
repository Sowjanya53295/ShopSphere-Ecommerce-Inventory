import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

function Profile() {
  const { user } = useAuth();

  if (!user) {
    return (
      <div className="simple-page">
        <h1>My Profile</h1>
        <p>Please login to view your profile.</p>
        <Link to="/login">Login</Link>
      </div>
    );
  }

  return (
    <div className="simple-page">
      <h1>My Profile</h1>

      <section>
        <h2>Account Information</h2>

        <p>
          <strong>Name:</strong>{' '}
          {user.name || user.fullName || 'Not available'}
        </p>

        <p>
          <strong>Email:</strong>{' '}
          {user.email || 'Not available'}
        </p>

        <p>
          <strong>Role:</strong>{' '}
          {user.role || 'Not available'}
        </p>
      </section>

      <p style={{ marginTop: '25px' }}>
        <Link to="/orders">View My Orders</Link>
      </p>
    </div>
  );
}

export default Profile;
