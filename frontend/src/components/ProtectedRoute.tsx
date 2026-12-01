import { Navigate, Outlet, useLocation } from 'react-router-dom';
import type { Role } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { EmptyState } from './ui';

/** Exige login e, se `roles` for informado, um dos papéis. */
export function ProtectedRoute({ roles }: { roles?: Role[] }) {
  const { user } = useAuth();
  const location = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (roles && !roles.includes(user.role)) {
    return <EmptyState>Você não tem permissão para acessar esta página.</EmptyState>;
  }
  return <Outlet />;
}
