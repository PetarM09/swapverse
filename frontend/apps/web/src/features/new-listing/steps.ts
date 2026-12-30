import type { MyListing } from '@swapverse/api';
import {
  contentOf,
  isEmpty,
  itemErrors,
  valueErrors,
  wantsErrors,
  wantsOf,
  type ContentForm,
  type Errors,
  type WantsForm,
} from '../listing-form/form';

export const STEPS = ['item', 'value', 'wants', 'terms', 'review'] as const;
export type Step = (typeof STEPS)[number];

export const isStep = (step: string | undefined): step is Step =>
  STEPS.some((known) => known === step);

/** What keeps a person on a step. */
export function stepErrors(step: Step, content: ContentForm, wants: WantsForm): Errors {
  switch (step) {
    case 'item':
      return itemErrors(content);
    case 'value':
      return valueErrors(content);
    case 'wants':
      return wantsErrors(wants);
    case 'terms':
    case 'review':
      return {};
  }
}

export const stepPath = (step: Step, draft: number) => `/my/listings/new/${step}?draft=${draft}`;

/** Where to continue an unfinished draft. */
export function continuePath(draft: MyListing): string {
  const content = contentOf(draft);
  const wants = wantsOf(draft.wants);
  const step = STEPS.find((each) => !isEmpty(stepErrors(each, content, wants))) ?? 'review';
  return stepPath(step, draft.id);
}
