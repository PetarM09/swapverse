import { ArrowLeftIcon, ArrowRightIcon } from '@phosphor-icons/react';
import {
  addWish,
  changeDraft,
  changePreferences,
  createDraft,
  getMyListingQueryKey,
  type MyListing,
  type Problem,
} from '@swapverse/api';
import { parseDinars } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useMutation } from '@tanstack/react-query';
import { useRef, useState } from 'react';
import { useNavigate } from 'react-router';
import { queryClient, refresh } from '../../app/queryClient';
import { useAccount } from '../../app/useAccount';
import { usePageTitle } from '../../app/usePageTitle';
import { Button } from '../../ui/Button';
import { Notice } from '../../ui/Notice';
import { focusFirstError } from '../listing-form/focusFirstError';
import {
  contentOf,
  emptyContent,
  errorsOf,
  isEmpty,
  toDraftChange,
  toPreferences,
  toPreferencesChange,
  wantsOf,
  type Errors,
  type WantsForm,
} from '../listing-form/form';
import { ItemFields } from '../listing-form/ItemFields';
import { ListingPreview } from '../listing-form/ListingPreview';
import { TermsFields } from '../listing-form/TermsFields';
import { ValueFields } from '../listing-form/ValueFields';
import { WantsFields } from '../listing-form/WantsFields';
import { OwnerWants } from '../listings/OwnerWants';
import { MatchLine, TermsMatches, WantsMatches } from '../matches/WantsMatches';
import { Review } from './Review';
import { STEPS, stepErrors, stepPath, type Step } from './steps';
import { Tips } from './Tips';
import { WizardLayout } from './WizardLayout';

const text = sr.wizard;

type WizardProps = {
  step: Step;
  draft: MyListing | null;
  /** A listing this draft is written for; it becomes a wish of the draft. */
  wishFor: number | null;
};

