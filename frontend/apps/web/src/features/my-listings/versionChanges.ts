import type { ListingVersion } from '@swapverse/api';
import { formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';

const text = sr.myListings.versionsPage;

/** One line of the comparison. Without `before` there is nothing to cross out. */
export type VersionChange = { label: string; before?: string; after: string };

const category = ({ category: path }: ListingVersion) => path.at(-1)?.name ?? '';
const courier = (version: ListingVersion) =>
  version.courier ? sr.myListings.yes : sr.myListings.no;
const photoIds = ({ photos }: ListingVersion) => photos.map(({ id }) => id).join();

/** What is different from the version before. Long texts and photos are only mentioned. */
export function versionChanges(
  version: ListingVersion,
  previous: ListingVersion | undefined,
): VersionChange[] {
  if (!previous) {
    const facts = [
      sr.wizard.review.photos(version.photos.length),
      sr.condition[version.condition].toLowerCase(),
      formatMoney(version.valueMinor),
    ];
    return [{ label: text.published, after: facts.join(', ') }];
  }
  const compared: [string, (of: ListingVersion) => string][] = [
    [text.name, ({ title }) => title],
    [text.category, category],
    [text.condition, ({ condition }) => sr.condition[condition]],
    [text.value, ({ valueMinor }) => formatMoney(valueMinor)],
    [text.courier, courier],
  ];
  const changes: VersionChange[] = compared
    .filter(([, read]) => read(previous) !== read(version))
    .map(([label, read]) => ({ label, before: read(previous), after: read(version) }));
  if (previous.description !== version.description) {
    changes.push({ label: text.description, after: text.descriptionChanged });
  }
  if (photoIds(previous) !== photoIds(version)) {
    changes.push({ label: text.photos, after: text.photosChanged(version.photos.length) });
  }
  return changes;
}
