import { getMyListingOptions } from '@swapverse/api';
import { useQuery } from '@tanstack/react-query';
import { Navigate, useMatch, useSearchParams } from 'react-router';
import { content } from '../../app/layouts/content';
import { NotFoundPage } from '../../app/NotFoundPage';
import { statusOf } from '../../app/queryClient';
import { ErrorState } from '../../ui/ErrorState';
import { isStep } from './steps';
import { Wizard } from './Wizard';

/** Screens 30 to 34 and 98. Every step has its address, and the draft is in it too. */
export function NewListingPage() {
  const step = useMatch('/my/listings/new/:step')?.params.step;
  const [params] = useSearchParams();
  const draft = Number(params.get('draft'));
  const { data, error, refetch } = useQuery({
    ...getMyListingOptions({ path: { id: draft } }),
    enabled: draft > 0,
    // What is typed is newer than what is saved.
    staleTime: Infinity,
  });
  if (!isStep(step)) return <Navigate to="/my/listings/new/item" replace />;
  if (statusOf(error) === 404) return <NotFoundPage />;
  if (error) {
    return (
      <main className={`${content} py-10`}>
        <ErrorState onRetry={() => void refetch()} />
      </main>
    );
  }
  if (!draft) {
    return step === 'item' ? (
      <Wizard step={step} draft={null} wishFor={Number(params.get('wish')) || null} />
    ) : (
      <Navigate to="/my/listings/new/item" replace />
    );
  }
  if (!data) return null;
  if (data.status !== 'DRAFT') return <Navigate to={`/my/listings/${draft}`} replace />;
  return <Wizard step={step} draft={data} wishFor={null} />;
}
