import { PackageIcon } from '@phosphor-icons/react';
import { addVersionMutation, type MyListing } from '@swapverse/api';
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
import { Switch } from '../../ui/Switch';
import { say } from '../../ui/toast';
import { focusFirstError } from '../listing-form/focusFirstError';
import {
  contentOf,
  errorsOf,
  isEmpty,
  itemErrors,
  toNewVersion,
  valueErrors,
  type Errors,
} from '../listing-form/form';
import { ItemFields } from '../listing-form/ItemFields';
import { ListingPreview } from '../listing-form/ListingPreview';
import { Row } from '../listing-form/TermsFields';
import { ValueFields } from '../listing-form/ValueFields';
import { OwnListing } from './OwnListing';

const text = sr.myListings.editPage;

/** Screen 37. A new version is made, the old one stays. */
export function EditListingPage() {
  return (
    <OwnListing>
      {(listing) =>
        listing.version !== null && ['ACTIVE', 'PAUSED'].includes(listing.status) ? (
          <EditForm key={listing.version} listing={listing} version={listing.version} />
        ) : (
          <Navigate to={`/my/listings/${listing.id}`} replace />
        )
      }
    </OwnListing>
  );
}

function EditForm({ listing, version }: { listing: MyListing; version: number }) {
  const { id, title } = listing;
  usePageTitle(text.title);
  const navigate = useNavigate();
  const ref = useRef<HTMLFormElement>(null);
  const [form, setForm] = useState(() => contentOf(listing));
  const [errors, setErrors] = useState<Errors>({});
  const save = useMutation({
    ...addVersionMutation(),
    onSuccess: async () => {
      say(sr.myListings.saved);
      await navigate(`/my/listings/${id}`);
      void refresh(
        'getMyListing',
        'myListings',
        'listVersions',
        'findListings',
        'getListing',
        'getMatches',
      );
      void refresh('wishOptions');
    },
    onError: (problem) => {
      setErrors(errorsOf(problem));
      focusFirstError(ref.current);
      // Loads the version that came first; the form starts again from it.
      if (problem.status === 409) void refresh('getMyListing');
    },
  });

  function submit() {
    const missing = { ...itemErrors(form), ...valueErrors(form) };
    setErrors(missing);
    if (!isEmpty(missing)) return focusFirstError(ref.current);
    save.mutate({ path: { id }, body: toNewVersion(form, version) });
  }

  const fields = { form, onChange: setForm, errors };
  return (
    <div className={`${content} pt-5 lg:pt-8`}>
      <Breadcrumbs
        items={[
          { label: sr.myListings.title, to: '/my/listings' },
          { label: title, to: `/my/listings/${id}` },
          { label: text.crumb },
        ]}
      />
      <div className="mt-6 grid gap-14 xl:grid-cols-[minmax(0,720px)_minmax(0,1fr)] xl:gap-24">
        <form
          ref={ref}
          noValidate
          onSubmit={(event) => {
            event.preventDefault();
            submit();
          }}
        >
          <h1 className="t-32 lg:t-40">{text.title}</h1>
          <p className="mt-3 text-ui leading-relaxed text-ink2">{text.note}</p>
          {save.error && !save.error.errors?.length && (
            <Notice tone="error" className="mt-6">
              {save.error.status === 409 ? sr.myListings.changed : sr.common.unexpectedError}
            </Notice>
          )}
          <div className="mt-8 flex flex-col gap-10">
            <ItemFields {...fields} listingId={() => Promise.resolve(id)} />
            <ValueFields {...fields} />
            <div className="rounded-2xl ring-1 ring-line ring-inset">
              <Row
                icon={<PackageIcon size={22} />}
                label={sr.wizard.terms.courier}
                hint={sr.wizard.terms.courierHint}
              >
                <Switch
                  label={sr.wizard.terms.courier}
                  checked={form.courier}
                  onChange={(courier) => setForm((current) => ({ ...current, courier }))}
                />
              </Row>
            </div>
          </div>
          <div className="mt-10 flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
            <LinkButton to={`/my/listings/${id}`} variant="outline" size="lg">
              {sr.common.cancel}
            </LinkButton>
            <Button type="submit" size="lg" loading={save.isPending} loadingText={sr.common.saving}>
              {text.save(version + 1)}
            </Button>
          </div>
        </form>
        <aside className="hidden xl:block">
          <p className="mb-3 text-small text-mute">{sr.wizard.preview}</p>
          <ListingPreview form={form} />
        </aside>
      </div>
    </div>
  );
}