/** Everything typed is kept here while a person goes through the steps, and saved after each one. */
export function Wizard({ step, draft, wishFor }: WizardProps) {
  usePageTitle(text[step].title);
  const navigate = useNavigate();
  const { account } = useAccount();
  const form = useRef<HTMLFormElement>(null);
  const creating = useRef<Promise<number> | null>(null);
  const [content, setContent] = useState(() => (draft ? contentOf(draft) : emptyContent));
  const [wants, setWants] = useState<WantsForm>(() =>
    draft
      ? wantsOf(draft.wants)
      : {
          categories: [],
          acceptRelated: false,
          minCondition: 'GOOD',
          maxPay: '0',
          maxReceive: '',
          maxDistanceKm: account?.maxDistanceKm ?? 5,
        },
  );
  const [errors, setErrors] = useState<Errors>({});

  async function create(): Promise<number> {
    const { data } = await createDraft({ body: {}, throwOnError: true });
    if (wishFor) {
      // The wish is a bonus: without it the draft is still worth keeping.
      await addWish({ body: { wantedId: wishFor, listingIds: [data.id] } });
    }
    queryClient.setQueryData(getMyListingQueryKey({ path: { id: data.id } }), data);
    await navigate(stepPath('item', data.id), { replace: true, preventScrollReset: true });
    return data.id;
  }

  /** Two photos at once must not make two drafts. */
  function draftId(): Promise<number> {
    if (draft) return Promise.resolve(draft.id);
    creating.current ??= create().catch((error: unknown) => {
      creating.current = null;
      throw error;
    });
    return creating.current;
  }

  const save = useMutation<number, Problem>({
    mutationFn: async () => {
      const path = { id: await draftId() };
      const change = { path, throwOnError: true } as const;
      await changeDraft({ ...change, body: toDraftChange(content) });
      await changePreferences({ ...change, body: toPreferencesChange(wants, null) });
      return path.id;
    },
    onSuccess: () => refresh('getMyListing', 'myListings', 'myWishes', 'wishOptions'),
    onError: (problem) => {
      setErrors(errorsOf(problem));
      focusFirstError(form.current);
    },
  });

  function next() {
    const missing = stepErrors(step, content, wants);
    setErrors(missing);
    if (!isEmpty(missing)) return focusFirstError(form.current);
    save.mutate(undefined, {
      onSuccess: (id) => void navigate(stepPath(STEPS[STEPS.indexOf(step) + 1] ?? 'review', id)),
    });
  }

  function leave() {
    const untouched = !draft && !creating.current && !content.title && !content.description;
    if (untouched) return void navigate('/my/listings');
    save.mutate(undefined, { onSuccess: () => void navigate('/my/listings?status=DRAFT') });
  }

  const contentProps = { form: content, onChange: setContent, errors };
  const wantsProps = {
    form: wants,
    onChange: (patch: Partial<WantsForm>) => setWants((current) => ({ ...current, ...patch })),
    errors,
  };
  const previous = STEPS[STEPS.indexOf(step) - 1];

  if (step === 'review' && draft) {
    return (
      <WizardLayout
        step={step}
        onLeave={() => void navigate('/my/listings?status=DRAFT')}
        leaving={false}
        aside={<Preview content={content} />}
      >
        <Review draft={draft} />
      </WizardLayout>
    );
  }
  return (
    <WizardLayout
      step={step}
      onLeave={leave}
      leaving={save.isPending}
      aside={
        step === 'item' || step === 'value' ? (
          <>
            <Preview content={content} />
            <Tips {...text[step]} />
          </>
        ) : (
          <>
            {step === 'wants' ? (
              <WantsMatches id={draft?.id} content={content} wants={wants} />
            ) : (
              <TermsMatches id={draft?.id} content={content} wants={wants} />
            )}
            <p className="mb-3 text-small text-mute">{text.preview}</p>
            <OwnerWants wants={toPreferences(wants)} courier={content.courier} />
          </>
        )
      }
    >
      <form
        ref={form}
        noValidate
        className="flex flex-1 flex-col"
        onSubmit={(event) => {
          event.preventDefault();
          next();
        }}
      >
        <h1 className="t-32 lg:t-40">{text[step].title}</h1>
        {step === 'wants' && (
          <p className="mt-3 text-ui text-ink2 lg:text-body">{text.wants.text}</p>
        )}
        {save.error && !save.error.errors?.length && (
          <Notice tone="error" className="mt-6">
            {text.saveFailed}
          </Notice>
        )}
        <div className="mt-7 pb-10 lg:mt-9">
          {step === 'item' && <ItemFields {...contentProps} listingId={draftId} />}
          {step === 'value' && <ValueFields {...contentProps} />}
          {step === 'wants' && <WantsFields {...wantsProps} />}
          {step === 'terms' && (
            <TermsFields
              {...wantsProps}
              valueMinor={parseDinars(content.value) ?? 0}
              courier={content.courier}
              onCourier={(courier) => setContent((current) => ({ ...current, courier }))}
            />
          )}
          {(step === 'wants' || step === 'terms') && (
            <MatchLine id={draft?.id} content={content} wants={wants} limits={step === 'terms'} />
          )}
        </div>
        <div className="sticky bottom-0 z-10 mt-auto flex gap-3 border-t border-line bg-white pt-5 pb-6 sm:justify-between lg:pb-10">
          {previous && draft && (
            <Button
              variant="outline"
              size="lg"
              icon={ArrowLeftIcon}
              onClick={() => void navigate(stepPath(previous, draft.id))}
            >
              {sr.common.back}
            </Button>
          )}
          <Button
            type="submit"
            size="lg"
            className="flex-1 sm:ml-auto sm:flex-none"
            loading={save.isPending}
            loadingText={sr.common.saving}
          >
            {step === 'terms' ? text.terms.next : text.next}
            <ArrowRightIcon size={19} aria-hidden />
          </Button>
        </div>
      </form>
    </WizardLayout>
  );
}

function Preview({ content }: { content: Parameters<typeof ListingPreview>[0]['form'] }) {
  return (
    <>
      <p className="mb-3 text-small text-mute">{text.preview}</p>
      <ListingPreview form={content} />
    </>
  );
}
