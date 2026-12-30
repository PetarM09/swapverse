import { changePreferencesMutation, type MyListing } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useMutation } from '@tanstack/react-query';
import { useRef, useState } from 'react';
import { Navigate, useNavigate } from 'react-router';
import { content } from '../../app/layouts/content';
import { refresh } from '../../app/queryClient';
import { usePageTitle } from '../../app/usePageTitle';
import { Breadcrumbs } from '../../ui/Breadcrumbs';
import { Button, LinkButton } from '../../ui/Button';
import { Notice } from '../../ui/Notice';
import { say } from '../../ui/toast';
import { focusFirstError } from '../listing-form/focusFirstError';
import {
  contentOf,
  errorsOf,
  isEmpty,
  toPreferences,
  toPreferencesChange,
  wantsErrors,
  wantsOf,
  type Errors,
  type WantsForm,
} from '../listing-form/form';
import { TermsFields } from '../listing-form/TermsFields';
import { WantsFields } from '../listing-form/WantsFields';
import { OwnerWants } from '../listings/OwnerWants';
import { ChangedMatches } from '../matches/ChangedMatches';
import { MatchLine } from '../matches/WantsMatches';
import { OwnListing } from './OwnListing';

const text = sr.myListings.wantsPage;

/** Screen 39 */
export function WantsPage() {
  return (
    <OwnListing>
      {(listing) =>
        ['ACTIVE', 'PAUSED'].includes(listing.status) ? (
          <EditWants key={listing.wants.version} listing={listing} />
        ) : (
          <Navigate to={`/my/listings/${listing.id}`} replace />
        )
      }
    </OwnListing>
  );
}

function EditWants({ listing }: { listing: MyListing }) {
  const { id, title, wants, courier, valueMinor } = listing;
  const item = contentOf(listing);
  usePageTitle(text.title);
  const navigate = useNavigate();
  const ref = useRef<HTMLFormElement>(null);
  const [form, setForm] = useState(() => wantsOf(wants));
  const [errors, setErrors] = useState<Errors>({});
  const save = useMutation({
    ...changePreferencesMutation(),
    onSuccess: async () => {
      say(sr.myListings.saved);
      await navigate(`/my/listings/${id}`);
      void refresh(
        'getMyListing',
        'myListings',
        'findListings',
        'getListing',
        'wishOptions',
        'getMatches',
      );
    },
    onError: (problem) => {
      setErrors(errorsOf(problem));
      focusFirstError(ref.current);
      if (problem.status === 409) void refresh('getMyListing');
    },
  });

  function submit() {
    const missing = wantsErrors(form);
    setErrors(missing);
    if (!isEmpty(missing)) return focusFirstError(ref.current);
    save.mutate({ path: { id }, body: toPreferencesChange(form, wants.version) });
  }

  const fields = {
    form,
    onChange: (patch: Partial<WantsForm>) => setForm((current) => ({ ...current, ...patch })),
    errors,
  };
  return (
    <div className={`${content} pt-5 lg:pt-8`}>
      <Breadcrumbs
        items={[
          { label: sr.myListings.title, to: '/my/listings' },
          { label: title, to: `/my/listings/${id}` },
          { label: text.title },
        ]}
      />
      <div className="mt-6 grid gap-14 xl:grid-cols-[minmax(0,720px)_minmax(0,420px)] xl:justify-between">
        <form
          ref={ref}
          noValidate
          onSubmit={(event) => {
            event.preventDefault();
            submit();
          }}
        >
          <h1 className="t-32 lg:t-40">{text.title}</h1>
          <p className="mt-3 text-ui leading-relaxed text-ink2">{sr.wizard.wants.text}</p>
          {save.error && !save.error.errors?.length && (
            <Notice tone="error" className="mt-6">
              {save.error.status === 409 ? sr.myListings.changed : sr.common.unexpectedError}
            </Notice>
          )}
          <div className="mt-8 flex flex-col gap-12">
            <WantsFields {...fields} />
            <TermsFields {...fields} valueMinor={valueMinor ?? 0} courier={courier} />
          </div>
          <MatchLine id={id} content={item} wants={form} limits />
          <div className="mt-10 flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
            <LinkButton to={`/my/listings/${id}`} variant="outline" size="lg">
              {sr.common.cancel}
            </LinkButton>
            <Button type="submit" size="lg" loading={save.isPending} loadingText={sr.common.saving}>
              {text.save}
            </Button>
          </div>
        </form>
        <aside className="hidden xl:block">
          <ChangedMatches id={id} form={form} content={item} />
          <p className="mb-3 text-small text-mute">{sr.wizard.preview}</p>
          <OwnerWants wants={toPreferences(form)} courier={courier} />
        </aside>
      </div>
    </div>
  );
}
