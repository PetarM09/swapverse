import { useQuery } from '@tanstack/react-query';
import { Navigate, Outlet, useLocation } from 'react-router';
import { ErrorState } from '../ui/ErrorState';
import { signInPath } from './returnTo';
import { accountQuery } from './useAccount';

/** Only for looks: the server checks every request itself. */
export function RequireAccount() {
  const location = useLocation();
  const { data: account, isPending, isError, refetch } = useQuery(accountQuery);
  if (isPending) return null;
  if (isError) {
    return (
      <main className="mx-auto max-w-page p-5 lg:p-16">
        <ErrorState onRetry={() => void refetch()} />
      </main>
    );
  }
  if (!account) return <Navigate to={signInPath(location.pathname + location.search)} replace />;
  return <Outlet />;
}
