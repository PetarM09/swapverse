import type {
  CategoryName,
  Condition,
  DraftChange,
  MyListing,
  NewVersion,
  Photo,
  Preferences,
  PreferencesChange,
  PreferencesPreview,
  Problem,
} from '@swapverse/api';
import { formatDinars, parseDinars } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';

/** A listing while it is being written. Amounts are kept the way they are typed. */
export type ContentForm = {
  title: string;
  description: string;
  /** From the group down to the precise category. */
  category: CategoryName[];
  condition: Condition | null;
  value: string;
  courier: boolean;
  photos: Photo[];
};

export type WantsForm = {
  categories: CategoryName[];
  acceptRelated: boolean;
  minCondition: Condition;
  maxPay: string;
  /** Empty means no limit. */
  maxReceive: string;
  maxDistanceKm: number;
};

export type Errors = Partial<Record<string, string>>;

export const emptyContent: ContentForm = {
  title: '',
  description: '',
  category: [],
  condition: null,
  value: '',
  courier: false,
  photos: [],
};

type Content = Pick<
  MyListing,
  'title' | 'description' | 'category' | 'condition' | 'valueMinor' | 'courier' | 'photos'
>;

export const contentOf = ({ valueMinor, ...listing }: Content): ContentForm => ({
  title: listing.title,
  description: listing.description,
  category: listing.category,
  condition: listing.condition,
  value: valueMinor === null ? '' : formatDinars(valueMinor),
  courier: listing.courier,
  photos: listing.photos,
});

export const wantsOf = (wants: Preferences): WantsForm => ({
  categories: wants.categories,
  acceptRelated: wants.acceptRelated,
  minCondition: wants.minCondition,
  maxPay: formatDinars(wants.maxPayMinor),
  maxReceive: wants.maxReceiveMinor === null ? '' : formatDinars(wants.maxReceiveMinor),
  maxDistanceKm: wants.maxDistanceKm,
});

/** What is not filled in yet is left out, and the draft stays as it was. */
export const toDraftChange = (form: ContentForm): DraftChange => ({
  title: form.title.trim(),
  description: form.description.trim(),
  category: form.category.at(-1)?.slug,
  condition: form.condition ?? undefined,
  valueMinor: parseDinars(form.value) || undefined,
  courier: form.courier,
  photos: form.photos.map(({ id }) => id),
});

export const toNewVersion = (form: ContentForm, basedOn: number): NewVersion => ({
  basedOn,
  title: form.title.trim(),
  description: form.description.trim(),
  category: form.category.at(-1)?.slug ?? '',
  condition: form.condition ?? 'GOOD',
  valueMinor: parseDinars(form.value) ?? 0,
  courier: form.courier,
  photos: form.photos.map(({ id }) => id),
});

export const toPreferences = (form: WantsForm): Preferences => ({
  version: null,
  categories: form.categories,
  acceptRelated: form.acceptRelated,
  minCondition: form.minCondition,
  maxPayMinor: parseDinars(form.maxPay) ?? 0,
  maxReceiveMinor: parseDinars(form.maxReceive),
  maxDistanceKm: form.maxDistanceKm,
});

export const toPreferencesChange = (
  form: WantsForm,
  basedOn: number | null,
): PreferencesChange => ({
  ...toPreferences(form),
  basedOn,
  categories: form.categories.map(({ slug }) => slug),
});

/** To see what would fit. The limits are left out until a person gets to choose them. */
export const toPreview = (
  form: WantsForm,
  content: ContentForm,
  limits: boolean,
): PreferencesPreview => ({
  categories: form.categories.map(({ slug }) => slug),
  acceptRelated: form.acceptRelated,
  minCondition: form.minCondition,
  valueMinor: parseDinars(content.value) || null,
  courier: content.courier,
  ...(limits && {
    maxPayMinor: parseDinars(form.maxPay) ?? 0,
    maxReceiveMinor: parseDinars(form.maxReceive),
    maxDistanceKm: form.maxDistanceKm,
  }),
});

const text = sr.wizard.missing;

/** What the first step needs. */
export const itemErrors = (form: ContentForm): Errors => ({
  ...(form.photos.length === 0 && { photos: text.photos }),
  ...(!form.title.trim() && { title: text.title }),
  ...(form.category.length === 0 && { category: text.category }),
  ...(!form.description.trim() && { description: text.description }),
});

/** What the second step needs. */
export const valueErrors = (form: ContentForm): Errors => ({
  ...(form.condition === null && { condition: text.condition }),
  ...(!parseDinars(form.value) && { valueMinor: text.value }),
});

export const wantsErrors = (form: WantsForm): Errors => ({
  ...(form.categories.length === 0 && { categories: text.categories }),
});

export const isEmpty = (errors: Errors) => Object.keys(errors).length === 0;

/** What the server found, under the same names. */
export const errorsOf = (problem: Problem | null | undefined): Errors =>
  Object.fromEntries((problem?.errors ?? []).map(({ field, message }) => [field, message]));
