import type { Place } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { safeReturnTo } from '../../app/returnTo';
import { useAccount } from '../../app/useAccount';
import { usePageTitle } from '../../app/usePageTitle';
import { Button } from '../../ui/Button';
import { Logo } from '../../ui/Logo';
import { Notice } from '../../ui/Notice';
import { DistanceField } from './DistanceField';
import { PlaceField } from './PlaceField';
import { useChangeProfile } from './useChangeProfile';

const text = sr.welcome;

/** Screen 23 */
export function WelcomePage() {
  usePageTitle(sr.place.label);
  const { account } = useAccount();
  const [query] = useSearchParams();
  const navigate = useNavigate();
  const goOn = () => void navigate(safeReturnTo(query.get('returnTo')), { replace: true });
  const [place, setPlace] = useState<Place | null>(account?.place ?? null);
  const [km, setKm] = useState(account?.maxDistanceKm ?? 5);
  const [missing, setMissing] = useState(false);
  const change = useChangeProfile(goOn);

  function submit() {
    setMissing(!place);
    if (place) change.mutate({ body: { placeId: place.id, maxDistanceKm: km } });
  }

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="flex h-16 items-center border-b border-line px-5 sm:px-8 lg:h-[72px] lg:px-16">
        <Logo className="h-[29px] lg:h-[33px]" />
        <Button variant="ghost" className="ml-auto" onClick={goOn}>
          {text.skip}
        </Button>
      </header>
      <main className="mx-auto w-full max-w-[520px] px-5 py-10 lg:py-20">
        <h1 className="t-32 lg:t-40">{text.title(account?.firstName ?? '')}</h1>
        <p className="mt-4 text-body leading-relaxed text-ink2">{text.text}</p>
        {change.error && (
          <Notice tone="error" className="mt-6">
            {sr.common.unexpectedError}
          </Notice>
        )}
        <form
          noValidate
          onSubmit={(event) => {
            event.preventDefault();
            submit();
          }}
        >
          <div className="mt-8 flex flex-col gap-8">
            <PlaceField
              value={place}
              onChange={setPlace}
              help={sr.place.help}
              error={missing && !place ? sr.place.choose : undefined}
            />
            <DistanceField label={sr.place.distance} value={km} onChange={setKm} />
          </div>
          <Button
            type="submit"
            size="lg"
            className="mt-10 w-full sm:w-auto"
            loading={change.isPending}
            loadingText={sr.common.saving}
          >
            {text.next}
          </Button>
        </form>
      </main>
    </div>
  );
}
