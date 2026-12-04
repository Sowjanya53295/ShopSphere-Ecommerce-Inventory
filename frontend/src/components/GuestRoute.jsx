
import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

function GuestRoute() {
  const { user, isAuthenticated } = useAuth();

  if (isAuthenticated) {
    return (
      <Navigate
        to={user?.role === 'ADMIN' ? '/admin' : '/'}
        replace
      />
    );
  }

  return <Outlet />;
}

export default GuestRoute;
